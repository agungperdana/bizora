package com.adp.bizora.investment.infrastructure.persistence;

import com.adp.bizora.investment.domain.IdentityNumber;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class IdentityNumberConverter implements AttributeConverter<IdentityNumber, String> {

    @Override
    public String convertToDatabaseColumn(IdentityNumber attribute) {
        return attribute == null ? null : attribute.value();
    }

    @Override
    public IdentityNumber convertToEntityAttribute(String column) {
        return column == null ? null : new IdentityNumber(column);
    }
}
