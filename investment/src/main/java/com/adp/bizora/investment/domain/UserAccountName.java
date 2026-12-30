package com.adp.bizora.investment.domain;

/** A symbolic reference to an application user account by name. */
public record UserAccountName(String value) {
    public UserAccountName {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("User account name is required");
        }
        value = value.strip();
        if (value.length() > 120) {
            throw new IllegalArgumentException("User account name must be at most 120 characters");
        }
    }
}
