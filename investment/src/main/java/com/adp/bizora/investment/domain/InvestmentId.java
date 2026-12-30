package com.adp.bizora.investment.domain;

import java.util.Objects;
import java.util.UUID;

public record InvestmentId(UUID value) {
    public InvestmentId {
        Objects.requireNonNull(value, "Investment id is required");
    }
}
