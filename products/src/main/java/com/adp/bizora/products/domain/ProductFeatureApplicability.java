package com.adp.bizora.products.domain;

import java.util.Objects;
import java.util.UUID;

public record ProductFeatureApplicability(UUID id, ProductFeatureId featureId, EffectivePeriod period,
                                         ProductFeatureCategory category) {
    public ProductFeatureApplicability {
        Objects.requireNonNull(id, "Feature applicability id is required");
        Objects.requireNonNull(featureId, "Feature id is required");
        Objects.requireNonNull(period, "Feature effective period is required");
        Objects.requireNonNull(category, "Feature category is required");
    }
}
