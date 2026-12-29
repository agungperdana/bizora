package com.adp.bizora.investment.application;

import com.adp.bizora.investment.domain.InvestmentId;
import com.adp.bizora.investment.domain.PhoneType;

import javax.money.CurrencyUnit;
import javax.money.MonetaryAmount;
import java.time.LocalDate;

/**
 * An investment with its investor and money, ready to show.
 *
 * @param email     or {@code null}
 * @param phone     written for people, such as {@code +62 812-3456-7890}, or {@code null}
 * @param phoneType or {@code null} without a phone number
 */
public record InvestmentSummary(InvestmentId id, String identityNumber, String investorName, String email,
                                String phone, PhoneType phoneType, MonetaryAmount initialAmount,
                                MonetaryAmount totalInvested, MonetaryAmount totalWithdrawn, MonetaryAmount balance,
                                LocalDate openedOn, LocalDate lastActivity) {

    public CurrencyUnit currency() {
        return initialAmount.getCurrency();
    }
}
