package com.adp.bizora.products.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EffectivePeriodTest {
    private static final LocalDate START = LocalDate.of(2026, 1, 1);
    private static final LocalDate END = START.plusMonths(1);

    @Test
    void periodsAreInclusiveAndSupportOpenBoundaries() {
        EffectivePeriod period = new EffectivePeriod(START, END);
        assertTrue(period.contains(START));
        assertTrue(period.contains(END));
        assertFalse(period.contains(START.minusDays(1)));
        assertFalse(period.contains(END.plusDays(1)));
        assertTrue(period.overlaps(new EffectivePeriod(END, null)));
        assertFalse(period.overlaps(new EffectivePeriod(END.plusDays(1), null)));
        assertTrue(EffectivePeriod.unbounded().overlaps(period));
        assertFalse(new EffectivePeriod(null, START.minusDays(1)).overlaps(period));
        assertTrue(new EffectivePeriod(null, END).contains(START.minusYears(1)));
        assertThrows(IllegalArgumentException.class, () -> new EffectivePeriod(END, START));
    }

    @Test
    void lifecycleSeparatesSalesDiscontinuationFromSupport() {
        ProductLifecycle lifecycle = new ProductLifecycle(START, END, END.plusYears(1));
        assertFalse(lifecycle.isAvailableOn(START.minusDays(1)));
        assertTrue(lifecycle.isAvailableOn(START));
        assertFalse(lifecycle.isAvailableOn(END));
        assertTrue(lifecycle.isSupportedOn(END));
        assertFalse(lifecycle.isSupportedOn(END.plusYears(1)));
        assertThrows(IllegalArgumentException.class, () -> new ProductLifecycle(END, START, null));
        assertThrows(IllegalArgumentException.class, () -> new ProductLifecycle(null, END, START));
        assertThrows(IllegalArgumentException.class, () -> new ProductLifecycle(END, null, START));
    }
}
