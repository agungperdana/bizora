package com.adp.bizora.investment.domain;

import com.adp.bizora.investment.domain.InvestmentException.Field;

/**
 * An email address, checked for a plausible form.
 */
public record EmailAddress(String value) {

    public static final int MAX_LENGTH = 160;

    public EmailAddress {
        value = value == null ? "" : value.strip();
        if (value.length() > MAX_LENGTH) {
            throw new InvestmentException(Field.EMAIL, "An email address can be at most " + MAX_LENGTH + " characters.");
        }
        if (!value.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new InvestmentException(Field.EMAIL, "Please enter a valid email address.");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
