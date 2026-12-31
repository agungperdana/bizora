package com.adp.bizora.products.domain;

import com.adp.bizora.shared.money.Money;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

public record PriceComponent(UUID id, Money price, PriceComponentType type, EffectivePeriod period,
                             PriceScope scope, QuantityBreak quantityBreak, OrderValue orderValue,
                             SaleType saleType) {
    public PriceComponent {
        Objects.requireNonNull(id, "Price component id is required");
        Objects.requireNonNull(price, "Price is required");
        DomainValues.nonNegative(price.amount(), "Price");
        Objects.requireNonNull(type, "Price component type is required");
        Objects.requireNonNull(period, "Price effective period is required");
        Objects.requireNonNull(scope, "Price scope is required");
        Objects.requireNonNull(saleType, "Sale type is required");
    }

    public boolean isBasic() {
        return scope.isBasic();
    }

    public boolean appliesTo(LocalDate date, BigDecimal quantity, Money orderTotal, SaleType requestedSaleType,
                             PriceScope requestedScope) {
        Objects.requireNonNull(date, "Price date is required");
        DomainValues.nonNegative(quantity, "Order quantity");
        Objects.requireNonNull(orderTotal, "Order total is required");
        DomainValues.nonNegative(orderTotal.amount(), "Order total");
        Objects.requireNonNull(requestedSaleType, "Sale type is required");
        Objects.requireNonNull(requestedScope, "Price scope is required");
        return period.contains(date) && scope.matches(requestedScope) && saleType == requestedSaleType
                && price.currency().equals(orderTotal.currency())
                && (quantityBreak == null || quantityBreak.contains(quantity))
                && (orderValue == null || orderValue.contains(orderTotal.amount()));
    }
}
