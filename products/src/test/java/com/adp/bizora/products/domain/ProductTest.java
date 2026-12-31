package com.adp.bizora.products.domain;

import com.adp.bizora.shared.money.Money;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductTest {
    private static final LocalDate JANUARY = LocalDate.of(2026, 1, 1);
    private static final LocalDate FEBRUARY = JANUARY.plusMonths(1);

    @ParameterizedTest
    @EnumSource(value = ProductType.class, names = {"FINISHED_GOODS", "SUBASSEMBLY"})
    void goodsOwnDatedComponentsAndAllowQuantityChanges(ProductType type) {
        Product product = product(type);
        ProductId componentId = id();
        ProductComponent january = component(componentId, ProductComponentType.COMPONENT, JANUARY,
                FEBRUARY.minusDays(1));
        ProductComponent february = component(componentId, ProductComponentType.COMPONENT, FEBRUARY, null);
        ProductComponent substitute = component(componentId, ProductComponentType.SUBSTITUTE, JANUARY, null);
        product.addComponent(january);
        product.addComponent(february);
        product.addComponent(substitute);
        Set<ProductComponent> original = product.components();
        assertEquals(Set.of(january, substitute), product.componentsOn(JANUARY));
        assertEquals(Set.of(february, substitute), product.componentsOn(FEBRUARY));

        product.updateComponentQuantity(january.id(), new BigDecimal("0.250"));
        ProductComponent updated = new ProductComponent(january.id(), componentId, new BigDecimal("0.25"),
                january.type(), january.period(), january.note());
        assertEquals(Set.of(updated, february, substitute), product.components());
        assertEquals(Set.of(january, february, substitute), original);
        assertThrows(UnsupportedOperationException.class, original::clear);
        product.removeComponent(february.id());
        assertEquals(Set.of(updated, substitute), product.components());
    }

    @ParameterizedTest
    @EnumSource(value = ProductType.class, names = {"RAW_MATERIAL", "SERVICE"})
    void rawMaterialsAndServicesDoNotOwnComponents(ProductType type) {
        Product product = product(type);
        assertThrows(IllegalStateException.class, () -> product.addComponent(
                component(id(), ProductComponentType.COMPONENT, null, null)));
        assertTrue(product.components().isEmpty());
    }

    @Test
    void overlappingAndInvalidComponentChangesLeaveTheSetUnchanged() {
        Product product = product(ProductType.FINISHED_GOODS);
        ProductId componentId = id();
        ProductComponent first = component(componentId, ProductComponentType.COMPONENT, JANUARY, FEBRUARY);
        ProductComponent next = component(componentId, ProductComponentType.COMPONENT, FEBRUARY.plusDays(1), null);
        product.addComponent(first);
        product.addComponent(next);
        Set<ProductComponent> original = product.components();

        assertThrows(IllegalStateException.class, () -> product.addComponent(
                component(componentId, ProductComponentType.COMPONENT, FEBRUARY, FEBRUARY)));
        assertThrows(IllegalStateException.class, () -> product.addComponent(new ProductComponent(first.id(),
                id(), BigDecimal.ONE, first.type(), first.period(), null)));
        assertThrows(IllegalArgumentException.class, () -> product.addComponent(
                component(product.productId(), ProductComponentType.COMPONENT, null, null)));
        assertThrows(IllegalStateException.class, () -> product.replaceComponent(new ProductComponent(next.id(),
                componentId, BigDecimal.ONE, next.type(), new EffectivePeriod(FEBRUARY, null), null)));
        assertThrows(IllegalArgumentException.class, () -> product.updateComponentQuantity(first.id(), BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () -> product.removeComponent(UUID.randomUUID()));
        assertEquals(original, product.components());
    }

    @Test
    void multipleTypedIdentifiersReplaceTheFormerSingleCode() {
        Product product = product(ProductType.FINISHED_GOODS);
        ProductIdentification sku = identification("PRD-001", ProductIdentificationType.SKU);
        ProductIdentification barcode = identification("123456789", ProductIdentificationType.BARCODE);
        product.addIdentification(sku);
        product.addIdentification(barcode);
        Set<ProductIdentification> original = product.codes();
        assertThrows(IllegalStateException.class, () -> product.addIdentification(
                identification("PRD-001", ProductIdentificationType.SKU)));
        assertThrows(IllegalStateException.class, () -> product.replaceIdentification(
                new ProductIdentification(barcode.id(), sku.code(), sku.type(), null)));
        assertEquals(original, product.codes());

        ProductIdentification renamed = new ProductIdentification(sku.id(), new ProductCode("PRD-002"),
                sku.type(), "Revised code");
        product.replaceIdentification(renamed);
        product.removeIdentification(barcode.id());
        assertEquals(Set.of(renamed), product.codes());
        assertEquals(Set.of(sku, barcode), original);
    }

    @Test
    void classificationsProtectPrimaryAndCategoryPeriods() {
        Product product = product(ProductType.FINISHED_GOODS);
        ProductCategoryId firstCategory = new ProductCategoryId(UUID.randomUUID());
        ProductCategoryId secondCategory = new ProductCategoryId(UUID.randomUUID());
        ProductCategoryClassification first = new ProductCategoryClassification(UUID.randomUUID(), firstCategory,
                new EffectivePeriod(JANUARY, FEBRUARY.minusDays(1)), true, null);
        ProductCategoryClassification next = new ProductCategoryClassification(UUID.randomUUID(), secondCategory,
                new EffectivePeriod(FEBRUARY, null), true, null);
        product.addClassification(first);
        product.addClassification(next);
        assertThrows(IllegalStateException.class, () -> product.addClassification(
                new ProductCategoryClassification(UUID.randomUUID(), secondCategory,
                        new EffectivePeriod(JANUARY, FEBRUARY), true, null)));
        assertThrows(IllegalStateException.class, () -> product.addClassification(
                new ProductCategoryClassification(UUID.randomUUID(), firstCategory, first.period(), false, null)));
        assertThrows(IllegalStateException.class, () -> product.replaceClassification(
                new ProductCategoryClassification(next.id(), secondCategory, EffectivePeriod.unbounded(), true, null)));
        assertEquals(Set.of(first, next), product.classifications());
        product.removeClassification(first.id());
        assertEquals(Set.of(next), product.classifications());
    }

    @Test
    void featuresAndSuppliersOwnDatedReferencesWithoutNestingCatalogsOrParties() {
        Product product = product(ProductType.SERVICE);
        ProductFeatureId featureId = new ProductFeatureId(UUID.randomUUID());
        ProductFeatureApplicability feature = new ProductFeatureApplicability(UUID.randomUUID(), featureId,
                EffectivePeriod.unbounded(), ProductFeatureCategory.REQUIRED_FEATURE);
        ProductSupplier supplier = new ProductSupplier(UUID.randomUUID(), new PartyId("SUP-001"),
                EffectivePeriod.unbounded(), "Main supplier");
        product.addFeature(feature);
        product.addSupplier(supplier);
        assertThrows(IllegalStateException.class, () -> product.addFeature(new ProductFeatureApplicability(
                UUID.randomUUID(), featureId, new EffectivePeriod(JANUARY, FEBRUARY),
                ProductFeatureCategory.OPTIONAL_FEATURE)));
        assertThrows(IllegalStateException.class, () -> product.addSupplier(new ProductSupplier(UUID.randomUUID(),
                supplier.supplierId(), new EffectivePeriod(JANUARY, FEBRUARY), null)));
        ProductFeatureApplicability optional = new ProductFeatureApplicability(feature.id(), featureId,
                feature.period(), ProductFeatureCategory.OPTIONAL_FEATURE);
        product.replaceFeature(optional);
        ProductSupplier changed = new ProductSupplier(supplier.id(), supplier.supplierId(), supplier.period(), "Updated");
        product.replaceSupplier(changed);
        assertEquals(Set.of(optional), product.features());
        assertEquals(Set.of(changed), product.suppliers());
        product.removeFeature(optional.id());
        product.removeSupplier(changed.id());
        assertTrue(product.features().isEmpty());
        assertTrue(product.suppliers().isEmpty());
    }

    @Test
    void priceAndCostEntriesHaveStableIdsAndEffectivePriceOrdering() {
        Product product = product(ProductType.FINISHED_GOODS);
        PriceComponent old = price(new EffectivePeriod(JANUARY, null), "10");
        PriceComponent recent = price(new EffectivePeriod(FEBRUARY, null), "20");
        PriceComponent timeless = price(EffectivePeriod.unbounded(), "5");
        product.addPrice(old);
        product.addPrice(recent);
        product.addPrice(timeless);
        assertEquals(List.of(recent, old, timeless), product.pricesOn(FEBRUARY));
        assertEquals(List.of(old, timeless), product.pricesOn(JANUARY));
        assertThrows(IllegalStateException.class, () -> product.addPrice(new PriceComponent(old.id(), money("15"),
                old.type(), old.period(), old.scope(), null, null, old.saleType())));
        PriceComponent updated = new PriceComponent(old.id(), money("15"), old.type(), old.period(),
                old.scope(), null, null, old.saleType());
        product.replacePrice(updated);
        product.removePrice(timeless.id());
        assertEquals(Set.of(recent, updated), product.prices());

        ProductCost cost = new ProductCost(UUID.randomUUID(), money("2"), ProductCostType.ESTIMATED_LABOR_COST,
                EffectivePeriod.unbounded(), CostScope.unrestricted());
        product.addCost(cost);
        assertThrows(IllegalStateException.class, () -> product.addCost(cost));
        ProductCost revised = new ProductCost(cost.id(), money("3"), cost.type(), cost.period(), cost.scope());
        product.replaceCost(revised);
        assertEquals(Set.of(revised), product.costs());
        product.removeCost(cost.id());
        assertTrue(product.costs().isEmpty());
    }

    @Test
    void revisingDetailsValidatesBeforeMutating() {
        Product product = product(ProductType.SERVICE);
        assertTrue(product.isService());
        ProductLifecycle lifecycle = new ProductLifecycle(JANUARY, FEBRUARY, FEBRUARY.plusMonths(1));
        assertThrows(IllegalArgumentException.class, () -> product.reviseDetails(new ProductName("Updated"),
                lifecycle, "X".repeat(501)));
        assertEquals(new ProductName("Example product"), product.name());
        product.reviseDetails(new ProductName("Updated"), lifecycle, " Revised ");
        assertEquals(lifecycle, product.lifecycle());
        assertEquals("Revised", product.comment());
    }

    private static Product product(ProductType type) {
        return Product.create(id(), new ProductName("Example product"), type,
                new UnitOfMeasureId(UUID.randomUUID()));
    }

    private static ProductId id() {
        return new ProductId(UUID.randomUUID());
    }

    private static ProductComponent component(ProductId productId, ProductComponentType type,
                                               LocalDate start, LocalDate end) {
        return new ProductComponent(UUID.randomUUID(), productId, BigDecimal.ONE, type,
                new EffectivePeriod(start, end), null);
    }

    private static ProductIdentification identification(String code, ProductIdentificationType type) {
        return new ProductIdentification(UUID.randomUUID(), new ProductCode(code), type, null);
    }

    private static PriceComponent price(EffectivePeriod period, String amount) {
        return new PriceComponent(UUID.randomUUID(), money(amount), PriceComponentType.BASE_PRICE, period,
                PriceScope.unrestricted(), null, null, SaleType.STANDARD_RETAIL_SALES);
    }

    private static Money money(String amount) {
        return new Money(new BigDecimal(amount), Currency.getInstance("IDR"));
    }
}
