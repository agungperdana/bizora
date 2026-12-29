package com.adp.bizora.investment.application;

import javax.money.MonetaryAmount;
import java.time.LocalDate;

/**
 * A request to open an investment, with the investor's details as typed by a user.
 *
 * @param email    optional
 * @param phone    optional; mobile or landline, with or without a country code
 * @param openedOn the day the initial amount was invested
 */
public record OpenInvestment(String identityNumber, String investorName, String email, String phone,
                             MonetaryAmount initialAmount, LocalDate openedOn) {
}
