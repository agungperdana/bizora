package com.adp.bizora.products.infrastructure.persistence;

import com.adp.bizora.products.domain.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
class JpaProductRepository implements ProductRepository, ProductCatalogRepository {
    private final EntityManager entityManager;

    JpaProductRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public void lock() {
        if (entityManager.find(ProductManagementLock.class, 1, LockModeType.PESSIMISTIC_WRITE) == null) {
            throw new IllegalStateException("Product management lock is missing");
        }
    }

    @Override
    public List<Product> findAll() {
        return entityManager.createQuery("select p from ProductRecord p order by p.name, p.id", ProductRecord.class)
                .getResultList().stream().map(ProductRecord::toDomain).toList();
    }

    @Override
    public Optional<Product> findById(ProductId id) {
        return Optional.ofNullable(entityManager.find(ProductRecord.class, id.value())).map(ProductRecord::toDomain);
    }

    @Override
    public void save(Product product) {
        ProductRecord record = entityManager.find(ProductRecord.class, product.productId().value());
        if (record == null) {
            entityManager.persist(new ProductRecord(product));
        } else {
            record.update(product);
        }
    }

    @Override
    public void remove(ProductId id) {
        removeRecord(ProductRecord.class, id.value());
    }

    @Override
    public List<UnitOfMeasure> units() {
        List<UnitRecord> records = entityManager.createQuery("select u from UnitRecord u order by u.name, u.id",
                UnitRecord.class).getResultList();
        Map<java.util.UUID, UnitRecord> byId = records.stream()
                .collect(Collectors.toMap(row -> row.id, Function.identity()));
        return records.stream().map(row -> row.toDomain(id -> {
            UnitRecord target = byId.get(id);
            if (target == null) {
                throw new IllegalStateException("Unit conversion target not found");
            }
            return target;
        })).toList();
    }

    @Override
    public List<ProductCategory> categories() {
        return entityManager.createQuery("select c from CategoryRecord c order by c.name, c.id", CategoryRecord.class)
                .getResultList().stream().map(CategoryRecord::toDomain).toList();
    }

    @Override
    public List<ProductFeature> features() {
        return entityManager.createQuery("select f from FeatureRecord f order by f.value, f.id", FeatureRecord.class)
                .getResultList().stream().map(FeatureRecord::toDomain).toList();
    }

    @Override
    public void save(UnitOfMeasure unit) {
        UnitRecord row = entityManager.find(UnitRecord.class, unit.unitId().value());
        if (row == null) entityManager.persist(new UnitRecord(unit));
        else row.update(unit);
    }

    @Override
    public void save(ProductCategory category) {
        CategoryRecord row = entityManager.find(CategoryRecord.class, category.categoryId().value());
        if (row == null) entityManager.persist(new CategoryRecord(category));
        else row.update(category);
    }

    @Override
    public void save(ProductFeature feature) {
        FeatureRecord row = entityManager.find(FeatureRecord.class, feature.featureId().value());
        if (row == null) entityManager.persist(new FeatureRecord(feature));
        else row.update(feature);
    }

    @Override public void remove(UnitOfMeasureId id) { removeRecord(UnitRecord.class, id.value()); }
    @Override public void remove(ProductCategoryId id) { removeRecord(CategoryRecord.class, id.value()); }
    @Override public void remove(ProductFeatureId id) { removeRecord(FeatureRecord.class, id.value()); }

    private <T> void removeRecord(Class<T> type, Object id) {
        T row = entityManager.find(type, id);
        if (row == null) throw new IllegalArgumentException("Record not found");
        entityManager.remove(row);
    }
}
