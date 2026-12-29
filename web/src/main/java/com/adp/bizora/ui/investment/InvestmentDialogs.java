package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.application.InvestmentService;
import com.adp.bizora.investment.domain.InvestmentId;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Notifications;
import com.vaadin.flow.component.UI;
import org.springframework.stereotype.Component;

/**
 * Opens the investment dialogs: a new investment, adding money, and withdrawing money.
 */
@Component
public class InvestmentDialogs {

    private final InvestmentService service;
    private final MoneyFormat money;

    public InvestmentDialogs(InvestmentService service, MoneyFormat money) {
        this.service = service;
        this.money = money;
    }

    /** Records a new investment, then shows its page. */
    public void newInvestment() {
        new NewInvestmentDialog(service, money,
                opened -> UI.getCurrent().navigate(InvestmentView.class, opened.id().toString())).open();
    }

    /**
     * Records more money an investor puts in.
     *
     * @param investmentId the investment to preselect, or {@code null} to let the user choose
     */
    public void addMoney(InvestmentId investmentId, Runnable onSaved) {
        openMoneyDialog(false, investmentId, onSaved);
    }

    /**
     * Records money an investor takes out.
     *
     * @param investmentId the investment to preselect, or {@code null} to let the user choose
     */
    public void withdraw(InvestmentId investmentId, Runnable onSaved) {
        openMoneyDialog(true, investmentId, onSaved);
    }

    private void openMoneyDialog(boolean withdrawal, InvestmentId investmentId, Runnable onSaved) {
        if (investmentId == null && service.portfolio().investmentCount() == 0) {
            Notifications.info("Let's record an investment first. Then you can add or withdraw money.");
            newInvestment();
            return;
        }
        new MoneyDialog(service, money, withdrawal, investmentId, onSaved).open();
    }
}
