package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.InvestmentService;
import com.adp.bizora.investment.InvestorSummary;
import com.adp.bizora.investment.PortfolioSummary;
import com.adp.bizora.ui.component.MoneyFormat;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InvestmentsViewTest {

    private static final InvestorSummary SARI = new InvestorSummary(1, "Sari", null, null, null,
            new BigDecimal("1500000"), new BigDecimal("500000"), LocalDate.now());
    private static final InvestorSummary BUDI = new InvestorSummary(2, "Budi", null, null, null,
            new BigDecimal("200000"), new BigDecimal("200000"), LocalDate.now());

    private final InvestmentService service = mock(InvestmentService.class);
    private final InvestmentDialogs dialogs = mock(InvestmentDialogs.class);

    private InvestmentsView view() {
        when(service.investors()).thenReturn(List.of(SARI, BUDI));
        when(service.portfolio()).thenReturn(new PortfolioSummary(2, new BigDecimal("1700000"), new BigDecimal("700000")));
        return new InvestmentsView(service, new MoneyFormat("Rp", "id-ID", 0), dialogs);
    }

    @Test
    void selectionBarCommandsUseTheSelectedInvestor() {
        InvestmentsView view = view();
        assertThat(view.open.isEnabled()).isFalse();

        view.browser.select(SARI);
        assertThat(view.open.isEnabled()).isTrue();
        view.addMoney.click();
        view.withdraw.click();

        verify(dialogs).addMoney(eq(1L), any());
        verify(dialogs).withdraw(eq(1L), any());
    }

    @Test
    void cannotWithdrawForAnInvestorWithNothingLeft() {
        InvestmentsView view = view();

        view.browser.select(BUDI);

        assertThat(view.withdraw.isEnabled()).isFalse();
    }
}
