package com.adp.bizora.products.domain;

import java.util.Objects;
import java.util.UUID;

public record ProductIdentification(UUID id, ProductCode code, ProductIdentificationType type, String note) {
    public ProductIdentification {
        Objects.requireNonNull(id, "Identification id is required");
        Objects.requireNonNull(code, "Identification code is required");
        Objects.requireNonNull(type, "Identification type is required");
        note = DomainValues.optionalText(note, "Identification note", 500);
    }
}
