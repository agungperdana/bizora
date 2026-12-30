package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.domain.Investment;
import com.adp.bizora.investment.application.InvestmentService;
import com.adp.bizora.security.domain.Permission;
import com.adp.bizora.ui.signin.SignedInUser;
import jakarta.annotation.security.RolesAllowed;
import com.adp.bizora.ui.HomeView;
import com.adp.bizora.ui.MainLayout;
import com.adp.bizora.ui.component.FluentIcon;
import com.adp.bizora.ui.component.ItemBrowser;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Ui;
import com.adp.bizora.ui.component.Workspace;
import com.adp.bizora.ui.investment.InvestmentParts.Activity;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.Route;

import java.util.List;
import java.util.UUID;

@Route(value = "investment", layout = MainLayout.class)
@RolesAllowed("INVESTMENT_VIEW_ALL")
public class InvestmentView extends Workspace implements HasUrlParameter<String>, HasDynamicTitle {
    private final InvestmentService service;
    private final MoneyFormat money;
    private final ItemBrowser<Activity> history;
    private final Button addMoney;
    private final Button withdraw;
    private final Button close;
    private final Button reopen;
    private final Button remove;
    private final Button accounts;
    private final Button recordProfit;
    private UUID investmentId;
    private String title = "Investment · Bizora";

    public InvestmentView(InvestmentService service, MoneyFormat money, InvestmentDialogs dialogs,
                          SignedInUser user) {
        super(FluentIcon.USER::create, "Investment");
        this.service = service;
        this.money = money;
        setPath(new Crumb("Home", HomeView.class), new Crumb("Investments", InvestmentsView.class));
        addMoney = addAction("Add money", FluentIcon.MONEY_IN, "sage",
                () -> dialogs.money(false, investmentId, this::refresh));
        withdraw = addAction("Withdraw", FluentIcon.MONEY_OUT, "peach",
                () -> dialogs.money(true, investmentId, this::refresh));
        close = addAction("Close investment", FluentIcon.DISMISS, "peach",
                () -> dialogs.closeInvestment(investmentId, this::refresh));
        reopen = addAction("Reopen", FluentIcon.OPEN, "sage",
                () -> dialogs.reopenInvestment(investmentId, this::refresh));
        remove = addAction("Remove", FluentIcon.DISMISS, "peach",
                () -> dialogs.removeInvestment(investmentId,
                        () -> UI.getCurrent().navigate(InvestmentsView.class)));
        reopen.setVisible(user.may(Permission.INVESTMENT_UPDATE));
        remove.setVisible(user.may(Permission.INVESTMENT_REMOVE));
        accounts = addAction("User accounts", FluentIcon.USER, "plum",
                () -> dialogs.accounts(investmentId, this::refresh));
        Button profit = addAction("Record profit", FluentIcon.MONEY_IN, "honey",
                () -> dialogs.profit(investmentId, this::refresh));
        profit.setVisible(user.may(Permission.INVESTMENT_RECORD_PROFIT));
        this.recordProfit = profit;
        addMoney.setVisible(user.may(Permission.INVESTMENT_ADD_MONEY));
        withdraw.setVisible(user.may(Permission.INVESTMENT_WITHDRAW));
        close.setVisible(user.may(Permission.INVESTMENT_CLOSE));
        accounts.setVisible(user.may(Permission.INVESTMENT_MANAGE_ACCOUNTS));
        history = InvestmentParts.historyList(money);
        setSearch(history.createSearchField("Search history"));
        content().add(history);
        setSubtitle(history.statusLabel());
    }

    @Override
    public void setParameter(BeforeEvent event, String parameter) {
        try {
            investmentId = UUID.fromString(parameter);
        } catch (IllegalArgumentException e) {
            investmentId = null;
        }
        refresh();
    }

    @Override
    public String getPageTitle() {
        return title;
    }

    @Override
    public void refresh() {
        Investment found = investmentId == null ? null : service.investment(investmentId).orElse(null);
        boolean available = found != null;
        boolean open = available && !found.isClosed();
        addMoney.setEnabled(open);
        withdraw.setEnabled(open);
        close.setEnabled(open);
        recordProfit.setEnabled(open);
        reopen.setEnabled(available && !open);
        remove.setEnabled(available && !open);
        accounts.setEnabled(available);
        if (!available) {
            title = "Investment not found · Bizora";
            setTitle("Investment not found");
            setDetails();
            history.setEmptyState(Ui.emptyFolder("We couldn't find this investment.", "The link may be incorrect.", null));
            history.setItems(List.of());
            return;
        }
        title = found.investorName().value() + " · Bizora";
        setTitle(found.investorName().value());
        setIcon(() -> InvestmentParts.avatar(found));
        history.setItems(InvestmentParts.history(found));
        setDetails(InvestmentParts.investmentDetails(found, money));
    }
}
