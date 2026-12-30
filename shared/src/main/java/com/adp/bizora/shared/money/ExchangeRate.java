package com.adp.bizora.shared.money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Currency;
import java.util.Objects;

/** Target currency units per source unit, and the time the rate was observed. */
public record ExchangeRate(Currency source, Currency target, BigDecimal factor, Instant observedAt) {
    public ExchangeRate {
        Objects.requireNonNull(source, "Source currency is required");
        Objects.requireNonNull(target, "Target currency is required");
        Objects.requireNonNull(factor, "Exchange rate is required");
        Objects.requireNonNull(observedAt, "Exchange rate observation time is required");
        if (factor.signum() <= 0) {
            throw new IllegalArgumentException("Exchange rate must be greater than zero");
        }
        if (source.equals(target) && factor.compareTo(BigDecimal.ONE) != 0) {
            throw new IllegalArgumentException("Exchange rate for the same currency must be one");
        }
        factor = factor.stripTrailingZeros();
    }

    /** Converts at this rate, rounding to the target currency's standard precision using HALF_EVEN. */
    public Money convert(Money amount) {
        Objects.requireNonNull(amount, "Amount is required");
        if (!source.equals(amount.currency())) {
            throw new IllegalArgumentException("Amount currency must match the exchange rate source");
        }
        int fractionDigits = target.getDefaultFractionDigits();
        if (fractionDigits < 0) {
            throw new IllegalArgumentException("Target currency has no standard fraction digits");
        }
        return new Money(amount.amount().multiply(factor).setScale(fractionDigits, RoundingMode.HALF_EVEN), target);
    }
}
