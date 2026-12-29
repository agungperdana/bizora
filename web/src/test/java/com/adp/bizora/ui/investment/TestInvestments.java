package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.application.Activity;
import com.adp.bizora.investment.application.InvestmentSummary;
import com.adp.bizora.investment.domain.InvestmentId;
import com.adp.bizora.investment.domain.Money;
import com.adp.bizora.investment.domain.PhoneType;

import javax.money.Monetary;
import javax.money.MonetaryAmount;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Builds investment read models for UI tests.
 */
final class TestInvestments {

    private TestInvestments() {
    }

    static MonetaryAmount idr(String amount) {
        return Money.of(new BigDecimal(amount), Monetary.getCurrency("IDR"));
    }

    static InvestmentSummary investment(String name, String invested, String withdrawn) {
        MonetaryAmount in = idr(invested);
        MonetaryAmount out = idr(withdrawn);
        return new InvestmentSummary(InvestmentId.generate(), "3174012345670001", name, null, "+62 812-3456-7890",
                PhoneType.MOBILE, in, in, out, in.subtract(out), LocalDate.now(), LocalDate.now());
    }

    static Activity activity(InvestmentSummary investment, Activity.Type type, String amount, LocalDate date) {
        return new Activity(type + ":" + date, investment.id(), investment.investorName(), type, idr(amount), date,
                null, Instant.now());
    }
}
