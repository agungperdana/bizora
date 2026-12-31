package com.adp.bizora.products.domain;

public record ProductCode(String value) {
    public ProductCode {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Product code is required");
        }
        value = value.strip();
        if (value.length() > 50) {
            throw new IllegalArgumentException("Product code must be at most 50 characters");
        }
    }
}
