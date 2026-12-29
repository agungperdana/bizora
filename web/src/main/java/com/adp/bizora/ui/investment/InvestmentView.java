package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.application.InvestmentService;
import com.adp.bizora.investment.application.InvestmentSummary;
import com.adp.bizora.investment.domain.InvestmentId;
import com.adp.bizora.ui.HomeView;
import com.adp.bizora.ui.MainLayout;
import com.adp.bizora.ui.component.FluentIcon;
import com.adp.bizora.ui.component.ItemBrowser;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Ui;
import com.adp.bizora.ui.component.Workspace;
import com.adp.bizora.ui.investment.InvestmentParts.HistoryRow;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.Route;

import java.util.List;
import java.util.Optional;

/**
 * One investment: its history of money in and out, with the investor's details in the details pane.
 */
@Route(value = "investment", layout = MainLayout.class)
public class InvestmentView extends Workspace implements HasUrlParameter<String>, HasDynamicTitle {

    private final InvestmentService investments;
    private final MoneyFormat money;
    private final InvestmentDialogs dialogs;
    private final ItemBrowser<HistoryRow> history;
    private final Button addMoney;
    private final Button withdraw;
    private InvestmentId investmentId;
    private String title = "Investment · Bizora";

    public InvestmentView(InvestmentService investments, MoneyFormat money, InvestmentDialogs dialogs) {
        super(FluentIcon.USER::create, "Investment");
        this.investments = investments;
        this.money = money;
        this.dialogs = dialogs;
        setPath(new Crumb("Home", HomeView.class), new Crumb("Investments", InvestmentsView.class));
        addMoney = addAction("Add money", FluentIcon.MONEY_IN, "sage", () -> dialogs.addMoney(investmentId, this::refresh));
        withdraw = addAction("Withdraw", FluentIcon.MONEY_OUT, "peach", () -> dialogs.withdraw(investmentId, this::refresh));
        history = InvestmentParts.historyList(money);
        history.addContextAction("Add money", FluentIcon.MONEY_IN, () -> dialogs.addMoney(investmentId, this::refresh));
        history.addContextAction("Withdraw", FluentIcon.MONEY_OUT, () -> dialogs.withdraw(investmentId, this::refresh));
        setSearch(history.createSearchField("Search history"));
        content().add(history);
        addMoney.addClassName("accent-button");
        setSubtitle(history.statusLabel());
    }

    @Override
    public void setParameter(BeforeEvent event, String parameter) {
        try {
            investmentId = InvestmentId.parse(parameter);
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
        Optional<InvestmentSummary> found = investmentId == null ? Optional.empty() : investments.investment(investmentId);
        if (found.isEmpty()) {
            title = "Investment not found · Bizora";
            setTitle("Investment not found");
            addMoney.setEnabled(false);
            withdraw.setEnabled(false);
            history.setEmptyState(Ui.emptyFolder("We couldn't find this investment.",
                    "The link may be incorrect.", null));
            history.setItems(List.of());
            return;
        }
        InvestmentSummary investment = found.get();
        title = investment.investorName() + " · Bizora";
        setTitle(investment.investorName());
        setIcon(() -> InvestmentParts.avatar(investment));
        boolean canWithdraw = investment.balance().isPositive();
        withdraw.setEnabled(canWithdraw);
        withdraw.setTooltipText(canWithdraw ? null : "Nothing to withdraw");
        history.setItems(InvestmentParts.withBalances(investments.history(investment.id())));
        setDetails(InvestmentParts.investmentDetails(investment, money));
    }
}
