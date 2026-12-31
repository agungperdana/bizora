package com.adp.bizora.products.infrastructure.persistence;

import com.adp.bizora.products.domain.*;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

@Entity
@Table(name = "bizora_product_management_lock")
class ProductManagementLock {
    @Id int id;
    protected ProductManagementLock() {}
}

@Entity
@Table(name = "bizora_product_unit")
class UnitRecord {
    @Id UUID id;
    @Column(nullable = false, length = 120) String name;
    @Column(length = 500) String note;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50) UOMType type;
    @Version long version;
    @ElementCollection
    @CollectionTable(name = "bizora_product_unit_factor", joinColumns = @JoinColumn(name = "unit_id"))
    Set<FactorRow> factors = new HashSet<>();
    protected UnitRecord() {}
    UnitRecord(UnitOfMeasure unit) {
        id = unit.unitId().value();
        update(unit);
    }
    void update(UnitOfMeasure unit) {
        name = unit.name(); note = unit.note(); type = unit.type();
        factors.clear();
        unit.factors().forEach(factor -> factors.add(new FactorRow(factor)));
    }
    UnitOfMeasure definition() {
        return UnitOfMeasure.create(new UnitOfMeasureId(id), name, note, type);
    }
    UnitOfMeasure toDomain(Function<UUID, UnitRecord> target) {
        UnitOfMeasure unit = definition();
        factors.forEach(row -> unit.addFactor(target.apply(row.targetId).definition(), row.factor));
        return unit;
    }
    @Embeddable
    public static class FactorRow {
        @Column(name = "target_id", nullable = false) UUID targetId;
        @Column(nullable = false, precision = 38, scale = 12) BigDecimal factor;
        protected FactorRow() {}
        FactorRow(UOMFactor value) {
            targetId = value.targetId().value(); factor = value.factor();
        }
    }
}

@Entity
@Table(name = "bizora_product_category")
class CategoryRecord {
    @Id UUID id;
    @Column(nullable = false, length = 120) String name;
    @Column(length = 500) String note;
    @Column(name = "parent_id") UUID parentId;
    @Version long version;
    protected CategoryRecord() {}
    CategoryRecord(ProductCategory category) {
        id = category.categoryId().value(); update(category);
    }
    void update(ProductCategory category) {
        name = category.name(); note = category.note();
        parentId = category.parentId() == null ? null : category.parentId().value();
    }
    ProductCategory toDomain() {
        return new ProductCategory(new ProductCategoryId(id), name, note,
                parentId == null ? null : new ProductCategoryId(parentId));
    }
}

@Entity
@Table(name = "bizora_product_feature")
class FeatureRecord {
    @Id UUID id;
    @Column(name = "feature_value", nullable = false, length = 120) String value;
    @Column(length = 500) String note;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50) ProductFeatureType type;
    @Version long version;
    protected FeatureRecord() {}
    FeatureRecord(ProductFeature feature) {
        id = feature.featureId().value(); update(feature);
    }
    void update(ProductFeature feature) {
        value = feature.value(); note = feature.note(); type = feature.type();
    }
    ProductFeature toDomain() {
        return new ProductFeature(new ProductFeatureId(id), value, note, type);
    }
}
