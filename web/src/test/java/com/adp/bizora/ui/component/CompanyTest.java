package com.adp.bizora.ui.component;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CompanyTest {

    @Test
    void companyNameReplacesBizoraInPageTitles() {
        Company company = new Company("  PT  Maju   Jaya ");

        assertThat(company.name()).hasValue("PT Maju Jaya");
        assertThat(company.title("Home \u00B7 Bizora")).isEqualTo("Home \u00B7 PT Maju Jaya");
        assertThat(company.title("Untitled")).isEqualTo("Untitled");
    }

    @Test
    void withoutACompanyNameBizoraIsShown() {
        Company company = new Company(" ");

        assertThat(company.name()).isEmpty();
        assertThat(company.displayName()).isEqualTo("Bizora");
        assertThat(company.title("Home \u00B7 Bizora")).isEqualTo("Home \u00B7 Bizora");
    }
}
