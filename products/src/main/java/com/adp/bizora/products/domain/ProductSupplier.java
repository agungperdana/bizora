package com.adp.bizora.products.domain;

import java.util.Objects;
import java.util.UUID;

public record ProductSupplier(UUID id, PartyId supplierId, EffectivePeriod period, String note) {
    public ProductSupplier {
        Objects.requireNonNull(id, "Supplier relationship id is required");
        Objects.requireNonNull(supplierId, "Supplier id is required");
        Objects.requireNonNull(period, "Supplier effective period is required");
        note = DomainValues.optionalText(note, "Supplier note", 500);
    }
}
