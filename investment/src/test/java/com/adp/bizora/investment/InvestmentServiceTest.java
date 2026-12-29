package com.adp.bizora.investment;

import com.adp.bizora.investment.InvestmentException.Field;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
class InvestmentServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 29);

    @Autowired
    private InvestorRepository investorRepository;

    @Autowired
    private InvestmentTransactionRepository transactionRepository;

    private InvestmentService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(TODAY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        service = new InvestmentService(investorRepository, transactionRepository, clock);
    }

    @Test
    void tracksMoneyInvestedAndWithdrawnPerInvestorAndOverall() {
        long sari = service.addInvestor(new NewInvestor("  Sari  ", "0812", "", null)).id();
        long budi = service.addInvestor(new NewInvestor("budi", null, null, null)).id();

        service.addMoney(sari, new BigDecimal("10000000"), TODAY.minusDays(3), "Opening capital");
        service.addMoney(sari, new BigDecimal("5000000"), TODAY.minusDays(1), null);
        service.withdraw(sari, new BigDecimal("2500000"), TODAY, "Partial return");
        service.addMoney(budi, new BigDecimal("1000000"), TODAY.minusDays(2), null);

        InvestorSummary summary = service.investor(sari).orElseThrow();
        assertThat(summary.name()).isEqualTo("Sari");
        assertThat(summary.email()).isNull();
        assertThat(summary.totalInvested()).isEqualByComparingTo("15000000");
        assertThat(summary.totalWithdrawn()).isEqualByComparingTo("2500000");
        assertThat(summary.balance()).isEqualByComparingTo("12500000");
        assertThat(summary.lastActivity()).isEqualTo(TODAY);

        assertThat(service.investors()).extracting(InvestorSummary::name).containsExactly("budi", "Sari");
        assertThat(service.investors().get(1).balance()).isEqualByComparingTo("12500000");

        PortfolioSummary portfolio = service.portfolio();
        assertThat(portfolio.investorCount()).isEqualTo(2);
        assertThat(portfolio.totalInvested()).isEqualByComparingTo("16000000");
        assertThat(portfolio.balance()).isEqualByComparingTo("13500000");

        List<TransactionRecord> history = service.transactions(sari);
        assertThat(history).extracting(TransactionRecord::type).containsExactly(
                TransactionType.WITHDRAWAL, TransactionType.DEPOSIT, TransactionType.DEPOSIT);
        assertThat(service.recentTransactions(2)).extracting(TransactionRecord::investorName)
                .containsExactly("Sari", "Sari");
    }

    @Test
    void refusesToWithdrawMoreThanTheInvestorHas() {
        long investor = service.addInvestor(new NewInvestor("Sari", null, null, null)).id();
        service.addMoney(investor, new BigDecimal("1000000"), TODAY, null);

        assertThatThrownBy(() -> service.withdraw(investor, new BigDecimal("1000000.01"), TODAY, null))
                .isInstanceOfSatisfying(InsufficientBalanceException.class,
                        e -> assertThat(e.available()).isEqualByComparingTo("1000000"));

        service.withdraw(investor, new BigDecimal("1000000"), TODAY, null);
        assertThat(service.investor(investor).orElseThrow().balance()).isZero();
        assertThatThrownBy(() -> service.withdraw(investor, BigDecimal.ONE, TODAY, null))
                .isInstanceOf(InsufficientBalanceException.class);
        assertThat(service.transactions(investor)).hasSize(2);
    }

    @Test
    void rejectsInvalidInput() {
        long investor = service.addInvestor(new NewInvestor("Sari", null, null, null)).id();

        assertField(() -> service.addInvestor(new NewInvestor("  ", null, null, null)), Field.NAME);
        assertField(() -> service.addInvestor(new NewInvestor("Budi", null, "not-an-email", null)), Field.EMAIL);
        assertField(() -> service.addMoney(investor, BigDecimal.ZERO, TODAY, null), Field.AMOUNT);
        assertField(() -> service.addMoney(investor, new BigDecimal("1.005"), TODAY, null), Field.AMOUNT);
        assertField(() -> service.addMoney(investor, BigDecimal.TEN, TODAY.plusDays(1), null), Field.DATE);
        assertField(() -> service.addMoney(investor, BigDecimal.TEN, null, null), Field.DATE);
        assertField(() -> service.addMoney(999_999L, BigDecimal.TEN, TODAY, null), Field.INVESTOR);
        assertThat(service.transactions(investor)).isEmpty();
    }

    private static void assertField(Runnable action, Field field) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(InvestmentException.class,
                e -> assertThat(e.field()).isEqualTo(field));
    }
}
