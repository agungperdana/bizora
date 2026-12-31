package com.adp.bizora.products.domain;

import java.util.Objects;

public record CostScope(GeographicAreaId areaId, ProductFeatureId featureId, PartyId partyId) {
    public static CostScope unrestricted() {
        return new CostScope(null, null, null);
    }

    public boolean isBasic() {
        return areaId == null && featureId == null && partyId == null;
    }

    public boolean matches(CostScope requested) {
        Objects.requireNonNull(requested, "Cost scope is required");
        return DomainValues.matches(areaId, requested.areaId)
                && DomainValues.matches(featureId, requested.featureId)
                && DomainValues.matches(partyId, requested.partyId);
    }
}
