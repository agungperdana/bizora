package com.adp.bizora.ui;

import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class LocaleProviderTest {

    private final LocaleProvider provider = new LocaleProvider();

    @Test
    void providesOnlyEnglishUsAndIndonesianIndonesia() {
        assertThat(provider.getProvidedLocales())
                .containsExactly(Locale.forLanguageTag("en-US"), Locale.forLanguageTag("id-ID"));
    }

    @Test
    void translatesIndonesianAndFallsBackToTheMessageKey() {
        assertThat(provider.getTranslation("Products", Locale.forLanguageTag("id-ID"))).isEqualTo("Produk");
        assertThat(provider.getTranslation("Loans", Locale.forLanguageTag("id-ID"))).isEqualTo("Pinjaman");
        assertThat(provider.getTranslation("Interest", Locale.forLanguageTag("id-ID"))).isEqualTo("Bunga");
        assertThat(provider.getTranslation("{0} loans", Locale.forLanguageTag("id-ID"), 2))
                .isEqualTo("2 pinjaman");
        assertThat(provider.getTranslation("Untranslated message", Locale.forLanguageTag("id-ID")))
                .isEqualTo("Untranslated message");
        assertThat(provider.getTranslation("Products", Locale.forLanguageTag("en-US"))).isEqualTo("Products");
    }

    @Test
    void formatsTranslatedMessages() {
        assertThat(provider.getTranslation("User accounts ({0})", Locale.forLanguageTag("id-ID"), 3))
                .isEqualTo("Akun pengguna (3)");
        assertThat(provider.getTranslation("The investor's share is {0}%. This records the profit; it does not "
                        + "transfer funds.", Locale.forLanguageTag("en-US"), "50"))
                .isEqualTo("The investor's share is 50%. This records the profit; it does not transfer funds.");
        assertThat(provider.getTranslation("Home · Bizora", Locale.forLanguageTag("id-ID")))
                .isEqualTo("Beranda · Bizora");
    }

    @Test
    void translatesLoanActionsValidationAndPaymentPlanMessages() {
        Locale indonesia = Locale.forLanguageTag("id-ID");
        assertThat(provider.getTranslation("Lender name is required", indonesia))
                .isEqualTo("Nama pemberi pinjaman wajib diisi");
        assertThat(provider.getTranslation("Record payment", indonesia)).isEqualTo("Catat pembayaran");
        assertThat(provider.getTranslation("Installment {0} due date", indonesia, 2))
                .isEqualTo("Tanggal jatuh tempo angsuran 2");
        assertThat(provider.getTranslation("Total payable: {0} · Planned interest: {1}", indonesia, "100", "20"))
                .isEqualTo("Total pembayaran: 100 · Bunga terencana: 20");
        assertThat(provider.getTranslation("Payment exceeds the outstanding balance", indonesia))
                .isEqualTo("Pembayaran melebihi saldo terutang");
        assertThat(provider.getTranslation("Small icons", indonesia)).isEqualTo("Ikon kecil");
        assertThat(provider.getTranslation("Total loan · {0}", indonesia, "IDR"))
                .isEqualTo("Total pinjaman · IDR");
    }
}
