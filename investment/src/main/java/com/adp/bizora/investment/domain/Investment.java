package com.adp.bizora.investment.domain;

import com.adp.bizora.investment.domain.InvestmentException.Field;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import javax.money.CurrencyUnit;
import javax.money.MonetaryAmount;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * An investor's money in the business: the aggregate root of the investment domain.
 *
 * <p>An investment starts with an initial amount in one currency. More money can be added later, and money can
 * be withdrawn as long as the investment doesn't go below zero. All money moving in or out uses the investment's
 * currency.
 */
@Entity
@Table(name = "investment")
public class Investment {

    @EmbeddedId
    private InvestmentId id;

    @Embedded
    private Investor investor;

    @Column(name = "currency", nullable = false, updatable = false, length = 3)
    private CurrencyUnit currency;

    @Column(name = "initial_amount", nullable = false, updatable = false, precision = 19, scale = 2)
    private BigDecimal initialAmount;

    @Column(name = "opened_on", nullable = false, updatable = false)
    private LocalDate openedOn;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JoinColumn(name = "investment_id", nullable = false, updatable = false)
    @OrderBy("date ASC, recordedAt ASC")
    private List<Movement> movements = new ArrayList<>();

    /** For the persistence provider. */
    protected Investment() {
    }

    private Investment(InvestmentId id, Investor investor, MonetaryAmount initialAmount, LocalDate openedOn,
                       Instant createdAt) {
        this.id = id;
        this.investor = investor;
        this.currency = initialAmount.getCurrency();
        this.initialAmount = Money.toDecimal(initialAmount);
        this.openedOn = openedOn;
        this.createdAt = createdAt;
    }

    /**
     * Opens a new investment.
     *
     * @param openedOn the day the initial amount was invested; it can't be in the future
     */
    public static Investment open(InvestmentId id, Investor investor, MonetaryAmount initialAmount,
                                  LocalDate openedOn, Clock clock) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(investor, "investor");
        Money.requirePositive(initialAmount);
        requireDate(openedOn, clock);
        return new Investment(id, investor, initialAmount, openedOn, clock.instant());
    }

    /** Records more money the investor puts in. */
    public Movement topUp(MonetaryAmount amount, LocalDate date, String note, Clock clock) {
        return record(MovementType.TOP_UP, amount, date, note, clock);
    }

    /**
     * Records money the investor takes out.
     *
     * @throws InsufficientBalanceException if the amount is more than the balance
     */
    public Movement withdraw(MonetaryAmount amount, LocalDate date, String note, Clock clock) {
        requireAmount(amount);
        MonetaryAmount balance = balance();
        if (amount.isGreaterThan(balance)) {
            throw new InsufficientBalanceException(balance);
        }
        return record(MovementType.WITHDRAWAL, amount, date, note, clock);
    }

    private Movement record(MovementType type, MonetaryAmount amount, LocalDate date, String note, Clock clock) {
        requireAmount(amount);
        requireDate(date, clock);
        if (date.isBefore(openedOn)) {
            throw new InvestmentException(Field.DATE, "The date can't be before the investment started.");
        }
        Movement movement = new Movement(type, amount, date, note(note), clock.instant());
        movements.add(movement);
        return movement;
    }

    private void requireAmount(MonetaryAmount amount) {
        Money.requirePositive(amount);
        if (!amount.getCurrency().equals(currency)) {
            throw new InvestmentException(Field.CURRENCY,
                    "This investment is in " + currency.getCurrencyCode() + ". Please use the same currency.");
        }
    }

    private static void requireDate(LocalDate date, Clock clock) {
        if (date == null) {
            throw new InvestmentException(Field.DATE, "Please choose a date.");
        }
        if (date.isAfter(LocalDate.now(clock))) {
            throw new InvestmentException(Field.DATE, "The date can't be in the future.");
        }
    }

    private static String note(String note) {
        if (note == null || note.isBlank()) {
            return null;
        }
        String trimmed = note.strip();
        if (trimmed.length() > Movement.MAX_NOTE_LENGTH) {
            throw new InvestmentException(Field.NOTE,
                    "A note can be at most " + Movement.MAX_NOTE_LENGTH + " characters.");
        }
        return trimmed;
    }

    public InvestmentId id() {
        return id;
    }

    public Investor investor() {
        return investor;
    }

    public CurrencyUnit currency() {
        return currency;
    }

    public MonetaryAmount initialAmount() {
        return Money.of(initialAmount, currency);
    }

    public LocalDate openedOn() {
        return openedOn;
    }

    public Instant createdAt() {
        return createdAt;
    }

    /** Money added after the investment was opened, oldest first. */
    public List<Movement> movements() {
        return Collections.unmodifiableList(movements);
    }

    /** The initial amount plus all money added since. */
    public MonetaryAmount totalInvested() {
        return total(MovementType.TOP_UP).add(initialAmount());
    }

    public MonetaryAmount totalWithdrawn() {
        return total(MovementType.WITHDRAWAL);
    }

    /** The money still invested. */
    public MonetaryAmount balance() {
        return totalInvested().subtract(totalWithdrawn());
    }

    /** The day money last moved in or out, which is the opening day if nothing has moved since. */
    public LocalDate lastActivity() {
        return movements.stream().map(Movement::date).max(LocalDate::compareTo).orElse(openedOn);
    }

    private MonetaryAmount total(MovementType type) {
        return movements.stream()
                .filter(movement -> movement.type() == type)
                .map(Movement::amount)
                .reduce(Money.zero(currency), MonetaryAmount::add);
    }
}
