package com.adp.bizora.investment;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * An investor with the money they have put in, taken out, and still have invested.
 *
 * @param lastActivity date of the most recent transaction, or {@code null} if there is none
 */
public record InvestorSummary(long id, String name, String phone, String email, String note,
                              BigDecimal totalInvested, BigDecimal totalWithdrawn, LocalDate lastActivity) {

    public BigDecimal balance() {
        return totalInvested.subtract(totalWithdrawn);
    }
}
