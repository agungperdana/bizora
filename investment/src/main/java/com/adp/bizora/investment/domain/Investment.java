package com.adp.bizora.investment.domain;

import com.adp.bizora.shared.money.Money;

import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * One investment belonging to one investor. Persistence must enforce that an investor ID
 * and an email address each belong to at most one investment. Monetary operations do not transfer funds.
 */
public final class Investment {

    private static final int MAX_USER_ACCOUNTS = 3;

    private final InvestmentId investmentId;
    private final InvestorId investorId;
    private final InvestorName investorName;
    private final EmailAddress email;
    private final PhoneNumber phone;
    private final InvestStart investStart;
    private final ProfitSharing profitSharing;
    private final List<InvestmentMovement> history = new ArrayList<>();
    private final List<ProfitRecord> profits = new ArrayList<>();
    private final Set<UserAccountName> userAccounts = new HashSet<>();

    private Investment(InvestmentId investmentId, InvestorId investorId, InvestorName investorName,
                       EmailAddress email, PhoneNumber phone, Money investAmount, InvestStart investStart,
                       ProfitSharing profitSharing, Instant occurredAt) {
        this.investmentId = Objects.requireNonNull(investmentId, "Investment id is required");
        this.investorId = Objects.requireNonNull(investorId, "Investor id is required");
        this.investorName = Objects.requireNonNull(investorName, "Investor name is required");
        // Not checked here: investments stored before these became mandatory may have none.
        this.email = email;
        this.phone = phone;
        this.investStart = Objects.requireNonNull(investStart, "Invest start is required");
        this.profitSharing = Objects.requireNonNull(profitSharing, "Profit sharing is required");
        history.add(new InvestmentMovement(InvestmentMovement.Type.OPENING, requirePositive(investAmount), occurredAt));
    }

    public static Investment create(InvestmentId investmentId, InvestorId investorId, InvestorName investorName,
                                    EmailAddress email, PhoneNumber phone, Money investAmount, InvestStart investStart,
                                    ProfitSharing profitSharing, Instant occurredAt) {
        Objects.requireNonNull(email, "Email address is required");
        Objects.requireNonNull(phone, "Phone number is required");
        if (!email.value().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new IllegalArgumentException("Email address is not valid");
        }
        return new Investment(investmentId, investorId, investorName, email, phone, investAmount, investStart,
                profitSharing, occurredAt);
    }

    /** Rebuilds an aggregate by replaying its recorded movements in application order. */
    public static Investment restore(InvestmentId investmentId, InvestorId investorId, InvestorName investorName,
                                     EmailAddress email, PhoneNumber phone, InvestStart investStart,
                                     ProfitSharing profitSharing, List<InvestmentMovement> movements,
                                     Set<UserAccountName> accounts, List<ProfitRecord> profits) {
        Objects.requireNonNull(movements, "Investment history is required");
        Objects.requireNonNull(accounts, "User accounts are required");
        if (movements.isEmpty() || movements.getFirst() == null
                || movements.getFirst().type() != InvestmentMovement.Type.OPENING) {
            throw new IllegalArgumentException("Investment history must start with an opening");
        }
        InvestmentMovement opening = movements.getFirst();
        Investment investment = new Investment(investmentId, investorId, investorName, email, phone, opening.amount(),
                investStart, profitSharing, opening.occurredAt());
        Money balance = opening.amount();
        boolean closed = false;
        for (InvestmentMovement movement : movements.subList(1, movements.size())) {
            Objects.requireNonNull(movement, "Investment movement is required");
            if (closed != (movement.type() == InvestmentMovement.Type.REOPENING)) {
                throw new IllegalStateException(closed ? "Investment is closed" : "Investment is not closed");
            }
            switch (movement.type()) {
                case REOPENING -> closed = false;
                case OPENING -> throw new IllegalArgumentException("Investment cannot be opened twice");
                case INCREASE -> balance = balance.add(movement.amount());
                case WITHDRAWAL -> {
                    balance = balance.subtract(movement.amount());
                    if (balance.amount().signum() < 0) {
                        throw new IllegalArgumentException("Amount exceeds the investment balance");
                    }
                }
                case CLOSING_WITHDRAWAL -> {
                    if (!balance.equals(movement.amount())) {
                        throw new IllegalArgumentException("Closing withdrawal must equal the remaining balance");
                    }
                    closed = true;
                    balance = Money.zero(balance.currency());
                }
            }
            investment.history.add(movement);
        }
        accounts.forEach(investment::linkUserAccount);
        investment.profits.addAll(profits);
        return investment;
    }

    public InvestmentId investmentId() {
        return investmentId;
    }

    public InvestorId investorId() {
        return investorId;
    }

    public InvestorName investorName() {
        return investorName;
    }

    public EmailAddress email() {
        return email;
    }

    public PhoneNumber phone() {
        return phone;
    }

    /** Symbolic user account references; account registration is managed separately. */
    public Set<UserAccountName> userAccounts() {
        return Set.copyOf(userAccounts);
    }

    public void linkUserAccount(UserAccountName accountName) {
        addUserAccount(userAccounts, accountName);
    }

    /** Adds a name to a list of accounts, such as one still being entered, under the rules for an investor. */
    public static void addUserAccount(Set<UserAccountName> userAccounts, UserAccountName accountName) {
        Objects.requireNonNull(accountName, "User account name is required");
        if (userAccounts.contains(accountName)) {
            throw new IllegalArgumentException("User account is already linked");
        }
        if (userAccounts.size() >= MAX_USER_ACCOUNTS) {
            throw new IllegalStateException("An investor can have at most three user accounts");
        }
        userAccounts.add(accountName);
    }

    public void unlinkUserAccount(UserAccountName accountName) {
        Objects.requireNonNull(accountName, "User account name is required");
        if (!userAccounts.remove(accountName)) {
            throw new IllegalArgumentException("User account is not linked");
        }
    }

    /** The currently invested balance, after increases and withdrawals. */
    public Money investAmount() {
        Money balance = Money.zero(history.getFirst().amount().currency());
        for (InvestmentMovement movement : history) {
            balance = switch (movement.type()) {
                case OPENING, INCREASE -> balance.add(movement.amount());
                case WITHDRAWAL, CLOSING_WITHDRAWAL -> balance.subtract(movement.amount());
                case REOPENING -> balance;
            };
        }
        return balance;
    }

    /** Movements in the order applied, including the opening and closing entries. */
    public List<InvestmentMovement> history() {
        return List.copyOf(history);
    }

    public InvestStart investStart() {
        return investStart;
    }

    public ProfitSharing profitSharing() {
        return profitSharing;
    }

    public boolean isClosed() {
        return history.getLast().type() == InvestmentMovement.Type.CLOSING_WITHDRAWAL;
    }

    public void increase(Money amount, Instant occurredAt) {
        requireOpen();
        investAmount().add(requirePositive(amount));
        history.add(new InvestmentMovement(InvestmentMovement.Type.INCREASE, amount, occurredAt));
    }

    public void withdraw(Money amount, Instant occurredAt) {
        requireOpen();
        if (investAmount().subtract(requirePositive(amount)).amount().signum() < 0) {
            throw new IllegalArgumentException("Amount exceeds the investment balance");
        }
        history.add(new InvestmentMovement(InvestmentMovement.Type.WITHDRAWAL, amount, occurredAt));
    }

    /** Closes the investment and returns the amount withdrawn from its remaining balance. */
    public Money close(Instant occurredAt) {
        requireOpen();
        Money withdrawn = investAmount();
        history.add(new InvestmentMovement(InvestmentMovement.Type.CLOSING_WITHDRAWAL, withdrawn, occurredAt));
        return withdrawn;
    }

    /** Opens a closed investment again, with a zero balance. */
    public void reopen(Instant occurredAt) {
        if (!isClosed()) {
            throw new IllegalStateException("Investment is not closed");
        }
        history.add(new InvestmentMovement(InvestmentMovement.Type.REOPENING,
                Money.zero(investAmount().currency()), occurredAt));
    }

    /** Records a business profit and returns the investor's share, by the profit-sharing percentage. */
    public Money recordProfit(Money businessProfit, Instant occurredAt) {
        requireOpen();
        investAmount().add(requirePositive(businessProfit));
        int decimals = Math.max(0, businessProfit.currency().getDefaultFractionDigits());
        Money share = new Money(businessProfit.amount().multiply(profitSharing.value())
                .movePointLeft(2).setScale(decimals, RoundingMode.HALF_UP), businessProfit.currency());
        profits.add(new ProfitRecord(businessProfit, share, occurredAt));
        return share;
    }

    /** Profits in the order recorded. */
    public List<ProfitRecord> profits() {
        return List.copyOf(profits);
    }

    /** The investor's share of all recorded profits. */
    public Money totalProfit() {
        return profits.stream().map(ProfitRecord::investorShare)
                .reduce(Money.zero(investAmount().currency()), Money::add);
    }

    private void requireOpen() {
        if (isClosed()) {
            throw new IllegalStateException("Investment is closed");
        }
    }

    private static Money requirePositive(Money amount) {
        Objects.requireNonNull(amount, "Amount is required");
        if (amount.amount().signum() <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        return amount;
    }
}
