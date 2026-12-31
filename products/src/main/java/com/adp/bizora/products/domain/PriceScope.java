package com.adp.bizora.products.domain;

import java.util.Objects;

/** Null references are unrestricted; matching is by identity, never by display labels. */
public record PriceScope(GeographicAreaId areaId, ProductCategoryId categoryId, PartyId organizationId,
                         PartyId customerId, ProductFeatureId featureId) {
    public static PriceScope unrestricted() {
        return new PriceScope(null, null, null, null, null);
    }

    public boolean isBasic() {
        return areaId == null && categoryId == null && organizationId == null && customerId == null && featureId == null;
    }

    public boolean matches(PriceScope requested) {
        Objects.requireNonNull(requested, "Price scope is required");
        return DomainValues.matches(areaId, requested.areaId)
                && DomainValues.matches(categoryId, requested.categoryId)
                && DomainValues.matches(organizationId, requested.organizationId)
                && DomainValues.matches(customerId, requested.customerId)
                && DomainValues.matches(featureId, requested.featureId);
    }
}
