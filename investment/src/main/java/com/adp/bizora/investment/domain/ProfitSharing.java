package com.adp.bizora.investment.domain;

import java.math.BigDecimal;
import java.util.Objects;

/** Profit-sharing percentage, from 0 to 100 inclusive. */
public record ProfitSharing(BigDecimal value) {
    public ProfitSharing {
        Objects.requireNonNull(value, "Profit sharing is required");
        if (value.signum() < 0 || value.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Profit sharing must be between 0 and 100");
        }
        value = value.stripTrailingZeros();
    }
}
