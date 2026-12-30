package com.adp.bizora.shared.money;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Currency;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MoneyTest {

    private static final Currency USD = Currency.getInstance("USD");
    private static final Currency EUR = Currency.getInstance("EUR");
    private static final Currency JPY = Currency.getInstance("JPY");
    private static final Instant OBSERVED = Instant.parse("2026-01-01T10:00:00Z");

    private static Money money(String amount, Currency currency) {
        return new Money(new BigDecimal(amount), currency);
    }

    @Test
    void supportsSignedAmountsAndRejectsMixedCurrencyArithmetic() {
        assertEquals(money("-3", USD), money("2", USD).subtract(money("5", USD)));
        assertEquals(money("2", USD), money("-3", USD).add(money("5", USD)));
        assertThrows(IllegalArgumentException.class, () -> money("1", USD).add(money("1", EUR)));
        assertThrows(IllegalArgumentException.class, () -> money("1", USD).subtract(money("1", EUR)));
    }

    @Test
    void convertsUsingTargetPrecisionAndHalfEvenRounding() {
        ExchangeRate usdToEur = new ExchangeRate(USD, EUR, new BigDecimal("1.005"), OBSERVED);
        assertEquals(money("1.00", EUR), usdToEur.convert(money("1", USD)));
        assertEquals(money("3.02", EUR), usdToEur.convert(money("3", USD)));
        assertEquals(money("-3.02", EUR), usdToEur.convert(money("-3", USD)));

        ExchangeRate usdToYen = new ExchangeRate(USD, JPY, new BigDecimal("150.5"), OBSERVED);
        assertEquals(money("150", JPY), usdToYen.convert(money("1", USD)));
        assertEquals(money("452", JPY), usdToYen.convert(money("3", USD)));
    }

    @Test
    void rejectsInvalidRatesAndConversions() {
        assertThrows(IllegalArgumentException.class, () -> new ExchangeRate(USD, EUR, BigDecimal.ZERO, OBSERVED));
        assertThrows(IllegalArgumentException.class, () -> new ExchangeRate(USD, EUR, BigDecimal.ONE.negate(), OBSERVED));
        assertThrows(IllegalArgumentException.class, () -> new ExchangeRate(USD, USD, new BigDecimal("2"), OBSERVED));
        assertThrows(NullPointerException.class, () -> new ExchangeRate(USD, EUR, BigDecimal.ONE, null));
        ExchangeRate rate = new ExchangeRate(USD, EUR, BigDecimal.ONE, OBSERVED);
        assertThrows(IllegalArgumentException.class, () -> rate.convert(money("1", EUR)));
        assertThrows(NullPointerException.class, () -> rate.convert(null));
        ExchangeRate pseudoCurrency = new ExchangeRate(USD, Currency.getInstance("XXX"), BigDecimal.ONE, OBSERVED);
        assertThrows(IllegalArgumentException.class, () -> pseudoCurrency.convert(money("1", USD)));
    }

    @Test
    void retainsTheObservationTimeAsPartOfTheRate() {
        ExchangeRate rate = new ExchangeRate(USD, EUR, BigDecimal.ONE, OBSERVED);
        assertEquals(OBSERVED, rate.observedAt());
        assertNotEquals(rate, new ExchangeRate(USD, EUR, BigDecimal.ONE, OBSERVED.plusSeconds(1)));
    }
}
