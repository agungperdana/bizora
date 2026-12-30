package com.adp.bizora.investment.domain;

/** The investor's identifier as entered by the user, such as {@code INV-001}. */
public record InvestorId(String value) {
    public InvestorId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Investor id is required");
        }
        value = value.strip();
        if (value.length() > 50) {
            throw new IllegalArgumentException("Investor id must be at most 50 characters");
        }
    }
}
