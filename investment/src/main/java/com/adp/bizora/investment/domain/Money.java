package com.adp.bizora.investment.domain;

import com.adp.bizora.investment.domain.InvestmentException.Field;

import javax.money.CurrencyUnit;
import javax.money.Monetary;
import javax.money.MonetaryAmount;
import java.math.BigDecimal;

/**
 * Money rules shared by the investment domain, built on the JSR 354 Money API.
 */
public final class Money {

    /** The largest amount that can be stored: 17 digits before the decimal point. */
    public static final BigDecimal MAX_AMOUNT = new BigDecimal("99999999999999999.99");

    /** Amounts are stored with at most this many decimal places. */
    public static final int MAX_FRACTION_DIGITS = 2;

    private Money() {
    }

    public static MonetaryAmount of(BigDecimal number, CurrencyUnit currency) {
        return Monetary.getDefaultAmountFactory().setCurrency(currency).setNumber(number).create();
    }

    public static MonetaryAmount zero(CurrencyUnit currency) {
        return of(BigDecimal.ZERO, currency);
    }

    public static BigDecimal toDecimal(MonetaryAmount amount) {
        return amount.getNumber().numberValue(BigDecimal.class);
    }

    /** The number of decimal places allowed for a currency, such as 2 for US dollars and 0 for Japanese yen. */
    public static int fractionDigits(CurrencyUnit currency) {
        return Math.max(0, Math.min(MAX_FRACTION_DIGITS, currency.getDefaultFractionDigits()));
    }

    /** Checks an amount of money moving in or out of an investment. */
    static void requirePositive(MonetaryAmount amount) {
        if (amount == null || !amount.isPositive()) {
            throw new InvestmentException(Field.AMOUNT, "Please enter an amount greater than zero.");
        }
        BigDecimal number = toDecimal(amount);
        int digits = fractionDigits(amount.getCurrency());
        if (number.stripTrailingZeros().scale() > digits) {
            throw new InvestmentException(Field.AMOUNT, digits == 0
                    ? "Please enter a whole amount, without decimals."
                    : "Please use at most " + digits + " decimal places.");
        }
        if (number.compareTo(MAX_AMOUNT) > 0) {
            throw new InvestmentException(Field.AMOUNT, "This amount is too large.");
        }
    }
}
