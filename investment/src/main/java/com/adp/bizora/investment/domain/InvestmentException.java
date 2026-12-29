package com.adp.bizora.investment.domain;

/**
 * Raised when a domain rule is broken. The message is suitable for showing to users.
 */
public class InvestmentException extends RuntimeException {

    private final Field field;

    public InvestmentException(Field field, String message) {
        super(message);
        this.field = field;
    }

    /** The input the problem relates to, so a form can highlight it. */
    public Field field() {
        return field;
    }

    public enum Field {
        INVESTMENT, IDENTITY_NUMBER, NAME, EMAIL, PHONE, AMOUNT, CURRENCY, DATE, NOTE
    }
}
