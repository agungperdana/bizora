package com.adp.bizora.products.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnitOfMeasureTest {
    @Test
    void ownsExactConversionsWithoutMutatingOtherUnitsOrSnapshots() {
        UnitOfMeasure kg = unit("kg", UOMType.MASS);
        UnitOfMeasure grams = unit("g", UOMType.MASS);
        kg.addFactor(grams, new BigDecimal("1000"));
        Set<UOMFactor> original = kg.factors();
        assertEquals(0, new BigDecimal("250").compareTo(kg.convert(new BigDecimal("0.25"), grams.unitId())));
        assertTrue(grams.factors().isEmpty());
        assertThrows(UnsupportedOperationException.class, original::clear);
        assertThrows(IllegalStateException.class, () -> kg.addFactor(grams, new BigDecimal("2000")));
        assertThrows(IllegalArgumentException.class, () -> kg.updateFactor(grams, BigDecimal.ZERO));
        assertEquals(original, kg.factors());
        kg.updateFactor(grams, new BigDecimal("500"));
        assertEquals(Set.of(new UOMFactor(grams.unitId(), new BigDecimal("500"))), kg.factors());
        assertEquals(Set.of(new UOMFactor(grams.unitId(), new BigDecimal("1000"))), original);
        kg.removeFactor(grams.unitId());
        assertThrows(IllegalArgumentException.class, () -> kg.convert(BigDecimal.ONE, grams.unitId()));
        assertEquals(BigDecimal.ONE, kg.convert(BigDecimal.ONE, kg.unitId()));
    }

    @Test
    void rejectsSelfReferencesCrossDimensionConversionsAndInvalidCatalogValues() {
        UnitOfMeasure kg = unit("kg", UOMType.MASS);
        assertThrows(IllegalArgumentException.class, () -> kg.addFactor(kg, BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class, () -> kg.addFactor(unit("litre", UOMType.VOLUME), BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class, () -> kg.addFactor(unit("g", UOMType.MASS), BigDecimal.ONE.negate()));
        assertThrows(IllegalArgumentException.class, () -> kg.convert(BigDecimal.ONE.negate(), kg.unitId()));
        ProductCategoryId categoryId = new ProductCategoryId(UUID.randomUUID());
        assertThrows(IllegalArgumentException.class, () -> new ProductCategory(categoryId, "Category", null, categoryId));
        assertThrows(IllegalArgumentException.class, () -> new ProductFeature(new ProductFeatureId(UUID.randomUUID()),
                " ", null, ProductFeatureType.COLOR));
        assertThrows(IllegalArgumentException.class, () -> unit(" ", UOMType.COUNT));
    }

    private static UnitOfMeasure unit(String name, UOMType type) {
        return UnitOfMeasure.create(new UnitOfMeasureId(UUID.randomUUID()), name, null, type);
    }
}
