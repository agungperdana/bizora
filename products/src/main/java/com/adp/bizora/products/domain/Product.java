package com.adp.bizora.products.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Owns product-specific relationships; catalogs and external parties are referenced by identity. */
public final class Product {
    private final ProductId productId;
    private ProductName name;
    private final ProductType type;
    private final UnitOfMeasureId unitOfMeasureId;
    private ProductLifecycle lifecycle;
    private String comment;
    private final Set<ProductIdentification> codes = new HashSet<>();
    private final Set<ProductCategoryClassification> classifications = new HashSet<>();
    private final Set<ProductComponent> components = new HashSet<>();
    private final Set<ProductFeatureApplicability> features = new HashSet<>();
    private final Set<PriceComponent> prices = new HashSet<>();
    private final Set<ProductCost> costs = new HashSet<>();
    private final Set<ProductSupplier> suppliers = new HashSet<>();

    private Product(ProductId productId, ProductName name, ProductType type, UnitOfMeasureId unitOfMeasureId,
                    ProductLifecycle lifecycle, String comment) {
        this.productId = Objects.requireNonNull(productId, "Product id is required");
        this.name = Objects.requireNonNull(name, "Product name is required");
        this.type = Objects.requireNonNull(type, "Product type is required");
        this.unitOfMeasureId = Objects.requireNonNull(unitOfMeasureId, "Unit of measure id is required");
        this.lifecycle = Objects.requireNonNull(lifecycle, "Product lifecycle is required");
        this.comment = DomainValues.optionalText(comment, "Product comment", 500);
    }

    public static Product create(ProductId productId, ProductName name, ProductType type,
                                 UnitOfMeasureId unitOfMeasureId) {
        return create(productId, name, type, unitOfMeasureId, ProductLifecycle.unspecified(), null);
    }

    public static Product create(ProductId productId, ProductName name, ProductType type,
                                 UnitOfMeasureId unitOfMeasureId, ProductLifecycle lifecycle, String comment) {
        return new Product(productId, name, type, unitOfMeasureId, lifecycle, comment);
    }

    public ProductId productId() {
        return productId;
    }

    public ProductName name() {
        return name;
    }

    public ProductType type() {
        return type;
    }

    public boolean isService() {
        return type == ProductType.SERVICE;
    }

    public UnitOfMeasureId unitOfMeasureId() {
        return unitOfMeasureId;
    }

    public ProductLifecycle lifecycle() {
        return lifecycle;
    }

    public String comment() {
        return comment;
    }

    public void reviseDetails(ProductName name, ProductLifecycle lifecycle, String comment) {
        Objects.requireNonNull(name, "Product name is required");
        Objects.requireNonNull(lifecycle, "Product lifecycle is required");
        String checkedComment = DomainValues.optionalText(comment, "Product comment", 500);
        this.name = name;
        this.lifecycle = lifecycle;
        this.comment = checkedComment;
    }

    public Set<ProductIdentification> codes() {
        return Set.copyOf(codes);
    }

    public Set<ProductCategoryClassification> classifications() {
        return Set.copyOf(classifications);
    }

    public Set<ProductComponent> components() {
        return Set.copyOf(components);
    }

    public Set<ProductFeatureApplicability> features() {
        return Set.copyOf(features);
    }

    public Set<PriceComponent> prices() {
        return Set.copyOf(prices);
    }

    public Set<ProductCost> costs() {
        return Set.copyOf(costs);
    }

    public Set<ProductSupplier> suppliers() {
        return Set.copyOf(suppliers);
    }

    public void addIdentification(ProductIdentification identification) {
        validateIdentification(identification);
        add(codes, identification, ProductIdentification::id, "Identification");
    }

    public void replaceIdentification(ProductIdentification identification) {
        validateIdentification(identification);
        replace(codes, identification, ProductIdentification::id, "Identification");
    }

    public void removeIdentification(UUID id) {
        codes.remove(require(codes, id, ProductIdentification::id, "Identification"));
    }

    public void addComponent(ProductComponent component) {
        validateComponent(component);
        add(components, component, ProductComponent::id, "Component");
    }

    public void replaceComponent(ProductComponent component) {
        validateComponent(component);
        replace(components, component, ProductComponent::id, "Component");
    }

    public void updateComponentQuantity(UUID id, BigDecimal quantity) {
        ProductComponent current = require(components, id, ProductComponent::id, "Component");
        replaceComponent(new ProductComponent(current.id(), current.productId(), quantity, current.type(),
                current.period(), current.note()));
    }

    public void removeComponent(UUID id) {
        components.remove(require(components, id, ProductComponent::id, "Component"));
    }

    public Set<ProductComponent> componentsOn(LocalDate date) {
        Objects.requireNonNull(date, "Component date is required");
        return components.stream().filter(component -> component.period().contains(date))
                .collect(Collectors.toUnmodifiableSet());
    }

    public void addClassification(ProductCategoryClassification classification) {
        validateClassification(classification);
        add(classifications, classification, ProductCategoryClassification::id, "Classification");
    }

    public void replaceClassification(ProductCategoryClassification classification) {
        validateClassification(classification);
        replace(classifications, classification, ProductCategoryClassification::id, "Classification");
    }

    public void removeClassification(UUID id) {
        classifications.remove(require(classifications, id, ProductCategoryClassification::id, "Classification"));
    }

    public void addFeature(ProductFeatureApplicability feature) {
        validateFeature(feature);
        add(features, feature, ProductFeatureApplicability::id, "Feature applicability");
    }

    public void replaceFeature(ProductFeatureApplicability feature) {
        validateFeature(feature);
        replace(features, feature, ProductFeatureApplicability::id, "Feature applicability");
    }

    public void removeFeature(UUID id) {
        features.remove(require(features, id, ProductFeatureApplicability::id, "Feature applicability"));
    }

    public void addPrice(PriceComponent price) {
        add(prices, price, PriceComponent::id, "Price");
    }

    public void replacePrice(PriceComponent price) {
        replace(prices, price, PriceComponent::id, "Price");
    }

    public void removePrice(UUID id) {
        prices.remove(require(prices, id, PriceComponent::id, "Price"));
    }

    /** Effective price entries, newest starting period first; no price-selection policy is implied. */
    public List<PriceComponent> pricesOn(LocalDate date) {
        Objects.requireNonNull(date, "Price date is required");
        return prices.stream().filter(price -> price.period().contains(date))
                .sorted(Comparator.comparing((PriceComponent price) -> price.period().start(),
                        Comparator.nullsLast(Comparator.reverseOrder())).thenComparing(PriceComponent::id)).toList();
    }

    public void addCost(ProductCost cost) {
        add(costs, cost, ProductCost::id, "Cost");
    }

    public void replaceCost(ProductCost cost) {
        replace(costs, cost, ProductCost::id, "Cost");
    }

    public void removeCost(UUID id) {
        costs.remove(require(costs, id, ProductCost::id, "Cost"));
    }

    public void addSupplier(ProductSupplier supplier) {
        validateSupplier(supplier);
        add(suppliers, supplier, ProductSupplier::id, "Supplier relationship");
    }

    public void replaceSupplier(ProductSupplier supplier) {
        validateSupplier(supplier);
        replace(suppliers, supplier, ProductSupplier::id, "Supplier relationship");
    }

    public void removeSupplier(UUID id) {
        suppliers.remove(require(suppliers, id, ProductSupplier::id, "Supplier relationship"));
    }

    private void validateIdentification(ProductIdentification candidate) {
        Objects.requireNonNull(candidate, "Identification is required");
        if (codes.stream().anyMatch(existing -> !existing.id().equals(candidate.id())
                && existing.type() == candidate.type() && existing.code().equals(candidate.code()))) {
            throw new IllegalStateException("This product code and identification type already exist");
        }
    }

    private void validateComponent(ProductComponent candidate) {
        Objects.requireNonNull(candidate, "Component is required");
        if (type != ProductType.FINISHED_GOODS && type != ProductType.SUBASSEMBLY) {
            throw new IllegalStateException("Only finished goods and subassemblies can have components");
        }
        if (productId.equals(candidate.productId())) {
            throw new IllegalArgumentException("A product cannot be its own component");
        }
        if (components.stream().anyMatch(existing -> !existing.id().equals(candidate.id())
                && existing.productId().equals(candidate.productId()) && existing.type() == candidate.type()
                && existing.period().overlaps(candidate.period()))) {
            throw new IllegalStateException("Component periods overlap for this product and relationship type");
        }
    }

    private void validateClassification(ProductCategoryClassification candidate) {
        Objects.requireNonNull(candidate, "Classification is required");
        for (ProductCategoryClassification existing : classifications) {
            if (existing.id().equals(candidate.id()) || !existing.period().overlaps(candidate.period())) {
                continue;
            }
            if (existing.categoryId().equals(candidate.categoryId())) {
                throw new IllegalStateException("Category classification periods overlap");
            }
            if (existing.primary() && candidate.primary()) {
                throw new IllegalStateException("A product can have only one primary category at a time");
            }
        }
    }

    private void validateFeature(ProductFeatureApplicability candidate) {
        Objects.requireNonNull(candidate, "Feature applicability is required");
        if (features.stream().anyMatch(existing -> !existing.id().equals(candidate.id())
                && existing.featureId().equals(candidate.featureId())
                && existing.period().overlaps(candidate.period()))) {
            throw new IllegalStateException("Feature applicability periods overlap");
        }
    }

    private void validateSupplier(ProductSupplier candidate) {
        Objects.requireNonNull(candidate, "Supplier relationship is required");
        if (suppliers.stream().anyMatch(existing -> !existing.id().equals(candidate.id())
                && existing.supplierId().equals(candidate.supplierId())
                && existing.period().overlaps(candidate.period()))) {
            throw new IllegalStateException("Supplier relationship periods overlap");
        }
    }

    private static <T> void add(Set<T> entries, T candidate, Function<T, UUID> identity, String label) {
        Objects.requireNonNull(candidate, label + " is required");
        if (entries.stream().anyMatch(existing -> identity.apply(existing).equals(identity.apply(candidate)))) {
            throw new IllegalStateException(label + " id already exists");
        }
        entries.add(candidate);
    }

    private static <T> void replace(Set<T> entries, T candidate, Function<T, UUID> identity, String label) {
        Objects.requireNonNull(candidate, label + " is required");
        T existing = require(entries, identity.apply(candidate), identity, label);
        entries.remove(existing);
        entries.add(candidate);
    }

    private static <T> T require(Set<T> entries, UUID id, Function<T, UUID> identity, String label) {
        Objects.requireNonNull(id, label + " id is required");
        return entries.stream().filter(existing -> identity.apply(existing).equals(id)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException(label + " not found"));
    }
}
