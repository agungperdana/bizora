package com.adp.bizora.investment.infrastructure.persistence;

import com.adp.bizora.investment.application.CurrentAccount;
import com.adp.bizora.investment.application.InvestmentService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import java.util.Optional;
import static org.mockito.Mockito.when;

import com.adp.bizora.investment.domain.Investment;
import com.adp.bizora.investment.domain.InvestmentId;
import com.adp.bizora.investment.domain.InvestmentMovement;
import com.adp.bizora.investment.domain.InvestorName;
import com.adp.bizora.investment.domain.InvestStart;
import com.adp.bizora.investment.domain.ProfitSharing;
import com.adp.bizora.investment.domain.UserAccountName;
import com.adp.bizora.shared.money.Money;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;
import java.util.Currency;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
@Import({InvestmentService.class, JpaInvestmentRepository.class})
class InvestmentServiceTest {
    @Autowired
    InvestmentService service;
    @Autowired
    EntityManager entityManager;
    @MockitoBean
    CurrentAccount currentAccount;

    @Test
    void recordsProfitSharesWithoutChangingTheBalance() {
        UUID id = service.create("INV-001", "Sari", "sari@example.com", "08123456789", money("100"),
                LocalDate.of(2026, 1, 1), new BigDecimal("25"), List.of()).investmentId().value();
        entityManager.flush();
        entityManager.clear();
        service.recordProfit(id, money("10.10"));
        service.recordProfit(id, money("20"));
        entityManager.flush();
        entityManager.clear();

        Investment loaded = service.investments().getFirst();
        assertThat(loaded.profits()).extracting(profit -> profit.investorShare())
                .containsExactly(money("2.53"), money("5"));
        assertThat(loaded.totalProfit()).isEqualTo(money("7.53"));
        assertThat(loaded.investAmount()).isEqualTo(money("100"));
        assertThatThrownBy(() -> service.recordProfit(id, money("0"))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void investorsSeeAndManageOnlyTheirOwnInvestment() {
        UUID own = service.create("INV-001", "Sari", "sari@example.com", "08123456789", money("100"),
                LocalDate.of(2026, 1, 1), BigDecimal.ZERO, List.of()).investmentId().value();
        UUID other = service.create("INV-002", "Budi", "budi@example.com", "08123456789", money("100"),
                LocalDate.of(2026, 1, 1), BigDecimal.ZERO, List.of()).investmentId().value();
        entityManager.flush();
        when(currentAccount.accountName()).thenReturn(Optional.of("sari@example.com"));

        assertThat(service.myInvestments()).extracting(item -> item.investmentId().value()).containsExactly(own);
        service.linkMyAccount(own, "family");
        service.unlinkMyAccount(own, "family");
        assertThatThrownBy(() -> service.linkMyAccount(other, "family")).hasMessage("Investment not found");
        assertThatThrownBy(() -> service.unlinkMyAccount(own, "sari@example.com"))
                .hasMessage("You cannot remove your own account");

        service.linkMyAccount(own, "family");
        when(currentAccount.accountName()).thenReturn(Optional.of("family"));
        assertThatThrownBy(() -> service.unlinkMyAccount(own, "sari@example.com"))
                .hasMessage("The investor's email account cannot be removed");
    }

    private static Money money(String amount) {
        return new Money(new BigDecimal(amount), Currency.getInstance("USD"));
    }

    @Test
    void persistsHistoryAndAccountNamesAcrossReloads() {
        Investment created = service.create("INV-001", "Sari", "sari@example.com", "08123456789", money("100"), LocalDate.of(2026, 1, 1),
                new BigDecimal("25"), List.of());
        UUID id = created.investmentId().value();
        entityManager.flush();
        entityManager.clear();
        service.increase(id, money("50"));
        service.withdraw(id, money("20"));
        service.linkAccount(id, "sari");
        entityManager.flush();
        entityManager.clear();

        Investment loaded = service.investment(id).orElseThrow();
        assertThat(loaded.investAmount()).isEqualTo(money("130"));
        assertThat(loaded.history()).extracting(InvestmentMovement::type).containsExactly(
                InvestmentMovement.Type.OPENING, InvestmentMovement.Type.INCREASE, InvestmentMovement.Type.WITHDRAWAL);
        assertThat(loaded.userAccounts()).containsExactlyInAnyOrder(
                new UserAccountName("sari"), new UserAccountName("sari@example.com"));
        assertThat(service.investments()).hasSize(1);

        service.unlinkAccount(id, "sari");
        assertThatThrownBy(() -> service.close(id, money("100"))).isInstanceOf(IllegalStateException.class);
        service.close(id, money("130"));
        entityManager.flush();
        entityManager.clear();
        loaded = service.investment(id).orElseThrow();
        assertThat(loaded.isClosed()).isTrue();
        assertThat(loaded.investAmount()).isEqualTo(money("0"));
        assertThat(loaded.userAccounts()).containsExactly(new UserAccountName("sari@example.com"));
        assertThat(loaded.history().getLast().amount()).isEqualTo(money("130"));
    }

    @Test
    void rejectsAmountsThatCannotBeStoredExactly() {
        assertThatThrownBy(() -> service.create("INV-001", "Sari", "sari@example.com", "08123456789", money("0.0000000000001"),
                LocalDate.of(2026, 1, 1), BigDecimal.ZERO, List.of())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.create("INV-001", "Sari", "sari@example.com", "08123456789", money("100000000000000000000000000"),
                LocalDate.of(2026, 1, 1), BigDecimal.ZERO, List.of())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void requiresAnEmailAndPhoneAndRejectsAnEmailUsedTwice() {
        assertThatThrownBy(() -> service.create("INV-001", "Sari", " ", "08123456789", money("1"),
                LocalDate.of(2026, 1, 1), BigDecimal.ZERO, List.of())).hasMessage("Email address is required");
        assertThatThrownBy(() -> service.create("INV-001", "Sari", "sari", "08123456789", money("1"),
                LocalDate.of(2026, 1, 1), BigDecimal.ZERO, List.of())).hasMessage("Email address is not valid");
        assertThatThrownBy(() -> service.create("INV-001", "Sari", "sari@example.com", "", money("1"),
                LocalDate.of(2026, 1, 1), BigDecimal.ZERO, List.of())).hasMessage("Phone number is required");

        service.create("INV-001", "Sari", "sari@example.com", "08123456789", money("1"),
                LocalDate.of(2026, 1, 1), BigDecimal.ZERO, List.of());
        assertThatThrownBy(() -> service.create("INV-002", "Sari", "Sari@Example.com", "08123456789", money("1"),
                LocalDate.of(2026, 1, 1), BigDecimal.ZERO, List.of()))
                .hasMessage("Email sari@example.com already has an investment");
    }

    @Test
    void storesEnteredInvestorIdWithAccountsAndRejectsItTwice() {
        UUID id = service.create(" INV-001 ", "Sari", "sari@example.com", "08123456789", money("100"), LocalDate.of(2026, 1, 1),
                BigDecimal.ZERO, List.of("sari", "owner")).investmentId().value();
        entityManager.flush();
        entityManager.clear();

        Investment stored = service.investment(id).orElseThrow();
        assertThat(stored.investorId().value()).isEqualTo("INV-001");
        assertThat(stored.userAccounts()).extracting(account -> account.value())
                .containsExactlyInAnyOrder("sari", "owner", "sari@example.com");
        assertThatThrownBy(() -> service.create("INV-001", "Budi", "budi@example.com", "08123456789", money("1"),
                LocalDate.of(2026, 1, 1), BigDecimal.ZERO, List.of()))
                .hasMessage("Investor ID INV-001 already has an investment");
    }

    @Test
    void enforcesOneInvestmentPerInvestorInTheDatabase() {
        Investment first = service.create("INV-001", "Sari", "sari@example.com", "08123456789", money("100"), LocalDate.of(2026, 1, 1),
                BigDecimal.ZERO, List.of());
        Investment duplicate = Investment.create(new InvestmentId(UUID.randomUUID()), first.investorId(),
                new InvestorName("Sari"), new com.adp.bizora.investment.domain.EmailAddress("other@example.com"),
                first.phone(), money("10"), new InvestStart(LocalDate.of(2026, 1, 1)),
                new ProfitSharing(BigDecimal.ZERO), Instant.now());
        entityManager.flush();
        entityManager.persist(new InvestmentRecord(duplicate));
        assertThatThrownBy(entityManager::flush).isInstanceOf(jakarta.persistence.PersistenceException.class);
    }

    @Test
    void enforcesAccountLimitAfterReload() {
        UUID id = service.create("INV-001", "Sari", "sari@example.com", "08123456789", money("100"), LocalDate.of(2026, 1, 1),
                BigDecimal.ZERO, List.of()).investmentId().value();
        entityManager.flush();
        entityManager.clear();
        service.linkAccount(id, "one");
        service.linkAccount(id, "two");
        entityManager.flush();
        entityManager.clear();
        assertThatThrownBy(() -> service.linkAccount(id, "three")).isInstanceOf(IllegalStateException.class);
        assertThat(service.investment(id).orElseThrow().userAccounts()).hasSize(3);
    }
}
