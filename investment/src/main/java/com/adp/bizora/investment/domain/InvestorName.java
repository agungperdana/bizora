package com.adp.bizora.investment.domain;

public record InvestorName(String value) {
    public InvestorName {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Investor name is required");
        }
        value = value.strip();
    }
}
