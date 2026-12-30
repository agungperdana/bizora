package com.adp.bizora.investment.application;

import com.adp.bizora.investment.domain.EmailAddress;
import com.adp.bizora.investment.domain.InvestStart;
import com.adp.bizora.investment.domain.Investment;
import com.adp.bizora.investment.domain.InvestmentId;
import com.adp.bizora.investment.domain.InvestmentRepository;
import com.adp.bizora.investment.domain.InvestorId;
import com.adp.bizora.investment.domain.InvestorName;
import com.adp.bizora.investment.domain.PhoneNumber;
import com.adp.bizora.investment.domain.ProfitSharing;
import com.adp.bizora.investment.domain.UserAccountName;
import com.adp.bizora.shared.event.UserAccountRequested;
import com.adp.bizora.shared.event.UserAccountStateRequested;
import com.adp.bizora.shared.event.UserAccountStateRequested.State;
import com.adp.bizora.shared.money.Money;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class InvestmentService {
    private final InvestmentRepository repository;
    private final ApplicationEventPublisher events;
    private final CurrentAccount currentAccount;

    public InvestmentService(InvestmentRepository repository, ApplicationEventPublisher events,
                             CurrentAccount currentAccount) {
        this.repository = repository;
        this.events = events;
        this.currentAccount = currentAccount;
    }

    /** The investments the signed-in account is linked to; no permission is needed to see one's own. */
    @PermitAll
    public List<Investment> myInvestments() {
        return currentAccount.accountName().map(UserAccountName::new)
                .map(account -> repository.findAll().stream()
                        .filter(investment -> investment.userAccounts().contains(account)).toList())
                .orElseGet(List::of);
    }

    @Transactional
    @PermitAll
    public void linkMyAccount(UUID id, String name) {
        updateMine(id, investment -> investment.linkUserAccount(new UserAccountName(name)));
    }

    @Transactional
    @PermitAll
    public void unlinkMyAccount(UUID id, String name) {
        updateMine(id, investment -> {
            UserAccountName account = new UserAccountName(name);
            if (currentAccount.accountName().map(UserAccountName::new).filter(account::equals).isPresent()) {
                throw new IllegalStateException("You cannot remove your own account");
            }
            requireNotEmailAccount(investment, account);
            investment.unlinkUserAccount(account);
        });
    }

    @Transactional
    @RolesAllowed("INVESTMENT_RECORD_PROFIT")
    public void recordProfit(UUID id, Money businessProfit) {
        requireStorable(businessProfit.amount());
        update(id, investment -> investment.recordProfit(businessProfit, Instant.now()));
    }

    private void updateMine(UUID id, Consumer<Investment> change) {
        UserAccountName account = currentAccount.accountName().map(UserAccountName::new)
                .orElseThrow(() -> new IllegalStateException("Please sign in again"));
        update(id, investment -> {
            // Answers like a missing investment, so that others cannot probe for IDs.
            if (!investment.userAccounts().contains(account)) {
                throw new IllegalArgumentException("Investment not found");
            }
            change.accept(investment);
        });
    }

    @RolesAllowed("INVESTMENT_VIEW_ALL")
    public List<Investment> investments() {
        return repository.findAll();
    }

    @RolesAllowed("INVESTMENT_VIEW_ALL")
    public Optional<Investment> investment(UUID id) {
        return repository.findById(new InvestmentId(id));
    }

    @Transactional
    @RolesAllowed("INVESTMENT_CREATE")
    public Investment create(String investorId, String name, String email, String phone, Money amount,
                             LocalDate start, BigDecimal profitSharing, Collection<String> accountNames) {
        requireStorable(amount.amount());
        requireStorable(profitSharing);
        InvestorId investor = new InvestorId(investorId);
        if (repository.existsByInvestorId(investor)) {
            throw new IllegalArgumentException("Investor ID " + investor.value() + " already has an investment");
        }
        EmailAddress address = new EmailAddress(email);
        if (repository.existsByEmail(address)) {
            throw new IllegalArgumentException("Email " + address.value() + " already has an investment");
        }
        Investment investment = Investment.create(new InvestmentId(UUID.randomUUID()), investor,
                new InvestorName(name), address, new PhoneNumber(phone), amount, new InvestStart(start),
                new ProfitSharing(profitSharing), Instant.now());
        accountNames.forEach(account -> investment.linkUserAccount(new UserAccountName(account)));
        // The investor's email is one of the investment's user accounts, within the same limit.
        UserAccountName emailAccount = new UserAccountName(address.value());
        if (!investment.userAccounts().contains(emailAccount)) {
            investment.linkUserAccount(emailAccount);
        }
        repository.add(investment);
        events.publishEvent(new UserAccountRequested(emailAccount.value()));
        return investment;
    }

    @Transactional
    @RolesAllowed("INVESTMENT_ADD_MONEY")
    public void increase(UUID id, Money amount) {
        requireStorable(amount.amount());
        update(id, investment -> {
            investment.increase(amount, Instant.now());
            requireStorable(investment.investAmount().amount());
        });
    }

    @Transactional
    @RolesAllowed("INVESTMENT_WITHDRAW")
    public void withdraw(UUID id, Money amount) {
        requireStorable(amount.amount());
        update(id, investment -> investment.withdraw(amount, Instant.now()));
    }

    @Transactional
    @RolesAllowed("INVESTMENT_CLOSE")
    public void close(UUID id, Money expectedBalance) {
        update(id, investment -> {
            if (!investment.investAmount().equals(expectedBalance)) {
                throw new IllegalStateException("The balance changed. Refresh and confirm again.");
            }
            closeAndDisableAccounts(investment);
        });
    }

    /** A withdrawal an investor asked for: taking out the whole balance also closes the investment. */
    @Transactional
    @RolesAllowed("INVESTMENT_WITHDRAW")
    public void withdrawAndCloseIfEmpty(UUID id, Money amount) {
        requireStorable(amount.amount());
        update(id, investment -> {
            investment.withdraw(amount, Instant.now());
            if (investment.investAmount().amount().signum() == 0) {
                closeAndDisableAccounts(investment);
            }
        });
    }

    private void closeAndDisableAccounts(Investment investment) {
        investment.close(Instant.now());
        requestAccountState(accountsOnlyOf(investment, other -> !other.isClosed()), State.DISABLED);
    }

    @Transactional
    @RolesAllowed("INVESTMENT_UPDATE")
    public void reopen(UUID id) {
        update(id, investment -> {
            investment.reopen(Instant.now());
            requestAccountState(investment.userAccounts(), State.ENABLED);
        });
    }

    /** Only a closed investment can be removed; an open one has to be closed first. */
    @Transactional
    @RolesAllowed("INVESTMENT_REMOVE")
    public void remove(UUID id) {
        Investment investment = repository.findForUpdate(new InvestmentId(id))
                .orElseThrow(() -> new IllegalArgumentException("Investment not found"));
        if (!investment.isClosed()) {
            throw new IllegalStateException("Close the investment before removing it");
        }
        Set<UserAccountName> unused = accountsOnlyOf(investment, other -> true);
        repository.remove(investment.investmentId());
        requestAccountState(unused, State.REMOVED);
    }

    /** The investment's accounts that none of the other investments matching the filter uses. */
    private Set<UserAccountName> accountsOnlyOf(Investment investment, Predicate<Investment> filter) {
        Set<UserAccountName> accounts = new HashSet<>(investment.userAccounts());
        repository.findAll().stream()
                .filter(other -> !other.investmentId().equals(investment.investmentId()))
                .filter(filter)
                .forEach(other -> accounts.removeAll(other.userAccounts()));
        return accounts;
    }

    private void requestAccountState(Set<UserAccountName> accounts, State state) {
        events.publishEvent(new UserAccountStateRequested(
                accounts.stream().map(UserAccountName::value).collect(Collectors.toSet()), state));
    }

    @Transactional
    @RolesAllowed("INVESTMENT_MANAGE_ACCOUNTS")
    public void linkAccount(UUID id, String name) {
        update(id, investment -> investment.linkUserAccount(new UserAccountName(name)));
    }

    @Transactional
    @RolesAllowed("INVESTMENT_MANAGE_ACCOUNTS")
    public void unlinkAccount(UUID id, String name) {
        update(id, investment -> {
            UserAccountName account = new UserAccountName(name);
            requireNotEmailAccount(investment, account);
            investment.unlinkUserAccount(account);
        });
    }

    /** The account named after the investor's email is how the investor signs in; it goes with the investment. */
    private static void requireNotEmailAccount(Investment investment, UserAccountName account) {
        if (investment.email() != null && account.value().equals(investment.email().value())) {
            throw new IllegalStateException("The investor's email account cannot be removed");
        }
    }

    private void update(UUID id, Consumer<Investment> change) {
        Investment investment = repository.findForUpdate(new InvestmentId(id))
                .orElseThrow(() -> new IllegalArgumentException("Investment not found"));
        change.accept(investment);
        repository.save(investment);
    }

    static void requireStorable(BigDecimal value) {
        if (value == null) {
            throw new IllegalArgumentException("A value is required");
        }
        try {
            if (value.setScale(12, RoundingMode.UNNECESSARY).precision() > 38) {
                throw new IllegalArgumentException("Value is too large");
            }
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Use at most 12 decimal places", e);
        }
    }
}
