package com.adp.bizora.investment.domain;

import java.time.LocalDate;
import java.util.Objects;

public record InvestStart(LocalDate value) {
    public InvestStart {
        Objects.requireNonNull(value, "Invest start is required");
    }
}
