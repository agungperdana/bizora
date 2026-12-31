package com.adp.bizora.ui.component;

import com.adp.bizora.shared.money.Money;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.money.CurrencyUnit;
import javax.money.Monetary;
import javax.money.MonetaryAmount;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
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

    private static final int MAX_FRACTION_DIGITS = 12;

    private final CurrencyUnit defaultCurrency;
    private final String symbol;
    private final int fractionDigits;
    private final DecimalFormatSymbols symbols;

    @Autowired
    public MoneyFormat(BizoraProperties properties) {
        this(properties.currency().code(), properties.currency().symbol(), properties.currency().locale(),
                properties.currency().fractionDigits());
    }

    public MoneyFormat(String currencyCode, String symbol, String locale, int fractionDigits) {
        this.defaultCurrency = Monetary.getCurrency(currencyCode);
        this.symbol = symbol;
        this.fractionDigits = Math.min(fractionDigits, MAX_FRACTION_DIGITS);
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
            return code + " · " + Currency.getInstance(code).getDisplayName(
                    com.adp.bizora.ui.LocaleSupport.current());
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
        return format(of(amount, defaultCurrency));
    }

    public String format(Money amount) {
        return format(of(amount.amount(), Monetary.getCurrency(amount.currency().getCurrencyCode())));
    }

    /** Shows exact balances, including installment rounding remainders. */
    public String formatExact(Money amount) {
        CurrencyUnit currency = Monetary.getCurrency(amount.currency().getCurrencyCode());
        DecimalFormat format = new DecimalFormat("#,##0", symbols);
        format.setMinimumFractionDigits(fractionDigits(currency));
        format.setMaximumFractionDigits(MAX_FRACTION_DIGITS);
        format.setRoundingMode(RoundingMode.UNNECESSARY);
        return symbol(currency) + " " + format.format(amount.amount());
    }

    /** Exact decimal quantities using the same separators as money input. */
    public String numberExact(BigDecimal amount) {
        DecimalFormat format = new DecimalFormat("#,##0.############", symbols);
        format.setRoundingMode(RoundingMode.UNNECESSARY);
        return format.format(amount);
    }

    /** With a plus or minus sign, for example {@code + Rp 10.000.000}. */
    public String signed(MonetaryAmount amount, boolean incoming) {
        return (incoming ? "+ " : "\u2212 ") + format(amount);
    }

    /** The amount without the currency, for example {@code 10.000.000}. */
    public String number(MonetaryAmount amount) {
        return number(amount == null ? BigDecimal.ZERO : amount.getNumber().numberValue(BigDecimal.class),
                amount == null ? defaultCurrency : amount.getCurrency());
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
        return date.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy",
                com.adp.bizora.ui.LocaleSupport.current()));
    }

    /**
     * Reads an amount typed by a user, such as {@code 10.000.000} or {@code Rp 1.500}.
     *
     * @throws IllegalArgumentException with a user-friendly message if the text isn't a valid amount
     */
    public MonetaryAmount parse(String text, CurrencyUnit currency) {
        return parse(text, currency, fractionDigits(currency));
    }

    /** Reads exact recorded amounts without rounding to the display currency's default precision. */
    public MonetaryAmount parseExact(String text, CurrencyUnit currency) {
        return parse(text, currency, MAX_FRACTION_DIGITS);
    }

    private MonetaryAmount parse(String text, CurrencyUnit currency, int digits) {
        String value = text == null ? "" : text.strip();
        String prefix = symbol(currency);
        if (value.regionMatches(true, 0, prefix, 0, prefix.length())) {
            value = value.substring(prefix.length());
        }
        StringBuilder normalized = new StringBuilder();
        for (char c : value.toCharArray()) {
            if (Character.isDigit(c)) {
                normalized.append(c);
            } else if (c == symbols.getDecimalSeparator() && digits > 0) {
                normalized.append('.');
            } else if (c == symbols.getDecimalSeparator()) {
                throw new IllegalArgumentException(com.adp.bizora.ui.component.Ui.translate(
                        "Please enter a whole amount, without decimals."));
            } else if (c != symbols.getGroupingSeparator() && !Character.isWhitespace(c) && c != '\u00a0') {
                throw new IllegalArgumentException(com.adp.bizora.ui.component.Ui.translate("Please enter numbers only."));
            }
        }
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException(com.adp.bizora.ui.component.Ui.translate("Please enter an amount."));
        }
        BigDecimal amount;
        try {
            amount = new BigDecimal(normalized.toString());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(com.adp.bizora.ui.component.Ui.translate("Please enter a valid amount."));
        }
        if (amount.stripTrailingZeros().scale() > digits) {
            throw new IllegalArgumentException(com.adp.bizora.ui.component.Ui.translate(
                    "Please use at most {0} decimal places.", digits));
        }
        return of(amount, currency);
    }

    private int fractionDigits(CurrencyUnit currency) {
        return currency.equals(defaultCurrency) ? fractionDigits
                : Math.max(0, Math.min(MAX_FRACTION_DIGITS, currency.getDefaultFractionDigits()));
    }

    public static MonetaryAmount of(BigDecimal amount, CurrencyUnit currency) {
        return Monetary.getDefaultAmountFactory()
                .setCurrency(currency)
                .setNumber(amount)
                .create();
    }
}
