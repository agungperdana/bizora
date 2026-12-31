package com.adp.bizora.products.domain;

import java.util.Objects;
import java.util.UUID;

public record ProductFeatureId(UUID value) {
    public ProductFeatureId {
        Objects.requireNonNull(value, "Product feature id is required");
    }
}
