package com.adp.bizora.investment.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.Objects;
import java.util.UUID;

/**
 * Identifies an investment.
 */
@Embeddable
public record InvestmentId(@Column(name = "id", nullable = false, updatable = false) UUID value) {

    public InvestmentId {
        Objects.requireNonNull(value, "value");
    }

    public static InvestmentId generate() {
        return new InvestmentId(UUID.randomUUID());
    }

    /**
     * Reads an id from its text form, as in a link.
     *
     * @throws IllegalArgumentException if the text isn't an investment id
     */
    public static InvestmentId parse(String text) {
        return new InvestmentId(UUID.fromString(text));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
