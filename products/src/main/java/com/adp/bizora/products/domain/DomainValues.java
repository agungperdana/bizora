package com.adp.bizora.products.domain;

import java.math.BigDecimal;
import java.util.Objects;

final class DomainValues {
    private DomainValues() {
    }

    static String requiredText(String value, String label, int maximum) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " is required");
        }
        return checkedText(value, label, maximum);
    }

    static String optionalText(String value, String label, int maximum) {
        return value == null || value.isBlank() ? null : checkedText(value, label, maximum);
    }

    private static String checkedText(String value, String label, int maximum) {
        String text = value.strip();
        if (text.length() > maximum) {
            throw new IllegalArgumentException(label + " must be at most " + maximum + " characters");
        }
        return text;
    }

    static BigDecimal nonNegative(BigDecimal value, String label) {
        Objects.requireNonNull(value, label + " is required");
        if (value.signum() < 0) {
            throw new IllegalArgumentException(label + " cannot be negative");
        }
        return value.stripTrailingZeros();
    }

    static BigDecimal positive(BigDecimal value, String label) {
        BigDecimal result = nonNegative(value, label);
        if (result.signum() == 0) {
            throw new IllegalArgumentException(label + " must be greater than zero");
        }
        return result;
    }

    static <T> boolean matches(T restriction, T requested) {
        return restriction == null || restriction.equals(requested);
    }
}
