package com.adp.bizora.ui.component;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** The {@code bizora.*} settings in {@code application.yaml}. */
@ConfigurationProperties("bizora")
public record BizoraProperties(@DefaultValue("") String companyName, @DefaultValue CurrencySettings currency) {

    public record CurrencySettings(@DefaultValue("IDR") String code,
                                   @DefaultValue("Rp") String symbol,
                                   @DefaultValue("id-ID") String locale,
                                   @DefaultValue("0") int fractionDigits) {
    }
}
