package com.adp.bizora.investment.domain;

import com.adp.bizora.shared.money.Money;

import java.time.Instant;
import java.util.Objects;

/** A business profit and the investor's share of it. It does not change the invested balance. */
public record ProfitRecord(Money businessProfit, Money investorShare, Instant occurredAt) {
    public ProfitRecord {
        Objects.requireNonNull(businessProfit, "Business profit is required");
        Objects.requireNonNull(investorShare, "Investor share is required");
        Objects.requireNonNull(occurredAt, "Profit time is required");
        if (businessProfit.amount().signum() <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
    }
}
