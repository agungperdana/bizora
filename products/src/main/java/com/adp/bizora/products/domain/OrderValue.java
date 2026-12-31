package com.adp.bizora.products.domain;

import java.math.BigDecimal;

/** Inclusive order-value bounds in the associated price component's currency. */
public record OrderValue(BigDecimal min, BigDecimal max) {
    public OrderValue {
        min = DomainValues.nonNegative(min, "Minimum order value");
        max = DomainValues.nonNegative(max, "Maximum order value");
        if (max.compareTo(min) < 0) {
            throw new IllegalArgumentException("Maximum order value cannot be less than minimum order value");
        }
    }

    public boolean contains(BigDecimal amount) {
        BigDecimal value = DomainValues.nonNegative(amount, "Order value");
        return value.compareTo(min) >= 0 && value.compareTo(max) <= 0;
    }
}
