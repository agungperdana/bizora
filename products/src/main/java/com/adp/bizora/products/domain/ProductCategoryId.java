package com.adp.bizora.products.domain;

import java.util.Objects;
import java.util.UUID;

public record ProductCategoryId(UUID value) {
    public ProductCategoryId {
        Objects.requireNonNull(value, "Product category id is required");
    }
}
