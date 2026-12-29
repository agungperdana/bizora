package com.adp.bizora.ui.component;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyFormatTest {

    private final MoneyFormat rupiah = new MoneyFormat("Rp", "id-ID", 0);

    @Test
    void formatsRupiahWithIndonesianGrouping() {
        assertThat(rupiah.format(new BigDecimal("12500000"))).isEqualTo("Rp 12.500.000");
        assertThat(rupiah.format(BigDecimal.ZERO)).isEqualTo("Rp 0");
        assertThat(rupiah.date(LocalDate.of(2026, 12, 29))).isEqualTo("29 Dec 2026");
    }

    @Test
    void readsAmountsAsPeopleTypeThem() {
        assertThat(rupiah.parse("10.000.000")).isEqualByComparingTo("10000000");
        assertThat(rupiah.parse("  Rp 1.500 ")).isEqualByComparingTo("1500");
        assertThat(rupiah.parse("2500000")).isEqualByComparingTo("2500000");
    }

    @Test
    void explainsWhatIsWrongWithInvalidAmounts() {
        assertThatThrownBy(() -> rupiah.parse("")).hasMessage("Please enter an amount.");
        assertThatThrownBy(() -> rupiah.parse("12,5")).hasMessage("Please enter a whole amount, without decimals.");
        assertThatThrownBy(() -> rupiah.parse("ten")).hasMessage("Please enter numbers only.");
    }

    @Test
    void supportsCurrenciesWithDecimals() {
        MoneyFormat dollars = new MoneyFormat("$", "en-US", 2);
        assertThat(dollars.format(new BigDecimal("1234.5"))).isEqualTo("$ 1,234.50");
        assertThat(dollars.parse("1,234.56")).isEqualByComparingTo("1234.56");
        assertThatThrownBy(() -> dollars.parse("1.234")).hasMessage("Please use at most 2 decimal places.");
    }
}
