package com.adp.bizora.products.domain;

import com.adp.bizora.shared.money.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PricingTest {
    private static final LocalDate DATE = LocalDate.of(2026, 1, 1);

    @Test
    void pricesMatchAllScopeRestrictionsCurrencySaleTypeAndInclusiveThresholds() {
        PriceScope scope = new PriceScope(new GeographicAreaId("ID"), new ProductCategoryId(UUID.randomUUID()),
                new PartyId("ORG-1"), new PartyId("CUS-1"), new ProductFeatureId(UUID.randomUUID()));
        PriceComponent price = new PriceComponent(UUID.randomUUID(), money("10", "IDR"), PriceComponentType.BASE_PRICE,
                new EffectivePeriod(DATE, DATE.plusDays(1)), scope,
                new QuantityBreak(new BigDecimal("2"), new BigDecimal("5")),
                new OrderValue(new BigDecimal("100"), new BigDecimal("200")), SaleType.INTERNET_SALES);
        assertTrue(price.appliesTo(DATE, new BigDecimal("2"), money("100", "IDR"), SaleType.INTERNET_SALES, scope));
        assertTrue(price.appliesTo(DATE.plusDays(1), new BigDecimal("5"), money("200", "IDR"),
                SaleType.INTERNET_SALES, scope));
        assertFalse(price.appliesTo(DATE.minusDays(1), new BigDecimal("2"), money("100", "IDR"),
                SaleType.INTERNET_SALES, scope));
        assertFalse(price.appliesTo(DATE, BigDecimal.ONE, money("100", "IDR"), SaleType.INTERNET_SALES, scope));
        assertFalse(price.appliesTo(DATE, new BigDecimal("2"), money("201", "IDR"), SaleType.INTERNET_SALES, scope));
        assertFalse(price.appliesTo(DATE, new BigDecimal("2"), money("100", "USD"), SaleType.INTERNET_SALES, scope));
        assertFalse(price.appliesTo(DATE, new BigDecimal("2"), money("100", "IDR"),
                SaleType.STANDARD_RETAIL_SALES, scope));
        assertFalse(price.appliesTo(DATE, new BigDecimal("2"), money("100", "IDR"),
                SaleType.INTERNET_SALES, PriceScope.unrestricted()));
        assertFalse(scope.matches(new PriceScope(new GeographicAreaId("US"), scope.categoryId(),
                scope.organizationId(), scope.customerId(), scope.featureId())));
        assertFalse(scope.matches(new PriceScope(scope.areaId(), new ProductCategoryId(UUID.randomUUID()),
                scope.organizationId(), scope.customerId(), scope.featureId())));
        assertFalse(scope.matches(new PriceScope(scope.areaId(), scope.categoryId(),
                new PartyId("ORG-2"), scope.customerId(), scope.featureId())));
        assertFalse(scope.matches(new PriceScope(scope.areaId(), scope.categoryId(),
                scope.organizationId(), new PartyId("CUS-2"), scope.featureId())));
        assertFalse(scope.matches(new PriceScope(scope.areaId(), scope.categoryId(),
                scope.organizationId(), scope.customerId(), new ProductFeatureId(UUID.randomUUID()))));
        assertTrue(PriceScope.unrestricted().matches(scope));
        assertFalse(new PriceScope(null, null, null, scope.customerId(), null).isBasic());
        assertFalse(price.isBasic());
    }

    @Test
    void costsUseTypedAreaFeaturePartyAndCurrencyRestrictions() {
        CostScope scope = new CostScope(new GeographicAreaId("ID"), new ProductFeatureId(UUID.randomUUID()),
                new PartyId("SUP-1"));
        ProductCost cost = new ProductCost(UUID.randomUUID(), money("0", "IDR"),
                ProductCostType.ESTIMATED_PURCHASE_COST, new EffectivePeriod(DATE, DATE), scope);
        assertTrue(cost.appliesTo(DATE, Currency.getInstance("IDR"), scope));
        assertFalse(cost.appliesTo(DATE.plusDays(1), Currency.getInstance("IDR"), scope));
        assertFalse(cost.appliesTo(DATE, Currency.getInstance("USD"), scope));
        assertFalse(scope.matches(new CostScope(new GeographicAreaId("US"), scope.featureId(), scope.partyId())));
        assertFalse(scope.matches(new CostScope(scope.areaId(), new ProductFeatureId(UUID.randomUUID()), scope.partyId())));
        assertFalse(scope.matches(new CostScope(scope.areaId(), scope.featureId(), new PartyId("SUP-2"))));
        assertTrue(CostScope.unrestricted().matches(scope));
        assertTrue(CostScope.unrestricted().isBasic());
    }

    @Test
    void invalidAmountsAndThresholdRangesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new QuantityBreak(BigDecimal.TEN, BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class, () -> new OrderValue(BigDecimal.ZERO, BigDecimal.ONE.negate()));
        assertThrows(IllegalArgumentException.class, () -> new PriceComponent(UUID.randomUUID(), money("-1", "IDR"),
                PriceComponentType.BASE_PRICE, EffectivePeriod.unbounded(), PriceScope.unrestricted(),
                null, null, SaleType.STANDARD_RETAIL_SALES));
        assertThrows(IllegalArgumentException.class, () -> new ProductCost(UUID.randomUUID(), money("-1", "IDR"),
                ProductCostType.ESTIMATED_MATERIAL_COST, EffectivePeriod.unbounded(), CostScope.unrestricted()));
    }

    private static Money money(String amount, String currency) {
        return new Money(new BigDecimal(amount), Currency.getInstance(currency));
    }
}
