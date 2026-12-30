package com.adp.bizora.investment.domain;

import com.adp.bizora.shared.money.Money;

import java.time.Instant;
import java.util.Objects;

/** A monetary change recorded in the order it was applied to an investment. */
public record InvestmentMovement(Type type, Money amount, Instant occurredAt) {

    public enum Type {
        OPENING, INCREASE, WITHDRAWAL, CLOSING_WITHDRAWAL, REOPENING
    }

    public InvestmentMovement {
        Objects.requireNonNull(type, "Movement type is required");
        Objects.requireNonNull(amount, "Movement amount is required");
        Objects.requireNonNull(occurredAt, "Movement time is required");
        if (type == Type.REOPENING) {
            if (amount.amount().signum() != 0) {
                throw new IllegalArgumentException("Reopening does not move money");
            }
        } else if (amount.amount().signum() < 0
                || (type != Type.CLOSING_WITHDRAWAL && amount.amount().signum() == 0)) {
            throw new IllegalArgumentException("Movement amount must be greater than zero");
        }
    }
}
