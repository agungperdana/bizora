package com.adp.bizora.products.domain;

import java.util.Objects;
import java.util.UUID;

public record UnitOfMeasureId(UUID value) {
    public UnitOfMeasureId {
        Objects.requireNonNull(value, "Unit of measure id is required");
    }
}
