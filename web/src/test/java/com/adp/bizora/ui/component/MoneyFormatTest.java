package com.adp.bizora.ui.component;

import com.adp.bizora.shared.money.Money;
import org.junit.jupiter.api.Test;

import javax.money.CurrencyUnit;
import javax.money.Monetary;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyFormatTest {

    private static final CurrencyUnit IDR = Monetary.getCurrency("IDR");
    private static final CurrencyUnit USD = Monetary.getCurrency("USD");

    private final MoneyFormat rupiah = new MoneyFormat("IDR", "Rp", "id-ID", 0);

    @Test
    void formatsTheDefaultCurrencyWithItsSymbolAndOthersWithTheirCode() {
        assertThat(rupiah.format(MoneyFormat.of(new BigDecimal("12500000"), IDR))).isEqualTo("Rp 12.500.000");
        assertThat(rupiah.format(MoneyFormat.of(BigDecimal.ZERO, IDR))).isEqualTo("Rp 0");
        assertThat(rupiah.format(MoneyFormat.of(new BigDecimal("2500.5"), USD))).isEqualTo("USD 2.500,50");
        assertThat(rupiah.format(new Money(new BigDecimal("2500"), Currency.getInstance("JPY"))))
                .isEqualTo("JPY 2.500");
        assertThat(rupiah.signed(MoneyFormat.of(new BigDecimal("1000"), IDR), false)).isEqualTo("\u2212 Rp 1.000");
        assertThat(rupiah.date(LocalDate.of(2026, 12, 29))).isEqualTo("29 Dec 2026");
        assertThat(rupiah.currencies().getFirst()).isEqualTo(IDR);
        assertThat(rupiah.currencyLabel(USD)).isEqualTo("USD · US Dollar");
    }

    @Test
    void readsAmountsAsPeopleTypeThem() {
        assertThat(rupiah.parse("10.000.000", IDR)).isEqualTo(MoneyFormat.of(new BigDecimal("10000000"), IDR));
        assertThat(rupiah.parse("  Rp 1.500 ", IDR)).isEqualTo(MoneyFormat.of(new BigDecimal("1500"), IDR));
        assertThat(rupiah.parse("USD 1.234,56", USD)).isEqualTo(MoneyFormat.of(new BigDecimal("1234.56"), USD));
        assertThat(rupiah.parse("JPY 1.234", Monetary.getCurrency("JPY")))
                .isEqualTo(MoneyFormat.of(new BigDecimal("1234"), Monetary.getCurrency("JPY")));
    }

    @Test
    void exactAmountsPreserveInstallmentRemaindersWithoutChangingNormalFormatting() {
        Money value = new Money(new BigDecimal("33.334"), Currency.getInstance("IDR"));
        assertThat(rupiah.formatExact(value)).isEqualTo("Rp 33,334");
        assertThat(rupiah.parseExact("Rp 33,334", IDR).getNumber().numberValueExact(BigDecimal.class))
                .isEqualByComparingTo(value.amount());
        assertThat(rupiah.format(value)).isEqualTo("Rp 33");
        assertThatThrownBy(() -> rupiah.parseExact("0,1234567890123", IDR))
                .hasMessage("Please use at most 12 decimal places.");
    }

    @Test
    void explainsWhatIsWrongWithInvalidAmounts() {
        assertThatThrownBy(() -> rupiah.parse("", IDR)).hasMessage("Please enter an amount.");
        assertThatThrownBy(() -> rupiah.parse("12,5", IDR)).hasMessage("Please enter a whole amount, without decimals.");
        assertThatThrownBy(() -> rupiah.parse("ten", IDR)).hasMessage("Please enter numbers only.");
        assertThatThrownBy(() -> rupiah.parse("1,234", USD)).hasMessage("Please use at most 2 decimal places.");
    }

    @Test
    void exactProductQuantitiesRoundTripWithConfiguredSeparators() {
        BigDecimal quantity = new BigDecimal("1234.123456789012");
        assertThat(rupiah.numberExact(quantity)).isEqualTo("1.234,123456789012");
        assertThat(rupiah.parseExact(rupiah.numberExact(quantity), IDR).getNumber().numberValueExact(BigDecimal.class))
                .isEqualByComparingTo(quantity);
    }
}
