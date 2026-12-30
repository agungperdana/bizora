package com.adp.bizora.security.domain;

import java.util.Locale;

/** A role's name, kept in upper case so that names differing only in case are the same role. */
public record RoleName(String value) {
    public RoleName {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Role name is required");
        }
        value = value.strip().toUpperCase(Locale.ROOT);
        if (value.length() > 50) {
            throw new IllegalArgumentException("Role name must be at most 50 characters");
        }
    }
}
