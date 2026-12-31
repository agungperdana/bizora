package com.adp.bizora.products.infrastructure.persistence;

import com.adp.bizora.products.domain.*;
import com.adp.bizora.shared.money.Money;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

@Entity
@Table(name = "bizora_product")
class ProductRecord {
    @Id UUID id;
    @Column(nullable = false, length = 120) String name;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50) ProductType type;
    @Column(name = "unit_id", nullable = false) UUID unitId;
    @Column(name = "introduction_date") LocalDate introduction;
    @Column(name = "discontinuation_date") LocalDate discontinuation;
    @Column(name = "support_discontinuation_date") LocalDate supportDiscontinuation;
    @Column(length = 500) String comment;
    @Version long version;

    @ElementCollection
    @CollectionTable(name = "bizora_product_identification", joinColumns = @JoinColumn(name = "product_id"))
    Set<IdentificationRow> codes = new HashSet<>();
    @ElementCollection
    @CollectionTable(name = "bizora_product_component", joinColumns = @JoinColumn(name = "product_id"))
    Set<ComponentRow> components = new HashSet<>();
    @ElementCollection
    @CollectionTable(name = "bizora_product_classification", joinColumns = @JoinColumn(name = "product_id"))
    Set<ClassificationRow> classifications = new HashSet<>();
    @ElementCollection
    @CollectionTable(name = "bizora_product_feature_applicability", joinColumns = @JoinColumn(name = "product_id"))
    Set<FeatureRow> features = new HashSet<>();
    @ElementCollection
    @CollectionTable(name = "bizora_product_price", joinColumns = @JoinColumn(name = "product_id"))
    Set<PriceRow> prices = new HashSet<>();
    @ElementCollection
    @CollectionTable(name = "bizora_product_cost", joinColumns = @JoinColumn(name = "product_id"))
    Set<CostRow> costs = new HashSet<>();
    @ElementCollection
    @CollectionTable(name = "bizora_product_supplier", joinColumns = @JoinColumn(name = "product_id"))
    Set<SupplierRow> suppliers = new HashSet<>();

    protected ProductRecord() {}

    ProductRecord(Product product) {
        id = product.productId().value();
        type = product.type();
        unitId = product.unitOfMeasureId().value();
        update(product);
    }

    void update(Product product) {
        name = product.name().value();
        introduction = product.lifecycle().introductionDate();
        discontinuation = product.lifecycle().discontinuationDate();
        supportDiscontinuation = product.lifecycle().supportDiscontinuationDate();
        comment = product.comment();
        replace(codes, product.codes(), IdentificationRow::new);
        replace(components, product.components(), ComponentRow::new);
        replace(classifications, product.classifications(), ClassificationRow::new);
        replace(features, product.features(), FeatureRow::new);
        replace(prices, product.prices(), PriceRow::new);
        replace(costs, product.costs(), CostRow::new);
        replace(suppliers, product.suppliers(), SupplierRow::new);
    }

    Product toDomain() {
        Product product = Product.create(new ProductId(id), new ProductName(name), type,
                new UnitOfMeasureId(unitId), new ProductLifecycle(introduction, discontinuation, supportDiscontinuation),
                comment);
        codes.forEach(row -> product.addIdentification(row.toDomain()));
        components.forEach(row -> product.addComponent(row.toDomain()));
        classifications.forEach(row -> product.addClassification(row.toDomain()));
        features.forEach(row -> product.addFeature(row.toDomain()));
        prices.forEach(row -> product.addPrice(row.toDomain()));
        costs.forEach(row -> product.addCost(row.toDomain()));
        suppliers.forEach(row -> product.addSupplier(row.toDomain()));
        return product;
    }

    private static <T, D> void replace(Set<T> rows, Set<D> values, Function<D, T> factory) {
        rows.clear();
        values.stream().map(factory).forEach(rows::add);
    }

    private static <T> T optional(UUID id, Function<UUID, T> factory) {
        return id == null ? null : factory.apply(id);
    }

    private static PartyId party(String id) {
        return id == null ? null : new PartyId(id);
    }

    private static GeographicAreaId area(String id) {
        return id == null ? null : new GeographicAreaId(id);
    }

    @Embeddable
    public static class IdentificationRow {
        @Column(nullable = false) UUID id;
        @Column(nullable = false, length = 50) String code;
        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 50) ProductIdentificationType type;
        @Column(length = 500) String note;
        protected IdentificationRow() {}
        IdentificationRow(ProductIdentification value) {
            id = value.id(); code = value.code().value(); type = value.type(); note = value.note();
        }
        ProductIdentification toDomain() {
            return new ProductIdentification(id, new ProductCode(code), type, note);
        }
    }

    @Embeddable
    public static class ComponentRow {
        @Column(nullable = false) UUID id;
        @Column(name = "component_id", nullable = false) UUID componentId;
        @Column(nullable = false, precision = 38, scale = 12) BigDecimal quantity;
        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 50) ProductComponentType type;
        @Column(name = "starts_on") LocalDate start;
        @Column(name = "ends_on") LocalDate end;
        @Column(length = 500) String note;
        protected ComponentRow() {}
        ComponentRow(ProductComponent value) {
            id = value.id(); componentId = value.productId().value(); quantity = value.quantity();
            type = value.type(); start = value.period().start(); end = value.period().end(); note = value.note();
        }
        ProductComponent toDomain() {
            return new ProductComponent(id, new ProductId(componentId), quantity, type,
                    new EffectivePeriod(start, end), note);
        }
    }

    @Embeddable
    public static class ClassificationRow {
        @Column(nullable = false) UUID id;
        @Column(name = "category_id", nullable = false) UUID categoryId;
        @Column(name = "starts_on") LocalDate start;
        @Column(name = "ends_on") LocalDate end;
        @Column(name = "is_primary", nullable = false) boolean primary;
        @Column(length = 500) String comment;
        protected ClassificationRow() {}
        ClassificationRow(ProductCategoryClassification value) {
            id = value.id(); categoryId = value.categoryId().value(); start = value.period().start();
            end = value.period().end(); primary = value.primary(); comment = value.comment();
        }
        ProductCategoryClassification toDomain() {
            return new ProductCategoryClassification(id, new ProductCategoryId(categoryId),
                    new EffectivePeriod(start, end), primary, comment);
        }
    }

    @Embeddable
    public static class FeatureRow {
        @Column(nullable = false) UUID id;
        @Column(name = "feature_id", nullable = false) UUID featureId;
        @Column(name = "starts_on") LocalDate start;
        @Column(name = "ends_on") LocalDate end;
        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 50) ProductFeatureCategory category;
        protected FeatureRow() {}
        FeatureRow(ProductFeatureApplicability value) {
            id = value.id(); featureId = value.featureId().value(); start = value.period().start();
            end = value.period().end(); category = value.category();
        }
        ProductFeatureApplicability toDomain() {
            return new ProductFeatureApplicability(id, new ProductFeatureId(featureId),
                    new EffectivePeriod(start, end), category);
        }
    }

    @Embeddable
    public static class PriceRow {
        @Column(nullable = false) UUID id;
        @Column(nullable = false, precision = 38, scale = 12) BigDecimal amount;
        @Column(nullable = false, length = 3) String currency;
        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 50) PriceComponentType type;
        @Column(name = "starts_on") LocalDate start;
        @Column(name = "ends_on") LocalDate end;
        @Column(name = "area_id", length = 120) String areaId;
        @Column(name = "category_id") UUID categoryId;
        @Column(name = "organization_id", length = 120) String organizationId;
        @Column(name = "customer_id", length = 120) String customerId;
        @Column(name = "feature_id") UUID featureId;
        @Column(name = "quantity_min", precision = 38, scale = 12) BigDecimal quantityMin;
        @Column(name = "quantity_max", precision = 38, scale = 12) BigDecimal quantityMax;
        @Column(name = "order_min", precision = 38, scale = 12) BigDecimal orderMin;
        @Column(name = "order_max", precision = 38, scale = 12) BigDecimal orderMax;
        @Enumerated(EnumType.STRING)
        @Column(name = "sale_type", nullable = false, length = 50) SaleType saleType;
        protected PriceRow() {}
        PriceRow(PriceComponent value) {
            id = value.id(); amount = value.price().amount(); currency = value.price().currency().getCurrencyCode();
            type = value.type(); start = value.period().start(); end = value.period().end();
            PriceScope scope = value.scope();
            areaId = scope.areaId() == null ? null : scope.areaId().value();
            categoryId = scope.categoryId() == null ? null : scope.categoryId().value();
            organizationId = scope.organizationId() == null ? null : scope.organizationId().value();
            customerId = scope.customerId() == null ? null : scope.customerId().value();
            featureId = scope.featureId() == null ? null : scope.featureId().value();
            quantityMin = value.quantityBreak() == null ? null : value.quantityBreak().min();
            quantityMax = value.quantityBreak() == null ? null : value.quantityBreak().max();
            orderMin = value.orderValue() == null ? null : value.orderValue().min();
            orderMax = value.orderValue() == null ? null : value.orderValue().max();
            saleType = value.saleType();
        }
        PriceComponent toDomain() {
            return new PriceComponent(id, new Money(amount, Currency.getInstance(currency)), type,
                    new EffectivePeriod(start, end), new PriceScope(area(areaId),
                    optional(categoryId, ProductCategoryId::new), party(organizationId), party(customerId),
                    optional(featureId, ProductFeatureId::new)),
                    quantityMin == null ? null : new QuantityBreak(quantityMin, quantityMax),
                    orderMin == null ? null : new OrderValue(orderMin, orderMax), saleType);
        }
    }

    @Embeddable
    public static class CostRow {
        @Column(nullable = false) UUID id;
        @Column(nullable = false, precision = 38, scale = 12) BigDecimal amount;
        @Column(nullable = false, length = 3) String currency;
        @Enumerated(EnumType.STRING)
        @Column(nullable = false, length = 50) ProductCostType type;
        @Column(name = "starts_on") LocalDate start;
        @Column(name = "ends_on") LocalDate end;
        @Column(name = "area_id", length = 120) String areaId;
        @Column(name = "feature_id") UUID featureId;
        @Column(name = "party_id", length = 120) String partyId;
        protected CostRow() {}
        CostRow(ProductCost value) {
            id = value.id(); amount = value.estimated().amount();
            currency = value.estimated().currency().getCurrencyCode(); type = value.type();
            start = value.period().start(); end = value.period().end();
            areaId = value.scope().areaId() == null ? null : value.scope().areaId().value();
            featureId = value.scope().featureId() == null ? null : value.scope().featureId().value();
            partyId = value.scope().partyId() == null ? null : value.scope().partyId().value();
        }
        ProductCost toDomain() {
            return new ProductCost(id, new Money(amount, Currency.getInstance(currency)), type,
                    new EffectivePeriod(start, end), new CostScope(area(areaId),
                    optional(featureId, ProductFeatureId::new), party(partyId)));
        }
    }

    @Embeddable
    public static class SupplierRow {
        @Column(nullable = false) UUID id;
        @Column(name = "supplier_id", nullable = false, length = 120) String supplierId;
        @Column(name = "starts_on") LocalDate start;
        @Column(name = "ends_on") LocalDate end;
        @Column(length = 500) String note;
        protected SupplierRow() {}
        SupplierRow(ProductSupplier value) {
            id = value.id(); supplierId = value.supplierId().value(); start = value.period().start();
            end = value.period().end(); note = value.note();
        }
        ProductSupplier toDomain() {
            return new ProductSupplier(id, new PartyId(supplierId), new EffectivePeriod(start, end), note);
        }
    }
}
