package com.adp.bizora.investment.infrastructure.persistence;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import javax.money.CurrencyUnit;
import javax.money.Monetary;

/**
 * Stores a currency as its ISO 4217 code, such as {@code IDR}.
 */
@Converter(autoApply = true)
public class CurrencyUnitConverter implements AttributeConverter<CurrencyUnit, String> {

    @Override
    public String convertToDatabaseColumn(CurrencyUnit attribute) {
        return attribute == null ? null : attribute.getCurrencyCode();
    }

    @Override
    public CurrencyUnit convertToEntityAttribute(String column) {
        return column == null ? null : Monetary.getCurrency(column);
    }
}
