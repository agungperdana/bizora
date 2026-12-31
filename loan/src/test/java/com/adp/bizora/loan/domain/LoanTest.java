package com.adp.bizora.loan.domain;

import com.adp.bizora.shared.money.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoanTest {

    private static final Currency IDR = Currency.getInstance("IDR");
    private static final Currency USD = Currency.getInstance("USD");
    private static final Currency JPY = Currency.getInstance("JPY");
    private static final LocalDate BORROWED_ON = LocalDate.of(2026, 1, 1);

    @Test
    void buildsScheduledInstallmentsAndAllocatesPaymentsInOrder() {
        Loan loan = installmentLoan(money("1000", IDR), money("20", IDR),
                InterestTerms.Period.MONTH, List.of(
                        BORROWED_ON.plusMonths(1), BORROWED_ON.plusMonths(2), BORROWED_ON.plusMonths(3),
                        BORROWED_ON.plusMonths(4), BORROWED_ON.plusMonths(5)));

        assertEquals(5, loan.installmentCount());
        assertEquals(money("220", IDR), loan.installmentAmount().orElseThrow());
        assertEquals(money("220", IDR), loan.finalInstallmentAmount().orElseThrow());
        assertEquals(money("100", IDR), loan.scheduledInterestAmount());
        assertEquals(money("1100", IDR), loan.scheduledTotal());
        assertEquals(BORROWED_ON.plusMonths(5), loan.installmentHistory().getLast().dueDate());

        loan.recordPayment(money("500", IDR), BORROWED_ON.plusMonths(1), "First payment");

        assertEquals(money("600", IDR), loan.outstandingBalance());
        assertEquals(LoanInstallment.Status.PAID, loan.installmentHistory().get(0).status());
        assertEquals(LoanInstallment.Status.PAID, loan.installmentHistory().get(1).status());
        assertEquals(LoanInstallment.Status.PARTIAL, loan.installmentHistory().get(2).status());
        assertEquals(money("60", IDR), loan.installmentHistory().get(2).paidAmount());
        assertEquals(1, loan.paymentHistory().size());
        assertEquals(new LoanPayment(money("500", IDR), BORROWED_ON.plusMonths(1), "First payment"),
                loan.paymentHistory().getFirst());

        loan.recordPayment(money("600", IDR), BORROWED_ON.plusMonths(2), null);

        assertEquals(Money.zero(IDR), loan.outstandingBalance());
        assertTrue(loan.isPaidOff());
        assertTrue(loan.installmentHistory().stream()
                .allMatch(installment -> installment.status() == LoanInstallment.Status.PAID));
    }

    @Test
    void roundsRegularInstallmentsAndAdjustsTheFinalInstallment() {
        Loan jpyLoan = installmentLoan(money("100", JPY), money("0", JPY), InterestTerms.Period.MONTH,
                List.of(BORROWED_ON.plusMonths(1), BORROWED_ON.plusMonths(2), BORROWED_ON.plusMonths(3)));
        assertEquals(money("33", JPY), jpyLoan.installmentAmount().orElseThrow());
        assertEquals(money("34", JPY), jpyLoan.finalInstallmentAmount().orElseThrow());

        Loan usdLoan = installmentLoan(money("100", USD), money("5", USD), InterestTerms.Period.MONTH,
                List.of(BORROWED_ON.plusMonths(1), BORROWED_ON.plusMonths(2), BORROWED_ON.plusMonths(3)));
        assertEquals(money("38.33", USD), usdLoan.installmentAmount().orElseThrow());
        assertEquals(money("38.34", USD), usdLoan.finalInstallmentAmount().orElseThrow());

        assertThrows(IllegalArgumentException.class,
                () -> installmentLoan(money("0.009", USD), money("0.002", USD),
                        InterestTerms.Period.MONTH,
                        List.of(BORROWED_ON.plusMonths(1), BORROWED_ON.plusMonths(2), BORROWED_ON.plusMonths(3))));
    }

    @Test
    void bulletLoanDueDateCoversTheWholeAmountAndRoundsUpPartialInterestPeriods() {
        Loan loan = bulletLoan(money("100", IDR), money("10", IDR), InterestTerms.Period.MONTH,
                LocalDate.of(2026, 2, 2));

        assertEquals(0, loan.installmentCount());
        assertTrue(loan.installmentAmount().isEmpty());
        assertEquals(LocalDate.of(2026, 2, 2), loan.dueDate());
        assertEquals(money("20", IDR), loan.scheduledInterestAmount());
        assertEquals(money("120", IDR), loan.scheduledTotal());
        loan.recordPayment(money("120", IDR), LocalDate.of(2026, 2, 2), null);
        assertTrue(loan.isPaidOff());
    }

    @Test
    void rejectsOverpaymentsAndOperationsAfterPayoffWithoutChangingHistory() {
        Loan loan = installmentLoan(money("100", IDR), money("0", IDR), InterestTerms.Period.YEAR,
                List.of(BORROWED_ON.plusMonths(1), BORROWED_ON.plusMonths(2)));
        assertThrows(IllegalArgumentException.class,
                () -> loan.recordPayment(money("101", IDR), BORROWED_ON.plusDays(1), null));
        assertEquals(0, loan.paymentHistory().size());
        loan.recordPayment(money("100", IDR), BORROWED_ON.plusDays(1), null);

        assertThrows(IllegalStateException.class,
                () -> loan.recordPayment(money("1", IDR), BORROWED_ON.plusDays(2), null));
        assertEquals(1, loan.paymentHistory().size());
        assertEquals(Money.zero(IDR), loan.outstandingBalance());
    }

    @Test
    void validatesTermsInstallmentsPaymentCurrencyAndDates() {
        assertThrows(IllegalArgumentException.class,
                () -> new InterestTerms(money("-1", IDR), InterestTerms.Period.DAY));
        assertThrows(IllegalArgumentException.class,
                () -> installmentLoan(money("100", IDR), money("1", USD), InterestTerms.Period.WEEK,
                        List.of(BORROWED_ON.plusWeeks(1))));
        assertThrows(IllegalArgumentException.class,
                () -> bulletLoan(money("100", IDR), money("1", IDR), InterestTerms.Period.MONTH, BORROWED_ON));
        assertThrows(IllegalArgumentException.class,
                () -> Loan.create(new LoanId(UUID.randomUUID()), new LenderName("Example Bank"),
                        money("100", IDR), 2,
                        new InterestTerms(money("1", IDR), InterestTerms.Period.MONTH),
                        BORROWED_ON, null, List.of(BORROWED_ON.plusMonths(1))));
        assertThrows(IllegalArgumentException.class,
                () -> installmentLoan(money("100", IDR), money("1", IDR), InterestTerms.Period.MONTH,
                        List.of(BORROWED_ON.plusMonths(1), BORROWED_ON.plusMonths(1))));

        Loan loan = installmentLoan(money("100", IDR), money("5", IDR), InterestTerms.Period.DAY,
                List.of(BORROWED_ON.plusDays(1)));
        assertThrows(IllegalArgumentException.class,
                () -> loan.recordPayment(money("1", IDR), BORROWED_ON.plusDays(1), "N".repeat(501)));
        assertEquals(Money.zero(IDR), loan.installmentHistory().getFirst().paidAmount());
        assertThrows(IllegalArgumentException.class,
                () -> loan.recordPayment(money("1", USD), BORROWED_ON.plusDays(1), null));
        assertThrows(IllegalArgumentException.class,
                () -> loan.recordPayment(money("1", IDR), BORROWED_ON.minusDays(1), null));
        assertEquals(money("100", IDR).add(money("5", IDR)), loan.outstandingBalance());
    }

    @Test
    void requiresPositivePrincipalAndLenderName() {
        assertThrows(IllegalArgumentException.class,
                () -> installmentLoan(money("0", IDR), money("0", IDR), InterestTerms.Period.MONTH,
                        List.of(BORROWED_ON.plusMonths(1))));
        assertThrows(IllegalArgumentException.class, () -> new LenderName(" "));
        assertThrows(IllegalArgumentException.class, () -> new LenderName("L".repeat(121)));
        assertEquals("Example Bank", new LenderName("  Example Bank ").value());
    }

    private static Loan installmentLoan(Money amount, Money interest, InterestTerms.Period period,
                                        List<LocalDate> dueDates) {
        return Loan.create(new LoanId(UUID.randomUUID()), new LenderName("Example Bank"), amount,
                dueDates.size(), new InterestTerms(interest, period), BORROWED_ON, null, dueDates);
    }

    private static Loan bulletLoan(Money amount, Money interest, InterestTerms.Period period, LocalDate dueDate) {
        return Loan.create(new LoanId(UUID.randomUUID()), new LenderName("Example Bank"), amount,
                0, new InterestTerms(interest, period), BORROWED_ON, dueDate, List.of());
    }

    private static Money money(String amount, Currency currency) {
        return new Money(new BigDecimal(amount), currency);
    }
}
