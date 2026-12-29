package com.adp.bizora.investment;

import com.adp.bizora.investment.InvestmentException.Field;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Manages investors and the money they invest in, or withdraw from, the business.
 */
@Service
@Transactional(readOnly = true)
public class InvestmentService {

    private static final BigDecimal MAX_AMOUNT = new BigDecimal("99999999999999999.99");

    private final InvestorRepository investors;
    private final InvestmentTransactionRepository transactions;
    private final Clock clock;

    @Autowired
    public InvestmentService(InvestorRepository investors, InvestmentTransactionRepository transactions) {
        this(investors, transactions, Clock.systemDefaultZone());
    }

    InvestmentService(InvestorRepository investors, InvestmentTransactionRepository transactions, Clock clock) {
        this.investors = investors;
        this.transactions = transactions;
        this.clock = clock;
    }

    @Transactional
    public InvestorSummary addInvestor(NewInvestor details) {
        String name = text(details.name(), 120, Field.NAME, "Name");
        if (name == null) {
            throw new InvestmentException(Field.NAME, "Please enter the investor's name.");
        }
        String email = text(details.email(), 160, Field.EMAIL, "Email");
        if (email != null && !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new InvestmentException(Field.EMAIL, "Please enter a valid email address.");
        }
        Investor investor = investors.save(new Investor(name, text(details.phone(), 40, Field.PHONE, "Phone"),
                email, text(details.note(), 500, Field.NOTE, "Note"), clock.instant()));
        return summary(investor, BigDecimal.ZERO, BigDecimal.ZERO, null);
    }

    /** All investors, ordered by name. */
    public List<InvestorSummary> investors() {
        Map<Long, Totals> totals = totalsByInvestor();
        return investors.findAll().stream()
                .map(investor -> totals.getOrDefault(investor.getId(), Totals.NONE).summarize(investor, this))
                .sorted(Comparator.comparing(InvestorSummary::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public Optional<InvestorSummary> investor(long investorId) {
        return investors.findById(investorId).map(investor -> summary(investor,
                transactions.sumAmount(investorId, TransactionType.DEPOSIT),
                transactions.sumAmount(investorId, TransactionType.WITHDRAWAL),
                transactions.findByInvestor(investorId).stream().findFirst()
                        .map(InvestmentTransaction::getTransactionDate).orElse(null)));
    }

    public PortfolioSummary portfolio() {
        BigDecimal invested = BigDecimal.ZERO;
        BigDecimal withdrawn = BigDecimal.ZERO;
        for (Totals totals : totalsByInvestor().values()) {
            invested = invested.add(totals.invested);
            withdrawn = withdrawn.add(totals.withdrawn);
        }
        return new PortfolioSummary((int) investors.count(), invested, withdrawn);
    }

    /** Records money an investor puts into the business. */
    @Transactional
    public TransactionRecord addMoney(long investorId, BigDecimal amount, LocalDate date, String note) {
        return record(investors.findById(investorId), TransactionType.DEPOSIT, amount, date, note);
    }

    /**
     * Records money an investor takes out of the business.
     *
     * @throws InsufficientBalanceException if the amount exceeds what the investor has invested
     */
    @Transactional
    public TransactionRecord withdraw(long investorId, BigDecimal amount, LocalDate date, String note) {
        Optional<Investor> investor = investors.findByIdForUpdate(investorId);
        validateAmount(amount);
        if (investor.isPresent()) {
            BigDecimal available = transactions.sumAmount(investorId, TransactionType.DEPOSIT)
                    .subtract(transactions.sumAmount(investorId, TransactionType.WITHDRAWAL));
            if (amount.compareTo(available) > 0) {
                throw new InsufficientBalanceException(available);
            }
        }
        return record(investor, TransactionType.WITHDRAWAL, amount, date, note);
    }

    /** An investor's transactions, newest first. */
    public List<TransactionRecord> transactions(long investorId) {
        return transactions.findByInvestor(investorId).stream().map(InvestmentService::toRecord).toList();
    }

    /** The most recent transactions across all investors, newest first. */
    public List<TransactionRecord> recentTransactions(int limit) {
        return transactions.findRecent(PageRequest.of(0, limit)).stream().map(InvestmentService::toRecord).toList();
    }

    private TransactionRecord record(Optional<Investor> investor, TransactionType type, BigDecimal amount,
                                     LocalDate date, String note) {
        Investor owner = investor.orElseThrow(
                () -> new InvestmentException(Field.INVESTOR, "Please choose an investor."));
        validateAmount(amount);
        if (date == null) {
            throw new InvestmentException(Field.DATE, "Please choose a date.");
        }
        if (date.isAfter(LocalDate.now(clock))) {
            throw new InvestmentException(Field.DATE, "The date can't be in the future.");
        }
        InvestmentTransaction saved = transactions.save(new InvestmentTransaction(owner, type, amount, date,
                text(note, 500, Field.NOTE, "Note"), clock.instant()));
        return toRecord(saved);
    }

    private static void validateAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new InvestmentException(Field.AMOUNT, "Please enter an amount greater than zero.");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new InvestmentException(Field.AMOUNT, "Please use at most two decimal places.");
        }
        if (amount.compareTo(MAX_AMOUNT) > 0) {
            throw new InvestmentException(Field.AMOUNT, "This amount is too large.");
        }
    }

    private static String text(String value, int maxLength, Field field, String label) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.strip();
        if (trimmed.length() > maxLength) {
            throw new InvestmentException(field, label + " can be at most " + maxLength + " characters.");
        }
        return trimmed;
    }

    private Map<Long, Totals> totalsByInvestor() {
        Map<Long, Totals> totals = new HashMap<>();
        for (Object[] row : transactions.totalsByInvestorAndType()) {
            Totals current = totals.computeIfAbsent((Long) row[0], id -> new Totals());
            BigDecimal amount = (BigDecimal) row[2];
            if (row[1] == TransactionType.DEPOSIT) {
                current.invested = amount;
            } else {
                current.withdrawn = amount;
            }
            LocalDate latest = (LocalDate) row[3];
            if (current.lastActivity == null || latest.isAfter(current.lastActivity)) {
                current.lastActivity = latest;
            }
        }
        return totals;
    }

    private InvestorSummary summary(Investor investor, BigDecimal invested, BigDecimal withdrawn,
                                    LocalDate lastActivity) {
        return new InvestorSummary(investor.getId(), investor.getName(), investor.getPhone(), investor.getEmail(),
                investor.getNote(), invested, withdrawn, lastActivity);
    }

    private static TransactionRecord toRecord(InvestmentTransaction transaction) {
        return new TransactionRecord(transaction.getId(), transaction.getInvestor().getId(),
                transaction.getInvestor().getName(), transaction.getType(), transaction.getAmount(),
                transaction.getTransactionDate(), transaction.getNote());
    }

    private static final class Totals {
        static final Totals NONE = new Totals();

        BigDecimal invested = BigDecimal.ZERO;
        BigDecimal withdrawn = BigDecimal.ZERO;
        LocalDate lastActivity;

        InvestorSummary summarize(Investor investor, InvestmentService service) {
            return service.summary(investor, invested, withdrawn, lastActivity);
        }
    }
}
