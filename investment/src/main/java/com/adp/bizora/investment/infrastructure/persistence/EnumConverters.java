package com.adp.bizora.investment.infrastructure.persistence;

import com.adp.bizora.investment.domain.MovementType;
import com.adp.bizora.investment.domain.PhoneType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Store enum values by name in plain text columns, the same way on every database.
 */
public final class EnumConverters {

    private EnumConverters() {
    }

    @Converter(autoApply = true)
    public static class MovementTypeConverter implements AttributeConverter<MovementType, String> {

        @Override
        public String convertToDatabaseColumn(MovementType attribute) {
            return attribute == null ? null : attribute.name();
        }

        @Override
        public MovementType convertToEntityAttribute(String column) {
            return column == null ? null : MovementType.valueOf(column);
        }
    }

    @Converter(autoApply = true)
    public static class PhoneTypeConverter implements AttributeConverter<PhoneType, String> {

        @Override
        public String convertToDatabaseColumn(PhoneType attribute) {
            return attribute == null ? null : attribute.name();
        }

        @Override
        public PhoneType convertToEntityAttribute(String column) {
            return column == null ? null : PhoneType.valueOf(column);
        }
    }
}
