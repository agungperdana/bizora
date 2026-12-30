package com.adp.bizora.investment.domain;

public record PhoneNumber(String value) {
    public PhoneNumber {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Phone number is required");
        }
        value = value.strip();
    }
}
