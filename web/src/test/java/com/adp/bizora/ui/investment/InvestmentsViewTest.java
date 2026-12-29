package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.application.InvestmentService;
import com.adp.bizora.investment.application.InvestmentSummary;
import com.adp.bizora.investment.application.PortfolioSummary;
import com.adp.bizora.ui.component.MoneyFormat;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InvestmentsViewTest {

    private static final InvestmentSummary SARI = TestInvestments.investment("Sari", "1500000", "500000");
    private static final InvestmentSummary BUDI = TestInvestments.investment("Budi", "200000", "200000");

    private final InvestmentService service = mock(InvestmentService.class);
    private final InvestmentDialogs dialogs = mock(InvestmentDialogs.class);

    private InvestmentsView view() {
        when(service.investments()).thenReturn(List.of(SARI, BUDI));
        when(service.portfolio()).thenReturn(new PortfolioSummary(2, List.of()));
        return new InvestmentsView(service, new MoneyFormat("IDR", "Rp", "id-ID", 0), dialogs);
    }

    @Test
    void selectionBarCommandsUseTheSelectedInvestment() {
        InvestmentsView view = view();
        assertThat(view.open.isEnabled()).isFalse();

        view.browser.select(SARI);
        assertThat(view.open.isEnabled()).isTrue();
        view.addMoney.click();
        view.withdraw.click();

        verify(dialogs).addMoney(eq(SARI.id()), any());
        verify(dialogs).withdraw(eq(SARI.id()), any());
    }

    @Test
    void cannotWithdrawFromAnInvestmentWithNothingLeft() {
        InvestmentsView view = view();

        view.browser.select(BUDI);

        assertThat(view.withdraw.isEnabled()).isFalse();
    }
}
