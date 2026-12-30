package com.adp.bizora.investment.domain;

public record EmailAddress(String value) {
    public EmailAddress {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Email address is required");
        }
        // Lower case, so that the same address cannot be used twice with different capitals.
        value = value.strip().toLowerCase(java.util.Locale.ROOT);
    }
}
