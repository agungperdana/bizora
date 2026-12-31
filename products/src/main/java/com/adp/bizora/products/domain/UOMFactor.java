package com.adp.bizora.products.domain;

import java.math.BigDecimal;
import java.util.Objects;

/** A direct multiplicative conversion; the source unit is the owning aggregate. */
public record UOMFactor(UnitOfMeasureId targetId, BigDecimal factor) {
    public UOMFactor {
        Objects.requireNonNull(targetId, "Target unit id is required");
        factor = DomainValues.positive(factor, "Conversion factor");
    }
}
