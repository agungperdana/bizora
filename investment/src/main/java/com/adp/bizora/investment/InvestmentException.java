package com.adp.bizora.investment;

/**
 * Raised when a request cannot be completed. The message is suitable for showing to users.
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
        INVESTOR, NAME, PHONE, EMAIL, NOTE, AMOUNT, DATE
    }
}
