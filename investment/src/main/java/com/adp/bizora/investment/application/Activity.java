package com.adp.bizora.investment.application;

import com.adp.bizora.investment.domain.InvestmentId;

import javax.money.MonetaryAmount;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Money moving in or out of an investment, including the initial amount it was opened with.
 *
 * @param key  unique among all activity, for lists
 * @param note or {@code null}
 */
public record Activity(String key, InvestmentId investmentId, String investorName, Type type,
                       MonetaryAmount amount, LocalDate date, String note, Instant recordedAt) {

    public enum Type {
        OPENED, TOP_UP, WITHDRAWAL
    }

    /** Whether money came in, rather than going out. */
    public boolean incoming() {
        return type != Type.WITHDRAWAL;
    }
}
