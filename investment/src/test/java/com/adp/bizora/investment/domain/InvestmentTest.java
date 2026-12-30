package com.adp.bizora.investment.domain;

import com.adp.bizora.shared.money.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InvestmentTest {

    private static final Currency IDR = Currency.getInstance("IDR");
    private static final Currency USD = Currency.getInstance("USD");
    private static final Instant OPENED = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant INCREASED = Instant.parse("2026-01-02T10:00:00Z");
    private static final Instant WITHDRAWN = Instant.parse("2026-01-03T10:00:00Z");
    private static final Instant CLOSED = Instant.parse("2026-01-04T10:00:00Z");

    private static Money money(String amount, Currency currency) {
        return new Money(new BigDecimal(amount), currency);
    }

    private static Investment investment() {
        return Investment.create(new InvestmentId(UUID.randomUUID()), new InvestorId("INV-001"),
                new InvestorName("Sari"), new EmailAddress("sari@example.com"), new PhoneNumber("08123456789"), money("100", IDR),
                new InvestStart(LocalDate.of(2026, 1, 1)), new ProfitSharing(new BigDecimal("30")), OPENED);
    }

    @Test
    void increasesAndPartiallyWithdrawsTheBalance() {
        Investment investment = investment();
        investment.increase(money("50", IDR), INCREASED);
        investment.withdraw(money("40", IDR), WITHDRAWN);
        assertThat(investment.investAmount()).isEqualTo(money("110", IDR));
        assertThat(investment.isClosed()).isFalse();
        assertThat(investment.history()).containsExactly(
                new InvestmentMovement(InvestmentMovement.Type.OPENING, money("100", IDR), OPENED),
                new InvestmentMovement(InvestmentMovement.Type.INCREASE, money("50", IDR), INCREASED),
                new InvestmentMovement(InvestmentMovement.Type.WITHDRAWAL, money("40", IDR), WITHDRAWN));
    }

    @Test
    void closesByWithdrawingTheRemainingBalanceAndRejectsFurtherOperations() {
        Investment investment = investment();
        investment.withdraw(money("40", IDR), WITHDRAWN);
        assertThat(investment.close(CLOSED)).isEqualTo(money("60", IDR));
        assertThat(investment.investAmount()).isEqualTo(Money.zero(IDR));
        assertThat(investment.isClosed()).isTrue();
        assertThat(investment.history().getLast()).isEqualTo(
                new InvestmentMovement(InvestmentMovement.Type.CLOSING_WITHDRAWAL, money("60", IDR), CLOSED));
        assertThatThrownBy(() -> investment.increase(money("1", IDR), CLOSED)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> investment.withdraw(money("1", IDR), CLOSED)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> investment.close(CLOSED)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void allowsClosingAnAlreadyWithdrawnBalance() {
        Investment investment = investment();
        investment.withdraw(money("100", IDR), WITHDRAWN);
        assertThat(investment.isClosed()).isFalse();
        assertThat(investment.close(CLOSED)).isEqualTo(Money.zero(IDR));
        assertThat(investment.isClosed()).isTrue();
        assertThat(investment.history().getLast()).isEqualTo(
                new InvestmentMovement(InvestmentMovement.Type.CLOSING_WITHDRAWAL, Money.zero(IDR), CLOSED));
    }

    @Test
    void rejectsInvalidMovementsWithoutChangingTheBalance() {
        Investment investment = investment();
        assertThatThrownBy(() -> investment.withdraw(money("101", IDR), WITHDRAWN)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> investment.withdraw(money("1", USD), WITHDRAWN)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> investment.increase(money("1", USD), INCREASED)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> investment.withdraw(money("0", IDR), WITHDRAWN)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> investment.increase(money("0", IDR), INCREASED)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> investment.increase(money("-1", IDR), INCREASED)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> investment.withdraw(money("-1", IDR), WITHDRAWN)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> investment.increase(money("1", IDR), null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> investment.withdraw(money("1", IDR), null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> investment.close(null)).isInstanceOf(NullPointerException.class);
        assertThat(investment.investAmount()).isEqualTo(money("100", IDR));
        assertThat(investment.history()).hasSize(1);
        assertThat(investment.isClosed()).isFalse();
    }

    @Test
    void historyIsAnImmutableSnapshot() {
        Investment investment = investment();
        List<InvestmentMovement> snapshot = investment.history();
        assertThatThrownBy(snapshot::clear).isInstanceOf(UnsupportedOperationException.class);
        investment.increase(money("50", IDR), INCREASED);
        assertThat(snapshot).hasSize(1);
        assertThat(investment.history()).hasSize(2);
    }

    @Test
    void linksUpToThreeDistinctUserAccountsAndAllowsReplacingOne() {
        Investment investment = investment();
        UserAccountName first = new UserAccountName("sari");
        UserAccountName second = new UserAccountName("budi");
        UserAccountName third = new UserAccountName("maya");
        UserAccountName fourth = new UserAccountName("raka");

        assertThat(investment.userAccounts()).isEmpty();
        investment.linkUserAccount(first);
        investment.linkUserAccount(second);
        investment.linkUserAccount(third);
        assertThatThrownBy(() -> investment.linkUserAccount(new UserAccountName(" sari ")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> investment.linkUserAccount(fourth)).isInstanceOf(IllegalStateException.class);
        assertThat(investment.userAccounts()).containsExactlyInAnyOrder(first, second, third);

        investment.unlinkUserAccount(second);
        investment.linkUserAccount(fourth);
        assertThat(investment.userAccounts()).containsExactlyInAnyOrder(first, third, fourth);
        assertThatThrownBy(() -> investment.unlinkUserAccount(second)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void userAccountReferencesAreImmutableSnapshotsAndRejectNull() {
        Investment investment = investment();
        UserAccountName account = new UserAccountName("sari");
        investment.linkUserAccount(account);
        Set<UserAccountName> snapshot = investment.userAccounts();
        assertThatThrownBy(snapshot::clear).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> investment.linkUserAccount(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> investment.unlinkUserAccount(null)).isInstanceOf(NullPointerException.class);
        investment.unlinkUserAccount(account);
        assertThat(snapshot).containsExactly(account);
        assertThat(investment.userAccounts()).isEmpty();
        assertThatThrownBy(() -> new UserAccountName(" ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new UserAccountName(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void enforcesValueObjectAndOpeningInvariants() {
        assertThatThrownBy(() -> new InvestorName(" ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ProfitSharing(new BigDecimal("-0.01")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ProfitSharing(new BigDecimal("100.01")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(new ProfitSharing(BigDecimal.ZERO)).isNotNull();
        assertThat(new ProfitSharing(BigDecimal.valueOf(100))).isNotNull();
        assertThatThrownBy(() -> new InvestmentMovement(InvestmentMovement.Type.CLOSING_WITHDRAWAL,
                money("-1", IDR), CLOSED)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Investment.create(new InvestmentId(UUID.randomUUID()),
                new InvestorId("INV-001"), new InvestorName("Sari"), new EmailAddress("sari@example.com"),
                new PhoneNumber("08123456789"), Money.zero(IDR),
                new InvestStart(LocalDate.of(2026, 1, 1)), new ProfitSharing(BigDecimal.ZERO), OPENED))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
