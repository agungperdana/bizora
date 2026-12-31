package com.adp.bizora.products.domain;

public record GeographicAreaId(String value) {
    public GeographicAreaId {
        value = DomainValues.requiredText(value, "Geographic area id", 120);
    }
}
