package com.adp.bizora.products.domain;

import java.util.Objects;

/** Independent catalog entity; children are resolved by their parent reference, not nested aggregates. */
public record ProductCategory(ProductCategoryId categoryId, String name, String note, ProductCategoryId parentId) {
    public ProductCategory {
        Objects.requireNonNull(categoryId, "Category id is required");
        name = DomainValues.requiredText(name, "Category name", 120);
        note = DomainValues.optionalText(note, "Category note", 500);
        if (categoryId.equals(parentId)) {
            throw new IllegalArgumentException("A category cannot be its own parent");
        }
    }
}
