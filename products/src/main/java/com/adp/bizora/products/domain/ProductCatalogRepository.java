package com.adp.bizora.products.domain;

import java.util.List;

public interface ProductCatalogRepository {
    /** Serializes catalog and relationship writes, including cycle checks across aggregates. */
    void lock();
    List<UnitOfMeasure> units();
    List<ProductCategory> categories();
    List<ProductFeature> features();
    void save(UnitOfMeasure unit);
    void save(ProductCategory category);
    void save(ProductFeature feature);
    void remove(UnitOfMeasureId id);
    void remove(ProductCategoryId id);
    void remove(ProductFeatureId id);
}
