package com.adp.bizora.investment.application;

import com.adp.bizora.investment.domain.InvestmentId;
import com.adp.bizora.investment.domain.InvestmentRepository;
import com.adp.bizora.investment.domain.Money;
import com.adp.bizora.investment.domain.PhoneType;
import com.adp.bizora.investment.application.PortfolioSummary.CurrencyTotals;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;

import javax.money.Monetary;
import javax.money.MonetaryAmount;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=validate",
        includeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = InvestmentRepository.class))
class InvestmentServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 29);

    @Autowired
    private InvestmentRepository repository;

    @Autowired
    private EntityManager entityManager;

    private InvestmentService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(TODAY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        service = new InvestmentService(repository, "ID", clock);
    }

    private static MonetaryAmount money(String amount, String currency) {
        return Money.of(new BigDecimal(amount), Monetary.getCurrency(currency));
    }

    @Test
    void storesInvestmentsAndTheirMoneyWithStandardJpa() {
        InvestmentId sari = service.open(new OpenInvestment("3174012345670001", "Sari", "sari@example.com",
                "0812 3456 7890", money("10000000", "IDR"), TODAY.minusDays(3))).id();
        InvestmentId budi = service.open(new OpenInvestment("A1234567", "budi", null, "",
                money("2500", "USD"), TODAY.minusDays(2))).id();
        service.topUp(sari, money("5000000", "IDR"), TODAY.minusDays(1), "Second round");
        service.withdraw(sari, money("2500000", "IDR"), TODAY, null);
        entityManager.flush();
        entityManager.clear();

        InvestmentSummary summary = service.investment(sari).orElseThrow();
        assertThat(summary.investorName()).isEqualTo("Sari");
        assertThat(summary.phone()).isEqualTo("+62 812-3456-7890");
        assertThat(summary.phoneType()).isEqualTo(PhoneType.MOBILE);
        assertThat(summary.initialAmount()).isEqualTo(money("10000000", "IDR"));
        assertThat(summary.balance()).isEqualTo(money("12500000", "IDR"));
        assertThat(summary.lastActivity()).isEqualTo(TODAY);
        assertThat(service.investment(budi).orElseThrow().phone()).isNull();

        assertThat(service.investments()).extracting(InvestmentSummary::investorName).containsExactly("budi", "Sari");
        assertThat(service.history(sari)).extracting(Activity::type).containsExactly(
                Activity.Type.WITHDRAWAL, Activity.Type.TOP_UP, Activity.Type.OPENED);
        assertThat(service.recentActivity(2)).extracting(Activity::investorName).containsExactly("Sari", "Sari");

        PortfolioSummary portfolio = service.portfolio();
        assertThat(portfolio.investmentCount()).isEqualTo(2);
        assertThat(portfolio.totals()).extracting(total -> total.currency().getCurrencyCode())
                .containsExactlyInAnyOrder("IDR", "USD");
        CurrencyTotals rupiah = portfolio.totalsIn(Monetary.getCurrency("IDR")).orElseThrow();
        assertThat(rupiah.invested()).isEqualTo(money("15000000", "IDR"));
        assertThat(rupiah.balance()).isEqualTo(money("12500000", "IDR"));
        assertThat(service.history(InvestmentId.generate())).isEqualTo(List.of());
    }
}
