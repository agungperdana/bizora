package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.InvestmentService;
import com.adp.bizora.investment.TransactionType;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Notifications;
import com.vaadin.flow.component.UI;
import org.springframework.stereotype.Component;

/**
 * Opens the investment dialogs: adding an investor, adding money, and withdrawing money.
 */
@Component
public class InvestmentDialogs {

    private final InvestmentService service;
    private final MoneyFormat money;

    public InvestmentDialogs(InvestmentService service, MoneyFormat money) {
        this.service = service;
        this.money = money;
    }

    /** Adds an investor, then shows their page so their money can be added. */
    public void addInvestor() {
        new InvestorDialog(service, added -> UI.getCurrent().navigate(InvestorView.class, added.id())).open();
    }

    /**
     * Records money an investor puts in.
     *
     * @param investorId the investor to preselect, or {@code null} to let the user choose
     */
    public void addMoney(Long investorId, Runnable onSaved) {
        openMoneyDialog(TransactionType.DEPOSIT, investorId, onSaved);
    }

    /**
     * Records money an investor takes out.
     *
     * @param investorId the investor to preselect, or {@code null} to let the user choose
     */
    public void withdraw(Long investorId, Runnable onSaved) {
        openMoneyDialog(TransactionType.WITHDRAWAL, investorId, onSaved);
    }

    private void openMoneyDialog(TransactionType type, Long investorId, Runnable onSaved) {
        if (investorId == null && service.portfolio().investorCount() == 0) {
            Notifications.info("Let's add an investor first. Then you can record their money.");
            addInvestor();
            return;
        }
        new MoneyDialog(service, money, type, investorId, onSaved).open();
    }
}
