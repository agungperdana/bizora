package com.adp.bizora.investment;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * A single deposit or withdrawal.
 */
public record TransactionRecord(long id, long investorId, String investorName, TransactionType type,
                                BigDecimal amount, LocalDate date, String note) {
}
