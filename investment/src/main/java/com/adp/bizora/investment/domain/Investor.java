package com.adp.bizora.investment.domain;

import com.adp.bizora.investment.domain.InvestmentException.Field;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;

import java.util.Objects;
import java.util.Optional;

/**
 * The person who makes an investment. The identity number and name are required; the email address and phone
 * number are optional.
 */
@Embeddable
public record Investor(
        @Column(name = "identity_number", nullable = false, length = IdentityNumber.MAX_LENGTH)
        IdentityNumber identityNumber,
        @Column(name = "investor_name", nullable = false, length = Investor.MAX_NAME_LENGTH)
        String name,
        @Column(name = "email", length = EmailAddress.MAX_LENGTH)
        EmailAddress email,
        @Embedded
        PhoneNumber phone) {

    public static final int MAX_NAME_LENGTH = 120;

    public Investor {
        Objects.requireNonNull(identityNumber, "identityNumber");
        name = name == null ? "" : name.strip().replaceAll("\\s+", " ");
        if (name.isEmpty()) {
            throw new InvestmentException(Field.NAME, "Please enter the investor's name.");
        }
        if (name.length() > MAX_NAME_LENGTH) {
            throw new InvestmentException(Field.NAME, "A name can be at most " + MAX_NAME_LENGTH + " characters.");
        }
    }

    public Optional<EmailAddress> emailAddress() {
        return Optional.ofNullable(email);
    }

    public Optional<PhoneNumber> phoneNumber() {
        return Optional.ofNullable(phone);
    }
}
