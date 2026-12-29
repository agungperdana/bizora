package com.adp.bizora.investment.domain;

import com.adp.bizora.investment.domain.InvestmentException.Field;
import com.google.i18n.phonenumbers.NumberParseException;
import com.google.i18n.phonenumbers.PhoneNumberUtil;
import com.google.i18n.phonenumbers.PhoneNumberUtil.PhoneNumberFormat;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.Objects;

/**
 * A phone number in international (E.164) form, such as {@code +6281234567890}, with the kind of line it
 * belongs to: mobile, landline, or other.
 */
@Embeddable
public record PhoneNumber(
        @Column(name = "phone_number", length = 16) String number,
        @Column(name = "phone_type", length = 10) PhoneType type) {

    private static final PhoneNumberUtil UTIL = PhoneNumberUtil.getInstance();

    public PhoneNumber {
        Objects.requireNonNull(number, "number");
        Objects.requireNonNull(type, "type");
        if (!number.matches("\\+[1-9]\\d{4,14}")) {
            throw new IllegalArgumentException("Not an E.164 phone number: " + number);
        }
    }

    /**
     * Reads a number as people write it, such as {@code 0812-3456-7890} or {@code +62 21 555 0100}, and finds
     * out whether it is a mobile or landline number.
     *
     * @param defaultRegion the country of numbers written without a country code, such as {@code ID}
     */
    public static PhoneNumber parse(String text, String defaultRegion) {
        com.google.i18n.phonenumbers.Phonenumber.PhoneNumber parsed;
        try {
            parsed = UTIL.parse(text, defaultRegion);
        } catch (NumberParseException e) {
            throw new InvestmentException(Field.PHONE, "Please enter a valid phone number.");
        }
        if (!UTIL.isValidNumber(parsed)) {
            throw new InvestmentException(Field.PHONE, "Please enter a valid phone number.");
        }
        PhoneType type = switch (UTIL.getNumberType(parsed)) {
            case MOBILE -> PhoneType.MOBILE;
            case FIXED_LINE -> PhoneType.LANDLINE;
            default -> PhoneType.OTHER;
        };
        return new PhoneNumber(UTIL.format(parsed, PhoneNumberFormat.E164), type);
    }

    public boolean isMobile() {
        return type == PhoneType.MOBILE;
    }

    /** The number written for people, such as {@code +62 812-3456-7890}. */
    public String display() {
        try {
            return UTIL.format(UTIL.parse(number, null), PhoneNumberFormat.INTERNATIONAL);
        } catch (NumberParseException e) {
            return number;
        }
    }

    @Override
    public String toString() {
        return number;
    }
}
