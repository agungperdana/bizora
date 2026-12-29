package com.adp.bizora.investment.domain;

import com.adp.bizora.investment.domain.InvestmentException.Field;

import java.util.Locale;

/**
 * The number on an investor's identity document, such as a national identity number (NIK) or a passport
 * number. Letters are stored in upper case, and spaces are removed.
 */
public record IdentityNumber(String value) {

    public static final int MAX_LENGTH = 40;

    public IdentityNumber {
        if (value == null || value.isBlank()) {
            throw new InvestmentException(Field.IDENTITY_NUMBER, "Please enter the investor's identity number.");
        }
        value = value.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
        if (value.length() < 4 || value.length() > MAX_LENGTH) {
            throw new InvestmentException(Field.IDENTITY_NUMBER,
                    "An identity number has 4 to " + MAX_LENGTH + " characters.");
        }
        if (!value.matches("[A-Z0-9./-]+") || !value.matches(".*\\d.*")) {
            throw new InvestmentException(Field.IDENTITY_NUMBER,
                    "Please use only the letters, digits, dots, slashes, and dashes on the document.");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
