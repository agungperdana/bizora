package com.adp.bizora.products.application;

import com.adp.bizora.products.domain.*;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

@Service
@Transactional(readOnly = true)
public class ProductService {
    public enum EntryType { IDENTIFICATION, COMPONENT, CLASSIFICATION, FEATURE, PRICE, COST, SUPPLIER }

    private final ProductRepository products;
    private final ProductCatalogRepository catalogs;

    public ProductService(ProductRepository products, ProductCatalogRepository catalogs) {
        this.products = products;
        this.catalogs = catalogs;
    }

    @RolesAllowed("PRODUCT_VIEW")
    public List<Product> products() { return products.findAll(); }
    @RolesAllowed("PRODUCT_VIEW")
    public Optional<Product> product(UUID id) { return products.findById(new ProductId(id)); }
    @RolesAllowed("PRODUCT_VIEW")
    public List<UnitOfMeasure> units() { return catalogs.units(); }
    @RolesAllowed("PRODUCT_VIEW")
    public List<ProductCategory> categories() { return catalogs.categories(); }
    @RolesAllowed("PRODUCT_VIEW")
    public List<ProductFeature> features() { return catalogs.features(); }

    @Transactional
    @RolesAllowed("PRODUCT_CREATE")
    public Product create(String name, ProductType type, UnitOfMeasureId unitId,
                          ProductLifecycle lifecycle, String comment) {
        catalogs.lock();
        requireUnit(unitId, catalogs.units());
        Product product = Product.create(new ProductId(UUID.randomUUID()), new ProductName(name),
                type, unitId, lifecycle, comment);
        products.save(product);
        return product;
    }

    @Transactional
    @RolesAllowed("PRODUCT_UPDATE")
    public void revise(UUID id, String name, ProductLifecycle lifecycle, String comment) {
        change(id, product -> product.reviseDetails(new ProductName(name), lifecycle, comment));
    }

    @Transactional
    @RolesAllowed("PRODUCT_UPDATE")
    public void put(UUID id, ProductIdentification value) {
        change(id, product -> {
            if (product.codes().stream().anyMatch(entry -> entry.id().equals(value.id()))) {
                product.replaceIdentification(value);
            } else product.addIdentification(value);
        });
    }

    @Transactional
    @RolesAllowed("PRODUCT_UPDATE")
    public void put(UUID id, ProductComponent value) {
        change(id, product -> {
            if (product.components().stream().anyMatch(entry -> entry.id().equals(value.id()))) {
                product.replaceComponent(value);
            } else product.addComponent(value);
        });
    }

    @Transactional
    @RolesAllowed("PRODUCT_UPDATE")
    public void put(UUID id, ProductCategoryClassification value) {
        change(id, product -> {
            if (product.classifications().stream().anyMatch(entry -> entry.id().equals(value.id()))) {
                product.replaceClassification(value);
            } else product.addClassification(value);
        });
    }

    @Transactional
    @RolesAllowed("PRODUCT_UPDATE")
    public void put(UUID id, ProductFeatureApplicability value) {
        change(id, product -> {
            if (product.features().stream().anyMatch(entry -> entry.id().equals(value.id()))) {
                product.replaceFeature(value);
            } else product.addFeature(value);
        });
    }

    @Transactional
    @RolesAllowed("PRODUCT_UPDATE")
    public void put(UUID id, PriceComponent value) {
        change(id, product -> {
            if (product.prices().stream().anyMatch(entry -> entry.id().equals(value.id()))) {
                product.replacePrice(value);
            } else product.addPrice(value);
        });
    }

    @Transactional
    @RolesAllowed("PRODUCT_UPDATE")
    public void put(UUID id, ProductCost value) {
        change(id, product -> {
            if (product.costs().stream().anyMatch(entry -> entry.id().equals(value.id()))) {
                product.replaceCost(value);
            } else product.addCost(value);
        });
    }

    @Transactional
    @RolesAllowed("PRODUCT_UPDATE")
    public void put(UUID id, ProductSupplier value) {
        change(id, product -> {
            if (product.suppliers().stream().anyMatch(entry -> entry.id().equals(value.id()))) {
                product.replaceSupplier(value);
            } else product.addSupplier(value);
        });
    }

    @Transactional
    @RolesAllowed("PRODUCT_UPDATE")
    public void removeEntry(UUID id, EntryType type, UUID entryId) {
        change(id, product -> {
            switch (type) {
                case IDENTIFICATION -> product.removeIdentification(entryId);
                case COMPONENT -> product.removeComponent(entryId);
                case CLASSIFICATION -> product.removeClassification(entryId);
                case FEATURE -> product.removeFeature(entryId);
                case PRICE -> product.removePrice(entryId);
                case COST -> product.removeCost(entryId);
                case SUPPLIER -> product.removeSupplier(entryId);
            }
        });
    }

    @Transactional
    @RolesAllowed("PRODUCT_REMOVE")
    public void remove(UUID id) {
        catalogs.lock();
        ProductId productId = requireProduct(id).productId();
        if (products.findAll().stream().anyMatch(product -> product.components().stream()
                .anyMatch(component -> component.productId().equals(productId)))) {
            throw new IllegalStateException("This product is referenced by a component or substitute.");
        }
        products.remove(productId);
    }

    @Transactional
    @RolesAllowed("PRODUCT_MANAGE_CATALOGS")
    public UnitOfMeasure createUnit(String name, String note, UOMType type) {
        catalogs.lock();
        UnitOfMeasure unit = UnitOfMeasure.create(new UnitOfMeasureId(UUID.randomUUID()), name, note, type);
        catalogs.save(unit);
        return unit;
    }

    @Transactional
    @RolesAllowed("PRODUCT_MANAGE_CATALOGS")
    public void reviseUnit(UnitOfMeasureId id, String name, String note, UOMType type) {
        catalogs.lock();
        List<UnitOfMeasure> units = catalogs.units();
        UnitOfMeasure current = requireUnit(id, units);
        UnitOfMeasure replacement = UnitOfMeasure.create(id, name, note, type);
        current.factors().forEach(factor -> replacement.addFactor(requireUnit(factor.targetId(), units), factor.factor()));
        if (units.stream().anyMatch(unit -> unit.type() != type && unit.factors().stream()
                .anyMatch(factor -> factor.targetId().equals(id)))) {
            throw new IllegalStateException("Conversion units must have the same dimension");
        }
        if (current.type() != type && products.findAll().stream()
                .anyMatch(product -> product.unitOfMeasureId().equals(id))) {
            throw new IllegalStateException("The dimension of a unit used by a product cannot be changed.");
        }
        catalogs.save(replacement);
    }

    @Transactional
    @RolesAllowed("PRODUCT_MANAGE_CATALOGS")
    public void addFactor(UnitOfMeasureId id, UnitOfMeasureId targetId, BigDecimal factor) {
        catalogs.lock();
        requireStorable(factor);
        List<UnitOfMeasure> units = catalogs.units();
        UnitOfMeasure unit = requireUnit(id, units);
        unit.addFactor(requireUnit(targetId, units), factor);
        catalogs.save(unit);
    }

    @Transactional
    @RolesAllowed("PRODUCT_MANAGE_CATALOGS")
    public void putFactor(UnitOfMeasureId id, UnitOfMeasureId targetId, BigDecimal factor) {
        catalogs.lock();
        requireStorable(factor);
        List<UnitOfMeasure> units = catalogs.units();
        UnitOfMeasure unit = requireUnit(id, units);
        UnitOfMeasure target = requireUnit(targetId, units);
        if (unit.factors().stream().anyMatch(existing -> existing.targetId().equals(targetId))) {
            unit.updateFactor(target, factor);
        } else unit.addFactor(target, factor);
        catalogs.save(unit);
    }

    @Transactional
    @RolesAllowed("PRODUCT_MANAGE_CATALOGS")
    public void removeFactor(UnitOfMeasureId id, UnitOfMeasureId targetId) {
        catalogs.lock();
        UnitOfMeasure unit = requireUnit(id, catalogs.units());
        unit.removeFactor(targetId);
        catalogs.save(unit);
    }

    @Transactional
    @RolesAllowed("PRODUCT_MANAGE_CATALOGS")
    public void saveCategory(ProductCategory category) {
        catalogs.lock();
        Map<ProductCategoryId, ProductCategory> categories = new HashMap<>();
        catalogs.categories().forEach(value -> categories.put(value.categoryId(), value));
        categories.put(category.categoryId(), category);
        Set<ProductCategoryId> visited = new HashSet<>();
        ProductCategory cursor = category;
        while (cursor != null) {
            if (!visited.add(cursor.categoryId())) throw new IllegalStateException("Category hierarchy contains a cycle.");
            if (cursor.parentId() == null) break;
            cursor = categories.get(cursor.parentId());
            if (cursor == null) throw new IllegalArgumentException("Parent category not found.");
        }
        catalogs.save(category);
    }

    @Transactional
    @RolesAllowed("PRODUCT_MANAGE_CATALOGS")
    public void saveFeature(ProductFeature feature) {
        catalogs.lock();
        catalogs.save(feature);
    }

    @Transactional
    @RolesAllowed("PRODUCT_MANAGE_CATALOGS")
    public void removeUnit(UnitOfMeasureId id) {
        catalogs.lock();
        List<UnitOfMeasure> units = catalogs.units();
        requireUnit(id, units);
        if (products.findAll().stream().anyMatch(product -> product.unitOfMeasureId().equals(id))
                || units.stream().anyMatch(unit -> unit.factors().stream().anyMatch(factor -> factor.targetId().equals(id)))) {
            throw new IllegalStateException("This unit is referenced by a product or conversion.");
        }
        catalogs.remove(id);
    }

    @Transactional
    @RolesAllowed("PRODUCT_MANAGE_CATALOGS")
    public void removeCategory(ProductCategoryId id) {
        catalogs.lock();
        if (catalogs.categories().stream().anyMatch(category -> id.equals(category.parentId()))
                || products.findAll().stream().anyMatch(product ->
                product.classifications().stream().anyMatch(entry -> entry.categoryId().equals(id))
                || product.prices().stream().anyMatch(entry -> id.equals(entry.scope().categoryId())))) {
            throw new IllegalStateException("This category is referenced by a child category, classification, or price.");
        }
        catalogs.remove(id);
    }

    @Transactional
    @RolesAllowed("PRODUCT_MANAGE_CATALOGS")
    public void removeFeature(ProductFeatureId id) {
        catalogs.lock();
        if (products.findAll().stream().anyMatch(product ->
                product.features().stream().anyMatch(entry -> entry.featureId().equals(id))
                || product.prices().stream().anyMatch(entry -> id.equals(entry.scope().featureId()))
                || product.costs().stream().anyMatch(entry -> id.equals(entry.scope().featureId())))) {
            throw new IllegalStateException("This feature is referenced by an applicability, price, or cost.");
        }
        catalogs.remove(id);
    }

    private void change(UUID id, Consumer<Product> operation) {
        catalogs.lock();
        Product product = requireProduct(id);
        operation.accept(product);
        validate(product);
        products.save(product);
    }

    private Product requireProduct(UUID id) {
        return products.findById(new ProductId(id)).orElseThrow(() -> new IllegalArgumentException("Product not found."));
    }

    private static UnitOfMeasure requireUnit(UnitOfMeasureId id, List<UnitOfMeasure> units) {
        return units.stream().filter(unit -> unit.unitId().equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unit of measure not found."));
    }

    private void validate(Product product) {
        Set<ProductCategoryId> categories = new HashSet<>();
        catalogs.categories().forEach(value -> categories.add(value.categoryId()));
        Set<ProductFeatureId> features = new HashSet<>();
        catalogs.features().forEach(value -> features.add(value.featureId()));
        product.classifications().forEach(value -> requireReference(categories, value.categoryId(), "Category not found."));
        product.features().forEach(value -> requireReference(features, value.featureId(), "Feature not found."));
        product.components().forEach(value -> requireStorable(value.quantity()));
        product.prices().forEach(value -> {
            requireReference(categories, value.scope().categoryId(), "Category not found.");
            requireReference(features, value.scope().featureId(), "Feature not found.");
            requireStorable(value.price().amount());
            if (value.quantityBreak() != null) {
                requireStorable(value.quantityBreak().min()); requireStorable(value.quantityBreak().max());
            }
            if (value.orderValue() != null) {
                requireStorable(value.orderValue().min()); requireStorable(value.orderValue().max());
            }
        });
        product.costs().forEach(value -> {
            requireReference(features, value.scope().featureId(), "Feature not found.");
            requireStorable(value.estimated().amount());
        });
        Map<ProductId, Product> graph = new HashMap<>();
        products.findAll().forEach(value -> graph.put(value.productId(), value));
        graph.put(product.productId(), product);
        visit(product.productId(), EffectivePeriod.unbounded(), graph, new HashSet<>());
    }

    private static <T> void requireReference(Set<T> references, T id, String error) {
        if (id != null && !references.contains(id)) throw new IllegalArgumentException(error);
    }

    private static void visit(ProductId id, EffectivePeriod period, Map<ProductId, Product> graph, Set<ProductId> path) {
        Product product = graph.get(id);
        if (product == null) throw new IllegalArgumentException("Component product not found.");
        if (!path.add(id)) throw new IllegalStateException("Component relationships contain an effective cycle.");
        for (ProductComponent component : product.components()) {
            if (period.overlaps(component.period())) {
                LocalDate start = later(period.start(), component.period().start());
                LocalDate end = earlier(period.end(), component.period().end());
                visit(component.productId(), new EffectivePeriod(start, end), graph, path);
            }
        }
        path.remove(id);
    }

    private static LocalDate later(LocalDate first, LocalDate second) {
        return first == null ? second : second == null || first.isAfter(second) ? first : second;
    }

    private static LocalDate earlier(LocalDate first, LocalDate second) {
        return first == null ? second : second == null || first.isBefore(second) ? first : second;
    }

    private static void requireStorable(BigDecimal value) {
        if (value == null) throw new IllegalArgumentException("A numeric value is required.");
        try {
            if (value.setScale(12, RoundingMode.UNNECESSARY).precision() > 38) {
                throw new IllegalArgumentException("Value is too large");
            }
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Use at most 12 decimal places", e);
        }
    }
}
