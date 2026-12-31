package com.adp.bizora.ui.products;

import com.adp.bizora.products.application.ProductService;
import com.adp.bizora.products.application.ProductService.EntryType;
import com.adp.bizora.products.domain.*;
import com.adp.bizora.shared.money.Money;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.concurrent.DelegatingSecurityContextExecutorService;
import org.springframework.security.test.context.support.WithMockUser;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:products_web;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=validate",
        "vaadin.launch-browser=false"
})
@WithMockUser(roles = {"PRODUCT_VIEW", "PRODUCT_CREATE", "PRODUCT_UPDATE", "PRODUCT_REMOVE", "PRODUCT_MANAGE_CATALOGS"})
class ProductApplicationTest {
    private static final LocalDate START = LocalDate.of(2026, 1, 1);
    @Autowired ProductService service;

    @Test
    void commitsAndRestoresEveryRelationshipAndCatalogWithoutLosingPrecision() {
        UnitOfMeasure piece = service.createUnit("Piece", "Counted individually", UOMType.COUNT);
        UnitOfMeasure dozen = service.createUnit("Dozen", null, UOMType.COUNT);
        service.putFactor(dozen.unitId(), piece.unitId(), new BigDecimal("12.000000000001"));
        assertThatThrownBy(() -> service.addFactor(dozen.unitId(), piece.unitId(), BigDecimal.ONE))
                .hasMessage("A conversion for this unit already exists");
        ProductCategory category = new ProductCategory(new ProductCategoryId(UUID.randomUUID()), "Accessories", "Category note", null);
        ProductCategory child = new ProductCategory(new ProductCategoryId(UUID.randomUUID()), "Bags", null, category.categoryId());
        ProductFeature feature = new ProductFeature(new ProductFeatureId(UUID.randomUUID()), "Blue", "Feature note", ProductFeatureType.COLOR);
        service.saveCategory(category); service.saveCategory(child); service.saveFeature(feature);
        Product raw = create("Canvas", ProductType.RAW_MATERIAL, piece);
        Product product = service.create("Tote", ProductType.FINISHED_GOODS, dozen.unitId(),
                new ProductLifecycle(START, START.plusYears(2), START.plusYears(3)), "Product note");
        UUID id = product.productId().value();
        EffectivePeriod period = new EffectivePeriod(START, START.plusYears(1));
        ProductIdentification code = new ProductIdentification(UUID.randomUUID(), new ProductCode("BAG-001"), ProductIdentificationType.SKU, "Code note");
        ProductComponent component = new ProductComponent(UUID.randomUUID(), raw.productId(), new BigDecimal("0.123456789012"),
                ProductComponentType.COMPONENT, period, "Component note");
        ProductCategoryClassification classification = new ProductCategoryClassification(UUID.randomUUID(), child.categoryId(), period, true, "Primary bag");
        ProductFeatureApplicability applicability = new ProductFeatureApplicability(UUID.randomUUID(), feature.featureId(), period, ProductFeatureCategory.OPTIONAL_FEATURE);
        PriceComponent price = new PriceComponent(UUID.randomUUID(), money("123.123456789012"), PriceComponentType.BASE_PRICE, period,
                new PriceScope(new GeographicAreaId("ID-JK"), child.categoryId(), new PartyId("ORG-1"), new PartyId("CUSTOMER-1"), feature.featureId()),
                new QuantityBreak(new BigDecimal("1.25"), new BigDecimal("10.5")),
                new OrderValue(new BigDecimal("100.001"), new BigDecimal("1000.999")), SaleType.INTERNET_SALES);
        ProductCost cost = new ProductCost(UUID.randomUUID(), money("12.123456789012"), ProductCostType.ESTIMATED_MATERIAL_COST,
                period, new CostScope(new GeographicAreaId("ID-JK"), feature.featureId(), new PartyId("SUPPLIER-1")));
        ProductSupplier supplier = new ProductSupplier(UUID.randomUUID(), new PartyId("SUPPLIER-1"), period, "Supplier note");
        service.put(id, code); service.put(id, component); service.put(id, classification); service.put(id, applicability);
        service.put(id, price); service.put(id, cost); service.put(id, supplier);

        Product restored = service.product(id).orElseThrow();
        assertThat(restored.name().value()).isEqualTo("Tote");
        assertThat(restored.lifecycle()).isEqualTo(product.lifecycle());
        assertThat(restored.comment()).isEqualTo("Product note");
        assertThat(restored.codes()).containsExactly(code);
        assertThat(restored.components()).containsExactly(component);
        assertThat(restored.classifications()).containsExactly(classification);
        assertThat(restored.features()).containsExactly(applicability);
        assertThat(restored.prices()).containsExactly(price);
        assertThat(restored.costs()).containsExactly(cost);
        assertThat(restored.suppliers()).containsExactly(supplier);
        assertThat(service.products()).anyMatch(value -> value.productId().equals(product.productId()) && value.prices().equals(restored.prices()));
        assertThat(service.categories()).contains(category, child);
        assertThat(service.features()).contains(feature);
        UnitOfMeasure restoredUnit = service.units().stream().filter(unit -> unit.unitId().equals(dozen.unitId())).findFirst().orElseThrow();
        assertThat(restoredUnit.convert(BigDecimal.ONE, piece.unitId())).isEqualByComparingTo("12.000000000001");

        service.put(id, new ProductIdentification(code.id(), new ProductCode("BAG-002"), code.type(), null));
        service.put(id, new ProductComponent(component.id(), raw.productId(), new BigDecimal("0.5"), component.type(), period, null));
        service.removeEntry(id, EntryType.PRICE, price.id());
        assertThat(service.product(id).orElseThrow().codes()).extracting(value -> value.code().value()).containsExactly("BAG-002");
        assertThat(service.product(id).orElseThrow().components()).extracting(ProductComponent::quantity).containsExactly(new BigDecimal("0.5"));
        assertThat(service.product(id).orElseThrow().prices()).isEmpty();
        assertThat(service.product(id).orElseThrow().costs()).containsExactly(cost);
        service.remove(id);
        assertThat(service.product(id)).isEmpty();
    }

    @Test
    void commitsOpenDatesWildcardScopesAndServiceProducts() {
        UnitOfMeasure unit = service.createUnit("Hour", null, UOMType.TIME);
        Product product = create("Consulting", ProductType.SERVICE, unit);
        PriceComponent price = new PriceComponent(UUID.randomUUID(), money("10"), PriceComponentType.BASE_PRICE,
                EffectivePeriod.unbounded(), PriceScope.unrestricted(), null, null, SaleType.STANDARD_RETAIL_SALES);
        ProductCost cost = new ProductCost(UUID.randomUUID(), money("1"), ProductCostType.ESTIMATED_LABOR_COST,
                EffectivePeriod.unbounded(), CostScope.unrestricted());
        service.put(product.productId().value(), price); service.put(product.productId().value(), cost);
        Product restored = service.product(product.productId().value()).orElseThrow();
        assertThat(restored.isService()).isTrue();
        assertThat(restored.prices()).containsExactly(price);
        assertThat(restored.costs()).containsExactly(cost);
    }

    @Test
    void rejectsMissingReferencesAndEffectiveCyclesWithoutChangingSavedData() {
        UnitOfMeasure unit = service.createUnit("Cycle piece", null, UOMType.COUNT);
        Product first = create("Cycle A", ProductType.SUBASSEMBLY, unit);
        Product second = create("Cycle B", ProductType.SUBASSEMBLY, unit);
        UUID id = first.productId().value();
        assertThatThrownBy(() -> service.create("Missing unit", ProductType.SERVICE, new UnitOfMeasureId(UUID.randomUUID()),
                ProductLifecycle.unspecified(), null)).hasMessage("Unit of measure not found.");
        assertThatThrownBy(() -> service.put(id, component(new ProductId(UUID.randomUUID()), EffectivePeriod.unbounded())))
                .hasMessage("Component product not found.");
        assertThatThrownBy(() -> service.put(id, new ProductCategoryClassification(UUID.randomUUID(), new ProductCategoryId(UUID.randomUUID()),
                EffectivePeriod.unbounded(), true, null))).hasMessage("Category not found.");
        service.put(id, component(second.productId(), EffectivePeriod.unbounded()));
        assertThatThrownBy(() -> service.put(second.productId().value(), component(first.productId(), EffectivePeriod.unbounded())))
                .hasMessage("Component relationships contain an effective cycle.");
        assertThat(service.product(second.productId().value()).orElseThrow().components()).isEmpty();
        assertThat(service.product(id).orElseThrow().classifications()).isEmpty();
    }

    @Test
    void permitsCyclesInDisjointPeriodsButRejectsTouchingEffectiveDatesAndOverlap() {
        UnitOfMeasure unit = service.createUnit("Temporal piece", null, UOMType.COUNT);
        Product first = create("Temporal A", ProductType.SUBASSEMBLY, unit);
        Product second = create("Temporal B", ProductType.SUBASSEMBLY, unit);
        service.put(first.productId().value(), component(second.productId(), new EffectivePeriod(START, START.plusDays(1))));
        ProductComponent reverse = component(first.productId(), new EffectivePeriod(START.plusDays(2), null));
        service.put(second.productId().value(), reverse);
        assertThatThrownBy(() -> service.put(second.productId().value(), new ProductComponent(reverse.id(), first.productId(),
                BigDecimal.ONE, reverse.type(), new EffectivePeriod(START.plusDays(1), null), null)))
                .hasMessage("Component relationships contain an effective cycle.");
        assertThatThrownBy(() -> service.put(first.productId().value(), component(second.productId(), new EffectivePeriod(START.plusDays(1), null))))
                .hasMessage("Component periods overlap for this product and relationship type");
        assertThat(service.product(second.productId().value()).orElseThrow().components()).containsExactly(reverse);
    }

    @Test
    void validatesCategoryCyclesAndProtectsReferencedCatalogsAndProducts() {
        UnitOfMeasure unit = service.createUnit("Referenced piece", null, UOMType.COUNT);
        UnitOfMeasure pack = service.createUnit("Referenced pack", null, UOMType.COUNT);
        service.putFactor(pack.unitId(), unit.unitId(), BigDecimal.TEN);
        ProductCategory parent = new ProductCategory(new ProductCategoryId(UUID.randomUUID()), "Parent", null, null);
        ProductCategory child = new ProductCategory(new ProductCategoryId(UUID.randomUUID()), "Child", null, parent.categoryId());
        ProductFeature feature = new ProductFeature(new ProductFeatureId(UUID.randomUUID()), "Referenced color", null, ProductFeatureType.COLOR);
        service.saveCategory(parent); service.saveCategory(child); service.saveFeature(feature);
        assertThatThrownBy(() -> service.saveCategory(new ProductCategory(parent.categoryId(), parent.name(), null, child.categoryId())))
                .hasMessage("Category hierarchy contains a cycle.");
        Product raw = create("Referenced raw", ProductType.RAW_MATERIAL, unit);
        Product product = create("Referenced product", ProductType.FINISHED_GOODS, unit);
        service.put(product.productId().value(), component(raw.productId(), EffectivePeriod.unbounded()));
        service.put(product.productId().value(), new PriceComponent(UUID.randomUUID(), money("1"), PriceComponentType.BASE_PRICE,
                EffectivePeriod.unbounded(), new PriceScope(null, child.categoryId(), null, null, feature.featureId()), null, null,
                SaleType.STANDARD_RETAIL_SALES));
        assertThatThrownBy(() -> service.remove(raw.productId().value())).hasMessageContaining("referenced");
        assertThatThrownBy(() -> service.removeUnit(unit.unitId())).hasMessageContaining("referenced");
        assertThatThrownBy(() -> service.removeCategory(parent.categoryId())).hasMessageContaining("referenced");
        assertThatThrownBy(() -> service.removeCategory(child.categoryId())).hasMessageContaining("referenced");
        assertThatThrownBy(() -> service.removeFeature(feature.featureId())).hasMessageContaining("referenced");
        assertThatThrownBy(() -> service.reviseUnit(unit.unitId(), unit.name(), null, UOMType.MASS))
                .hasMessage("Conversion units must have the same dimension");
        service.remove(product.productId().value()); service.remove(raw.productId().value());
        service.removeCategory(child.categoryId()); service.removeCategory(parent.categoryId()); service.removeFeature(feature.featureId());
        service.removeFactor(pack.unitId(), unit.unitId()); service.removeUnit(unit.unitId()); service.removeUnit(pack.unitId());
        assertThat(service.categories()).doesNotContain(parent, child);
        assertThat(service.features()).doesNotContain(feature);
    }

    @Test
    void refusesValuesThatWouldBeRoundedByTheDatabase() {
        UnitOfMeasure unit = service.createUnit("Precision piece", null, UOMType.COUNT);
        Product product = create("Precision parent", ProductType.FINISHED_GOODS, unit);
        Product raw = create("Precision raw", ProductType.RAW_MATERIAL, unit);
        assertThatThrownBy(() -> service.put(product.productId().value(), new ProductComponent(UUID.randomUUID(), raw.productId(),
                new BigDecimal("0.1234567890123"), ProductComponentType.COMPONENT, EffectivePeriod.unbounded(), null)))
                .hasMessage("Use at most 12 decimal places");
        assertThatThrownBy(() -> service.put(product.productId().value(), new ProductCost(UUID.randomUUID(),
                money("100000000000000000000000000"), ProductCostType.ESTIMATED_OTHER_COST,
                EffectivePeriod.unbounded(), CostScope.unrestricted()))).hasMessage("Value is too large");
        assertThat(service.product(product.productId().value()).orElseThrow().components()).isEmpty();
        assertThat(service.product(product.productId().value()).orElseThrow().costs()).isEmpty();
    }

    @Test
    void concurrentRelationshipAddsAreNotLostAndCrossProductCyclesAreSerialized() throws Exception {
        UnitOfMeasure unit = service.createUnit("Concurrent piece", null, UOMType.COUNT);
        Product first = create("Concurrent A", ProductType.SUBASSEMBLY, unit);
        Product second = create("Concurrent B", ProductType.SUBASSEMBLY, unit);
        runConcurrent(() -> { service.put(first.productId().value(), new ProductIdentification(UUID.randomUUID(),
                        new ProductCode("CONCURRENT-A"), ProductIdentificationType.SKU, null)); return true; },
                () -> { service.put(first.productId().value(), new ProductIdentification(UUID.randomUUID(),
                        new ProductCode("CONCURRENT-B"), ProductIdentificationType.SKU, null)); return true; });
        assertThat(service.product(first.productId().value()).orElseThrow().codes()).hasSize(2);
        List<Boolean> results = runConcurrent(() -> addCycleEdge(first, second), () -> addCycleEdge(second, first));
        assertThat(results).containsExactlyInAnyOrder(true, false);
    }

    @Test
    @WithMockUser(roles = "PRODUCT_VIEW")
    void viewOnlyAccessCannotMutateProductsOrCatalogs() {
        assertThat(service.products()).isNotNull();
        assertThat(service.units()).isNotNull();
        assertThatThrownBy(() -> service.createUnit("Denied", null, UOMType.COUNT)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.create("Denied", ProductType.SERVICE, new UnitOfMeasureId(UUID.randomUUID()),
                ProductLifecycle.unspecified(), null)).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.put(UUID.randomUUID(), new ProductIdentification(UUID.randomUUID(),
                new ProductCode("DENIED"), ProductIdentificationType.SKU, null))).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.remove(UUID.randomUUID())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.removeEntry(UUID.randomUUID(), EntryType.PRICE, UUID.randomUUID())).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @WithMockUser(roles = "USER")
    void unrelatedUsersCannotReadTheCatalog() {
        assertThatThrownBy(service::products).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(service::units).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(service::categories).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(service::features).isInstanceOf(AccessDeniedException.class);
    }

    private boolean addCycleEdge(Product from, Product to) {
        try {
            service.put(from.productId().value(), component(to.productId(), EffectivePeriod.unbounded()));
            return true;
        } catch (IllegalStateException e) {
            assertThat(e).hasMessage("Component relationships contain an effective cycle.");
            return false;
        }
    }

    private static List<Boolean> runConcurrent(Callable<Boolean> first, Callable<Boolean> second) throws Exception {
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        var executor = new DelegatingSecurityContextExecutorService(Executors.newFixedThreadPool(2));
        try {
            Callable<Boolean> one = () -> { ready.countDown(); if (!go.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Start timeout"); return first.call(); };
            Callable<Boolean> two = () -> { ready.countDown(); if (!go.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("Start timeout"); return second.call(); };
            var a = executor.submit(one); var b = executor.submit(two);
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            go.countDown();
            return List.of(a.get(20, TimeUnit.SECONDS), b.get(20, TimeUnit.SECONDS));
        } finally {
            go.countDown(); executor.shutdownNow();
        }
    }

    private Product create(String name, ProductType type, UnitOfMeasure unit) {
        return service.create(name, type, unit.unitId(), ProductLifecycle.unspecified(), null);
    }

    private static ProductComponent component(ProductId target, EffectivePeriod period) {
        return new ProductComponent(UUID.randomUUID(), target, BigDecimal.ONE, ProductComponentType.COMPONENT, period, null);
    }

    private static Money money(String amount) { return new Money(new BigDecimal(amount), Currency.getInstance("IDR")); }
}
