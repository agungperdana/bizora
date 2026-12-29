package com.adp.bizora.ui.component;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Formats and reads money amounts in the configured currency, and formats dates.
 * Defaults to Indonesian Rupiah, for example {@code Rp 10.000.000}.
 */
@Component
public class MoneyFormat {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    private final String symbol;
    private final int fractionDigits;
    private final char groupingSeparator;
    private final char decimalSeparator;
    private final DecimalFormat format;

    public MoneyFormat(@Value("${bizora.currency.symbol:Rp}") String symbol,
                       @Value("${bizora.currency.locale:id-ID}") String locale,
                       @Value("${bizora.currency.fraction-digits:0}") int fractionDigits) {
        this.symbol = symbol;
        this.fractionDigits = fractionDigits;
        DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.forLanguageTag(locale));
        this.groupingSeparator = symbols.getGroupingSeparator();
        this.decimalSeparator = symbols.getDecimalSeparator();
        this.format = new DecimalFormat("#,##0", symbols);
        format.setMinimumFractionDigits(fractionDigits);
        format.setMaximumFractionDigits(fractionDigits);
        format.setRoundingMode(RoundingMode.HALF_UP);
    }

    public String symbol() {
        return symbol;
    }

    /** For example {@code Rp 10.000.000}. */
    public String format(BigDecimal amount) {
        return symbol + " " + number(amount);
    }

    /** The amount without the currency symbol, for example {@code 10.000.000}. */
    public String number(BigDecimal amount) {
        synchronized (format) {
            return format.format(amount);
        }
    }

    public String date(LocalDate date) {
        return DATE.format(date);
    }

    /**
     * Reads an amount typed by a user, such as {@code 10.000.000} or {@code Rp 1.500}.
     *
     * @throws IllegalArgumentException with a user-friendly message if the text isn't a valid amount
     */
    public BigDecimal parse(String text) {
        String value = text == null ? "" : text.strip();
        if (value.regionMatches(true, 0, symbol, 0, symbol.length())) {
            value = value.substring(symbol.length());
        }
        StringBuilder normalized = new StringBuilder();
        for (char c : value.toCharArray()) {
            if (Character.isDigit(c)) {
                normalized.append(c);
            } else if (c == decimalSeparator && fractionDigits > 0) {
                normalized.append('.');
            } else if (c == decimalSeparator) {
                throw new IllegalArgumentException("Please enter a whole amount, without decimals.");
            } else if (c != groupingSeparator && !Character.isWhitespace(c) && c != '\u00a0') {
                throw new IllegalArgumentException("Please enter numbers only.");
            }
        }
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Please enter an amount.");
        }
        BigDecimal amount;
        try {
            amount = new BigDecimal(normalized.toString());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Please enter a valid amount.");
        }
        if (amount.stripTrailingZeros().scale() > fractionDigits) {
            throw new IllegalArgumentException("Please use at most " + fractionDigits + " decimal places.");
        }
        return amount;
    }
}
