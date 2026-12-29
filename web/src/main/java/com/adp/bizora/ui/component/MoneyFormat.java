package com.adp.bizora.ui.component;

import com.adp.bizora.investment.domain.Money;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.money.CurrencyUnit;
import javax.money.Monetary;
import javax.money.MonetaryAmount;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Formats and reads money, and formats dates. The default currency, Indonesian Rupiah unless configured
 * otherwise, is shown with its symbol, for example {@code Rp 10.000.000}; other currencies are shown with their
 * code, for example {@code USD 2.500,00}.
 */
@Component
public class MoneyFormat {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    private final CurrencyUnit defaultCurrency;
    private final String symbol;
    private final int fractionDigits;
    private final DecimalFormatSymbols symbols;

    public MoneyFormat(@Value("${bizora.currency.code:IDR}") String currencyCode,
                       @Value("${bizora.currency.symbol:Rp}") String symbol,
                       @Value("${bizora.currency.locale:id-ID}") String locale,
                       @Value("${bizora.currency.fraction-digits:0}") int fractionDigits) {
        this.defaultCurrency = Monetary.getCurrency(currencyCode);
        this.symbol = symbol;
        this.fractionDigits = Math.min(fractionDigits, Money.MAX_FRACTION_DIGITS);
        this.symbols = DecimalFormatSymbols.getInstance(Locale.forLanguageTag(locale));
    }

    /** The currency new investments use unless another is chosen. */
    public CurrencyUnit defaultCurrency() {
        return defaultCurrency;
    }

    /** All currencies, the default first and the rest by code. */
    public List<CurrencyUnit> currencies() {
        return Stream.concat(Stream.of(defaultCurrency), Monetary.getCurrencies().stream()
                        .filter(currency -> !currency.equals(defaultCurrency))
                        .sorted(Comparator.comparing(CurrencyUnit::getCurrencyCode)))
                .toList();
    }

    /** For example {@code IDR · Indonesian Rupiah}. */
    public String currencyLabel(CurrencyUnit currency) {
        String code = currency.getCurrencyCode();
        try {
            return code + " · " + Currency.getInstance(code).getDisplayName(Locale.ENGLISH);
        } catch (IllegalArgumentException e) {
            return code;
        }
    }

    /** {@code Rp} for the default currency, otherwise the currency code, such as {@code USD}. */
    public String symbol(CurrencyUnit currency) {
        return currency.equals(defaultCurrency) ? symbol : currency.getCurrencyCode();
    }

    /** For example {@code Rp 10.000.000}. */
    public String format(MonetaryAmount amount) {
        return symbol(amount.getCurrency()) + " " + number(amount);
    }

    /** An amount in the default currency, for example {@code Rp 10.000.000}. */
    public String format(BigDecimal amount) {
        return format(Money.of(amount, defaultCurrency));
    }

    /** With a plus or minus sign, for example {@code + Rp 10.000.000}. */
    public String signed(MonetaryAmount amount, boolean incoming) {
        return (incoming ? "+ " : "\u2212 ") + format(amount);
    }

    /** The amount without the currency, for example {@code 10.000.000}. */
    public String number(MonetaryAmount amount) {
        return number(Money.toDecimal(amount), amount.getCurrency());
    }

    public String number(BigDecimal number, CurrencyUnit currency) {
        int digits = fractionDigits(currency);
        DecimalFormat format = new DecimalFormat("#,##0", symbols);
        format.setMinimumFractionDigits(digits);
        format.setMaximumFractionDigits(digits);
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format.format(number);
    }

    public String date(LocalDate date) {
        return DATE.format(date);
    }

    /**
     * Reads an amount typed by a user, such as {@code 10.000.000} or {@code Rp 1.500}.
     *
     * @throws IllegalArgumentException with a user-friendly message if the text isn't a valid amount
     */
    public MonetaryAmount parse(String text, CurrencyUnit currency) {
        String value = text == null ? "" : text.strip();
        String prefix = symbol(currency);
        if (value.regionMatches(true, 0, prefix, 0, prefix.length())) {
            value = value.substring(prefix.length());
        }
        int digits = fractionDigits(currency);
        StringBuilder normalized = new StringBuilder();
        for (char c : value.toCharArray()) {
            if (Character.isDigit(c)) {
                normalized.append(c);
            } else if (c == symbols.getDecimalSeparator() && digits > 0) {
                normalized.append('.');
            } else if (c == symbols.getDecimalSeparator()) {
                throw new IllegalArgumentException("Please enter a whole amount, without decimals.");
            } else if (c != symbols.getGroupingSeparator() && !Character.isWhitespace(c) && c != '\u00a0') {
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
        if (amount.stripTrailingZeros().scale() > digits) {
            throw new IllegalArgumentException("Please use at most " + digits + " decimal places.");
        }
        return Money.of(amount, currency);
    }

    private int fractionDigits(CurrencyUnit currency) {
        return currency.equals(defaultCurrency) ? fractionDigits : Money.fractionDigits(currency);
    }
}
