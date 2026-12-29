package com.adp.bizora.investment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import javax.money.CurrencyUnit;
import javax.money.MonetaryAmount;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Money added to, or withdrawn from, an investment. Movements belong to their {@link Investment} and are only
 * created through it.
 */
@Entity
@Table(name = "investment_movement")
public class Movement {

    public static final int MAX_NOTE_LENGTH = 500;

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "type", nullable = false, updatable = false, length = 20)
    private MovementType type;

    @Column(name = "amount", nullable = false, updatable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "currency", nullable = false, updatable = false, length = 3)
    private CurrencyUnit currency;

    @Column(name = "movement_date", nullable = false, updatable = false)
    private LocalDate date;

    @Column(name = "note", length = MAX_NOTE_LENGTH)
    private String note;

    @Column(name = "recorded_at", nullable = false, updatable = false)
    private Instant recordedAt;

    /** For the persistence provider. */
    protected Movement() {
    }

    Movement(MovementType type, MonetaryAmount amount, LocalDate date, String note, Instant recordedAt) {
        this.id = UUID.randomUUID();
        this.type = type;
        this.amount = Money.toDecimal(amount);
        this.currency = amount.getCurrency();
        this.date = date;
        this.note = note;
        this.recordedAt = recordedAt;
    }

    public UUID id() {
        return id;
    }

    public MovementType type() {
        return type;
    }

    public MonetaryAmount amount() {
        return Money.of(amount, currency);
    }

    public LocalDate date() {
        return date;
    }

    public Optional<String> note() {
        return Optional.ofNullable(note);
    }

    public Instant recordedAt() {
        return recordedAt;
    }
}
