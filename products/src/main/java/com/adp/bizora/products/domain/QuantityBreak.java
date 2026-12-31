package com.adp.bizora.products.domain;

import java.math.BigDecimal;

/** Inclusive quantity bounds. */
public record QuantityBreak(BigDecimal min, BigDecimal max) {
    public QuantityBreak {
        min = DomainValues.nonNegative(min, "Minimum quantity");
        max = DomainValues.nonNegative(max, "Maximum quantity");
        if (max.compareTo(min) < 0) {
            throw new IllegalArgumentException("Maximum quantity cannot be less than minimum quantity");
        }
    }

    public boolean contains(BigDecimal quantity) {
        BigDecimal value = DomainValues.nonNegative(quantity, "Order quantity");
        return value.compareTo(min) >= 0 && value.compareTo(max) <= 0;
    }
}
