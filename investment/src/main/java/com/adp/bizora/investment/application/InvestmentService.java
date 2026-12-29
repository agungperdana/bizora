package com.adp.bizora.investment.application;

import com.adp.bizora.investment.application.PortfolioSummary.CurrencyTotals;
import com.adp.bizora.investment.domain.EmailAddress;
import com.adp.bizora.investment.domain.IdentityNumber;
import com.adp.bizora.investment.domain.Investment;
import com.adp.bizora.investment.domain.InvestmentException;
import com.adp.bizora.investment.domain.InvestmentException.Field;
import com.adp.bizora.investment.domain.InvestmentId;
import com.adp.bizora.investment.domain.InvestmentRepository;
import com.adp.bizora.investment.domain.Investor;
import com.adp.bizora.investment.domain.Movement;
import com.adp.bizora.investment.domain.MovementType;
import com.adp.bizora.investment.domain.PhoneNumber;
import com.adp.bizora.investment.domain.PhoneType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.money.CurrencyUnit;
import javax.money.MonetaryAmount;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * The use cases of the investment module: opening investments, adding and withdrawing money, and reporting.
 */
@Service
@Transactional(readOnly = true)
public class InvestmentService {

    private static final Comparator<Activity> NEWEST_FIRST = Comparator.comparing(Activity::date)
            .thenComparing(Activity::recordedAt).reversed();

    private final InvestmentRepository investments;
    private final String phoneRegion;
    private final Clock clock;

    /**
     * @param phoneRegion the country of phone numbers written without a country code, such as {@code ID}
     */
    @Autowired
    public InvestmentService(InvestmentRepository investments, @Value("${bizora.phone-region:ID}") String phoneRegion) {
        this(investments, phoneRegion, Clock.systemDefaultZone());
    }

    InvestmentService(InvestmentRepository investments, String phoneRegion, Clock clock) {
        this.investments = investments;
        this.phoneRegion = phoneRegion;
        this.clock = clock;
    }

    @Transactional
    public InvestmentSummary open(OpenInvestment request) {
        Investor investor = new Investor(new IdentityNumber(request.identityNumber()), request.investorName(),
                isBlank(request.email()) ? null : new EmailAddress(request.email()),
                isBlank(request.phone()) ? null : PhoneNumber.parse(request.phone(), phoneRegion));
        Investment investment = Investment.open(InvestmentId.generate(), investor, request.initialAmount(),
                request.openedOn(), clock);
        investments.add(investment);
        return summary(investment);
    }

    /** All investments, ordered by investor name. */
    public List<InvestmentSummary> investments() {
        return investments.findAll().stream()
                .map(InvestmentService::summary)
                .sorted(Comparator.comparing(InvestmentSummary::investorName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public Optional<InvestmentSummary> investment(InvestmentId id) {
        return investments.find(id).map(InvestmentService::summary);
    }

    public PortfolioSummary portfolio() {
        List<Investment> all = investments.findAll();
        Map<CurrencyUnit, List<Investment>> byCurrency = new LinkedHashMap<>();
        for (Investment investment : all) {
            byCurrency.computeIfAbsent(investment.currency(), currency -> new ArrayList<>()).add(investment);
        }
        List<CurrencyTotals> totals = byCurrency.entrySet().stream()
                .map(entry -> new CurrencyTotals(entry.getKey(), entry.getValue().size(),
                        sum(entry.getValue().stream().map(Investment::totalInvested)),
                        sum(entry.getValue().stream().map(Investment::totalWithdrawn))))
                .sorted(Comparator.comparingInt(CurrencyTotals::investmentCount).reversed()
                        .thenComparing(total -> total.currency().getCurrencyCode()))
                .toList();
        return new PortfolioSummary(all.size(), totals);
    }

    /** Records more money an investor puts in. */
    @Transactional
    public Activity topUp(InvestmentId id, MonetaryAmount amount, LocalDate date, String note) {
        Investment investment = require(investments.find(id));
        return activity(investment, investment.topUp(amount, date, note, clock));
    }

    /**
     * Records money an investor takes out.
     *
     * @throws com.adp.bizora.investment.domain.InsufficientBalanceException if the amount is more than the balance
     */
    @Transactional
    public Activity withdraw(InvestmentId id, MonetaryAmount amount, LocalDate date, String note) {
        Investment investment = require(investments.findForUpdate(id));
        return activity(investment, investment.withdraw(amount, date, note, clock));
    }

    /** All money moving in or out of an investment, newest first, ending with the initial amount. */
    public List<Activity> history(InvestmentId id) {
        return investments.find(id).map(InvestmentService::activities).orElse(Stream.empty())
                .sorted(NEWEST_FIRST).toList();
    }

    /** The most recent activity across all investments, newest first. */
    public List<Activity> recentActivity(int limit) {
        return investments.findAll().stream().flatMap(InvestmentService::activities)
                .sorted(NEWEST_FIRST).limit(limit).toList();
    }

    /**
     * The kind of line a phone number belongs to, to show while it is typed.
     *
     * @return empty if the text isn't a valid phone number
     */
    public Optional<PhoneType> phoneType(String phone) {
        try {
            return Optional.of(PhoneNumber.parse(phone, phoneRegion).type());
        } catch (InvestmentException e) {
            return Optional.empty();
        }
    }

    private static Investment require(Optional<Investment> investment) {
        return investment.orElseThrow(() -> new InvestmentException(Field.INVESTMENT, "Please choose an investment."));
    }

    private static Stream<Activity> activities(Investment investment) {
        Activity opened = new Activity(investment.id() + ":opened", investment.id(), investment.investor().name(),
                Activity.Type.OPENED, investment.initialAmount(), investment.openedOn(), null,
                investment.createdAt());
        return Stream.concat(Stream.of(opened),
                investment.movements().stream().map(movement -> activity(investment, movement)));
    }

    private static Activity activity(Investment investment, Movement movement) {
        return new Activity(movement.id().toString(), investment.id(), investment.investor().name(),
                movement.type() == MovementType.TOP_UP ? Activity.Type.TOP_UP : Activity.Type.WITHDRAWAL,
                movement.amount(), movement.date(), movement.note().orElse(null), movement.recordedAt());
    }

    private static InvestmentSummary summary(Investment investment) {
        Investor investor = investment.investor();
        return new InvestmentSummary(investment.id(), investor.identityNumber().value(), investor.name(),
                investor.emailAddress().map(EmailAddress::value).orElse(null),
                investor.phoneNumber().map(PhoneNumber::display).orElse(null),
                investor.phoneNumber().map(PhoneNumber::type).orElse(null),
                investment.initialAmount(), investment.totalInvested(), investment.totalWithdrawn(),
                investment.balance(), investment.openedOn(), investment.lastActivity());
    }

    private static MonetaryAmount sum(Stream<MonetaryAmount> amounts) {
        return amounts.reduce(MonetaryAmount::add).orElseThrow();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
