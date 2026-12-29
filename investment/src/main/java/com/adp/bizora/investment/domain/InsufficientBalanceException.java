package com.adp.bizora.investment.domain;

import javax.money.MonetaryAmount;

/**
 * Raised when a withdrawal is larger than the money still invested.
 */
public class InsufficientBalanceException extends InvestmentException {

    private final MonetaryAmount available;

    public InsufficientBalanceException(MonetaryAmount available) {
        super(Field.AMOUNT, "This is more than the money still invested.");
        this.available = available;
    }

    public MonetaryAmount available() {
        return available;
    }
}
