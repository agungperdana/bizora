package com.adp.bizora.investment.application;

import javax.money.CurrencyUnit;
import javax.money.MonetaryAmount;
import java.util.List;
import java.util.Optional;

/**
 * Totals across all investments. Money in different currencies is never added together, so there is one set of
 * totals per currency.
 *
 * @param totals per currency, the currency with the most investments first
 */
public record PortfolioSummary(int investmentCount, List<CurrencyTotals> totals) {

    public Optional<CurrencyTotals> totalsIn(CurrencyUnit currency) {
        return totals.stream().filter(total -> total.currency().equals(currency)).findFirst();
    }

    public record CurrencyTotals(CurrencyUnit currency, int investmentCount, MonetaryAmount invested,
                                 MonetaryAmount withdrawn) {

        public MonetaryAmount balance() {
            return invested.subtract(withdrawn);
        }
    }
}
