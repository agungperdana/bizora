package com.adp.bizora.investment;

import java.math.BigDecimal;

/**
 * Raised when a withdrawal is larger than the money the investor has invested.
 */
public class InsufficientBalanceException extends InvestmentException {

    private final BigDecimal available;

    public InsufficientBalanceException(BigDecimal available) {
        super(Field.AMOUNT, "This is more than the investor has invested.");
        this.available = available;
    }

    public BigDecimal available() {
        return available;
    }
}
