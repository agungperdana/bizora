package com.adp.bizora.loan.domain;

import java.util.Objects;
import java.util.UUID;

public record LoanId(UUID value) {
    public LoanId {
        Objects.requireNonNull(value, "Loan id is required");
    }
}
