package com.adp.bizora.products.domain;

import java.time.LocalDate;
import java.util.Objects;

/** Inclusive dates; a null boundary means the period is unbounded on that side. */
public record EffectivePeriod(LocalDate start, LocalDate end) {
    public EffectivePeriod {
        if (start != null && end != null && end.isBefore(start)) {
            throw new IllegalArgumentException("Effective period end cannot precede its start");
        }
    }

    public static EffectivePeriod unbounded() {
        return new EffectivePeriod(null, null);
    }

    public boolean contains(LocalDate date) {
        Objects.requireNonNull(date, "Effective date is required");
        return (start == null || !date.isBefore(start)) && (end == null || !date.isAfter(end));
    }

    public boolean overlaps(EffectivePeriod other) {
        Objects.requireNonNull(other, "Effective period is required");
        return !(end != null && other.start != null && end.isBefore(other.start))
                && !(other.end != null && start != null && other.end.isBefore(start));
    }
}
