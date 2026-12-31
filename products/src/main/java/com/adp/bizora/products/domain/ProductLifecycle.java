package com.adp.bizora.products.domain;

import java.time.LocalDate;
import java.util.Objects;

/** Introduction is inclusive; discontinuation and support-discontinuation take effect on their dates. */
public record ProductLifecycle(LocalDate introductionDate, LocalDate discontinuationDate,
                               LocalDate supportDiscontinuationDate) {
    public ProductLifecycle {
        requireOrder(introductionDate, discontinuationDate);
        requireOrder(introductionDate, supportDiscontinuationDate);
        requireOrder(discontinuationDate, supportDiscontinuationDate);
    }

    public static ProductLifecycle unspecified() {
        return new ProductLifecycle(null, null, null);
    }

    public boolean isAvailableOn(LocalDate date) {
        Objects.requireNonNull(date, "Lifecycle date is required");
        return introducedOn(date) && (discontinuationDate == null || date.isBefore(discontinuationDate));
    }

    public boolean isSupportedOn(LocalDate date) {
        Objects.requireNonNull(date, "Lifecycle date is required");
        return introducedOn(date)
                && (supportDiscontinuationDate == null || date.isBefore(supportDiscontinuationDate));
    }

    private boolean introducedOn(LocalDate date) {
        return introductionDate == null || !date.isBefore(introductionDate);
    }

    private static void requireOrder(LocalDate earlier, LocalDate later) {
        if (earlier != null && later != null && later.isBefore(earlier)) {
            throw new IllegalArgumentException("Product lifecycle dates must be in chronological order");
        }
    }
}
