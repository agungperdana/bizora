package com.adp.bizora.products.domain;

import java.util.Objects;
import java.util.UUID;

public record ProductCategoryClassification(UUID id, ProductCategoryId categoryId, EffectivePeriod period,
                                            boolean primary, String comment) {
    public ProductCategoryClassification {
        Objects.requireNonNull(id, "Classification id is required");
        Objects.requireNonNull(categoryId, "Category id is required");
        Objects.requireNonNull(period, "Classification effective period is required");
        comment = DomainValues.optionalText(comment, "Classification comment", 500);
    }
}
