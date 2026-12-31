package com.adp.bizora.products.domain;

import com.adp.bizora.shared.money.Money;

import java.time.LocalDate;
import java.util.Currency;
import java.util.Objects;
import java.util.UUID;

public record ProductCost(UUID id, Money estimated, ProductCostType type, EffectivePeriod period, CostScope scope) {
    public ProductCost {
        Objects.requireNonNull(id, "Cost id is required");
        Objects.requireNonNull(estimated, "Estimated cost is required");
        DomainValues.nonNegative(estimated.amount(), "Estimated cost");
        Objects.requireNonNull(type, "Cost type is required");
        Objects.requireNonNull(period, "Cost effective period is required");
        Objects.requireNonNull(scope, "Cost scope is required");
    }

    public boolean isBasic() {
        return scope.isBasic();
    }

    public boolean appliesTo(LocalDate date, Currency currency, CostScope requestedScope) {
        Objects.requireNonNull(date, "Cost date is required");
        Objects.requireNonNull(currency, "Cost currency is required");
        Objects.requireNonNull(requestedScope, "Cost scope is required");
        return period.contains(date) && estimated.currency().equals(currency) && scope.matches(requestedScope);
    }
}
