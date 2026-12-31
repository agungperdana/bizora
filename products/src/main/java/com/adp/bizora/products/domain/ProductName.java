package com.adp.bizora.products.domain;

public record ProductName(String value) {
    public ProductName {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Product name is required");
        }
        value = value.strip();
        if (value.length() > 120) {
            throw new IllegalArgumentException("Product name must be at most 120 characters");
        }
    }
}
