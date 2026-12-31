package com.adp.bizora.loan.domain;

import com.adp.bizora.shared.money.Money;

import java.util.Objects;

/** Fixed monetary interest for one agreed period. */
public record InterestTerms(Money amount, Period period) {

    public InterestTerms {
        Objects.requireNonNull(amount, "Interest amount is required");
        Objects.requireNonNull(period, "Interest period is required");
        if (amount.amount().signum() < 0) {
            throw new IllegalArgumentException("Interest amount cannot be negative");
        }
    }

    public enum Period {
        DAY,
        WEEK,
        MONTH,
        YEAR
    }
}
