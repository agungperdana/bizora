package com.adp.bizora.products.domain;

/** Symbolic reference to a supplier, organization, or customer managed outside this aggregate. */
public record PartyId(String value) {
    public PartyId {
        value = DomainValues.requiredText(value, "Party id", 120);
    }
}
