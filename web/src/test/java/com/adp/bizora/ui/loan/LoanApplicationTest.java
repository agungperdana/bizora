package com.adp.bizora.ui.loan;

import com.adp.bizora.loan.application.LoanService;
import com.adp.bizora.loan.domain.InterestTerms;
import com.adp.bizora.loan.domain.Loan;
import com.adp.bizora.loan.domain.LoanInstallment;
import com.adp.bizora.shared.money.Money;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.concurrent.DelegatingSecurityContextExecutorService;
import org.springframework.security.test.context.support.WithMockUser;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:loan_web;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=validate",
        "vaadin.launch-browser=false"
})
@WithMockUser(roles = {"LOAN_VIEW", "LOAN_CREATE", "LOAN_RECORD_PAYMENT"})
class LoanApplicationTest {
    private static final LocalDate START = LocalDate.of(2026, 1, 1);
    @Autowired
    LoanService service;

    @Test
    void commitsAndRestoresSchedulesPaymentsAndRoundingRemainders() {
        Loan loan = service.create("Company bank", money("100"), terms("0"), START, null,
                List.of(START.plusMonths(1), START.plusMonths(2), START.plusMonths(3)));
        service.recordPayment(loan.loanId().value(), money("50"), START.plusDays(1), "First payment");

        Loan restored = service.loan(loan.loanId().value()).orElseThrow();
        assertThat(restored.installmentHistory()).extracting(LoanInstallment::status)
                .containsExactly(LoanInstallment.Status.PAID, LoanInstallment.Status.PARTIAL,
                        LoanInstallment.Status.UNPAID);
        assertThat(restored.finalInstallmentAmount()).contains(money("33.34"));
        assertThat(restored.outstandingBalance()).isEqualTo(money("50"));
        assertThat(restored.paymentHistory().getFirst().note()).isEqualTo("First payment");
        assertThat(service.loans()).anyMatch(item -> item.loanId().equals(loan.loanId())
                && item.paymentHistory().equals(restored.paymentHistory()));
        service.recordPayment(loan.loanId().value(), money("50"), START.plusDays(2), null);
        assertThat(service.loan(loan.loanId().value()).orElseThrow().isPaidOff()).isTrue();
    }

    @Test
    void commitsBulletTermsAndPartialPeriodInterest() {
        Loan loan = service.create("Bullet lender", money("100"), terms("10"), START,
                START.plusMonths(1).plusDays(1), List.of());
        Loan restored = service.loan(loan.loanId().value()).orElseThrow();
        assertThat(restored.installmentHistory()).isEmpty();
        assertThat(restored.dueDate()).isEqualTo(START.plusMonths(1).plusDays(1));
        assertThat(restored.scheduledTotal()).isEqualTo(money("120"));
    }

    @Test
    void rejectedPaymentsLeavePersistedHistoriesUnchanged() {
        Loan loan = service.create("Unchanged lender", money("100"), terms("0"), START, null,
                List.of(START.plusMonths(1)));
        assertThatThrownBy(() -> service.recordPayment(loan.loanId().value(), money("101"), START, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.recordPayment(loan.loanId().value(), money("50"), START, "X".repeat(501)))
                .isInstanceOf(IllegalArgumentException.class);
        Loan restored = service.loan(loan.loanId().value()).orElseThrow();
        assertThat(restored.paymentHistory()).isEmpty();
        assertThat(restored.installmentHistory().getFirst().paidAmount()).isEqualTo(money("0"));
    }

    @Test
    void concurrentPaymentsCannotOverpayOrLoseHistory() throws Exception {
        Loan loan = service.create("Concurrent lender", money("100"), terms("0"), START, null,
                List.of(START.plusMonths(1)));
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        var executor = new DelegatingSecurityContextExecutorService(Executors.newFixedThreadPool(2));
        try {
            java.util.concurrent.Callable<Boolean> payment = () -> {
                ready.countDown();
                if (!go.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Timed out waiting for concurrent payment");
                }
                try {
                    service.recordPayment(loan.loanId().value(), money("60"), START, null);
                    return true;
                } catch (IllegalArgumentException e) {
                    assertThat(e).hasMessage("Payment exceeds the outstanding balance");
                    return false;
                }
            };
            var first = executor.submit(payment);
            var second = executor.submit(payment);
            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
            go.countDown();
            assertThat(List.of(first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(true, false);
        } finally {
            go.countDown();
            executor.shutdownNow();
        }
        Loan restored = service.loan(loan.loanId().value()).orElseThrow();
        assertThat(restored.paymentHistory()).hasSize(1);
        assertThat(restored.outstandingBalance()).isEqualTo(money("40"));
    }

    @Test
    @WithMockUser(roles = "LOAN_VIEW")
    void viewOnlyPermissionDoesNotAllowMutations() {
        assertThat(service.loans()).isNotNull();
        assertThatThrownBy(() -> service.create("Denied", money("100"), terms("0"), START,
                START.plusMonths(1), List.of())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.recordPayment(java.util.UUID.randomUUID(), money("1"), START, null))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @WithMockUser(roles = "USER")
    void unrelatedUsersCannotReadCompanyDebt() {
        assertThatThrownBy(service::loans).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.loan(java.util.UUID.randomUUID()))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void rejectsValuesTheDatabaseWouldRound() {
        assertThatThrownBy(() -> service.create("Too precise", money("0.1234567890123"), terms("0"),
                START, START.plusMonths(1), List.of()))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("Use at most 12 decimal places");
    }

    private static Money money(String value) {
        return new Money(new BigDecimal(value), Currency.getInstance("IDR"));
    }

    private static InterestTerms terms(String value) {
        return new InterestTerms(money(value), InterestTerms.Period.MONTH);
    }
}
