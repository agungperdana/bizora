package com.adp.bizora.security.domain;

/** A password as stored: only its hash, never the plain text. */
public record Password(String hash) {
    public Password {
        if (hash == null || hash.isBlank()) {
            throw new IllegalArgumentException("Password hash is required");
        }
    }

    @Override
    public String toString() {
        return "Password[protected]";
    }
}
