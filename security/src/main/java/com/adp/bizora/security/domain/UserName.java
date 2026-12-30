package com.adp.bizora.security.domain;

public record UserName(String value) {
    public UserName {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("User name is required");
        }
        value = value.strip();
        if (value.length() > 120) {
            throw new IllegalArgumentException("User name must be at most 120 characters");
        }
    }
}
