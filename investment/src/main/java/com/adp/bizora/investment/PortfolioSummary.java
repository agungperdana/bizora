package com.adp.bizora.investment;

import java.math.BigDecimal;

/**
 * Totals across all investors.
 */
public record PortfolioSummary(int investorCount, BigDecimal totalInvested, BigDecimal totalWithdrawn) {

    public BigDecimal balance() {
        return totalInvested.subtract(totalWithdrawn);
    }
}
