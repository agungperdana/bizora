package com.adp.bizora.loan.domain;

import com.adp.bizora.shared.money.Money;

import java.time.LocalDate;
import java.util.Objects;

public record LoanPayment(Money amount, LocalDate date, String note) {

    public LoanPayment {
        Objects.requireNonNull(amount, "Payment amount is required");
        Objects.requireNonNull(date, "Payment date is required");
        if (amount.amount().signum() <= 0) {
            throw new IllegalArgumentException("Payment amount must be greater than zero");
        }
        note = optionalText(note, "Payment note");
    }

    private static String optionalText(String value, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String text = value.strip();
        if (text.length() > 500) {
            throw new IllegalArgumentException(field + " must be at most 500 characters");
        }
        return text;
    }
}
