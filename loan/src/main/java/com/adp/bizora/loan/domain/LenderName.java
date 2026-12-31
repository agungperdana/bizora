package com.adp.bizora.loan.domain;

import java.util.Objects;

public record LenderName(String value) {

    public LenderName {
        Objects.requireNonNull(value, "Lender name is required");
        value = value.strip();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("Lender name is required");
        }
        if (value.length() > 120) {
            throw new IllegalArgumentException("Lender name must be at most 120 characters");
        }
    }
}
