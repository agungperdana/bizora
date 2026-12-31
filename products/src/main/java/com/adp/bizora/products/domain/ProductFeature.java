package com.adp.bizora.products.domain;

import java.util.Objects;

public record ProductFeature(ProductFeatureId featureId, String value, String note, ProductFeatureType type) {
    public ProductFeature {
        Objects.requireNonNull(featureId, "Feature id is required");
        value = DomainValues.requiredText(value, "Feature value", 120);
        note = DomainValues.optionalText(note, "Feature note", 500);
        Objects.requireNonNull(type, "Feature type is required");
    }
}
