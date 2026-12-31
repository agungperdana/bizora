package com.adp.bizora.products.domain;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

/** Quantity in the component product's unit of measure needed for one unit of the parent product. */
public record ProductComponent(UUID id, ProductId productId, BigDecimal quantity, ProductComponentType type,
                               EffectivePeriod period, String note) {
    public ProductComponent {
        Objects.requireNonNull(id, "Component id is required");
        Objects.requireNonNull(productId, "Component product id is required");
        quantity = DomainValues.positive(quantity, "Component quantity");
        Objects.requireNonNull(type, "Component type is required");
        Objects.requireNonNull(period, "Component effective period is required");
        note = DomainValues.optionalText(note, "Component note", 500);
    }
}
