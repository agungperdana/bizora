package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.InvestmentService;
import com.adp.bizora.investment.InvestorSummary;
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

/**
 * One investor: their history of money in and out, with their details in the details pane.
 */
@Route(value = "investors", layout = MainLayout.class)
public class InvestorView extends Workspace implements HasUrlParameter<Long>, HasDynamicTitle {

    private final InvestmentService investments;
    private final MoneyFormat money;
    private final InvestmentDialogs dialogs;
    private final ItemBrowser<HistoryRow> history;
    private final Button addMoney;
    private final Button withdraw;
    private long investorId;
    private String title = "Investor · Bizora";

    public InvestorView(InvestmentService investments, MoneyFormat money, InvestmentDialogs dialogs) {
        super(FluentIcon.USER::create, "Investor");
        this.investments = investments;
        this.money = money;
        this.dialogs = dialogs;
        setPath(new Crumb("Home", HomeView.class), new Crumb("Investments", InvestmentsView.class));
        addMoney = addAction("Add money", FluentIcon.MONEY_IN, "sage", () -> dialogs.addMoney(investorId, this::refresh));
        withdraw = addAction("Withdraw", FluentIcon.MONEY_OUT, "peach", () -> dialogs.withdraw(investorId, this::refresh));
        history = InvestmentParts.historyList(money);
        history.addContextAction("Add money", FluentIcon.MONEY_IN, () -> dialogs.addMoney(investorId, this::refresh));
        history.addContextAction("Withdraw", FluentIcon.MONEY_OUT, () -> dialogs.withdraw(investorId, this::refresh));
        setSearch(history.createSearchField("Search history"));
        content().add(history);
        addMoney.addClassName("accent-button");
        setSubtitle(history.statusLabel());
    }

    @Override
    public void setParameter(BeforeEvent event, Long parameter) {
        investorId = parameter;
        refresh();
    }

    @Override
    public String getPageTitle() {
        return title;
    }

    @Override
    public void refresh() {
        InvestorSummary investor = investments.investor(investorId).orElse(null);
        if (investor == null) {
            title = "Investor not found · Bizora";
            setTitle("Investor not found");
            addMoney.setEnabled(false);
            withdraw.setEnabled(false);
            history.setEmptyState(Ui.emptyFolder("We couldn't find this investor.",
                    "They may have been removed, or the link is incorrect.", null));
            history.setItems(List.of());
            return;
        }
        title = investor.name() + " · Bizora";
        setTitle(investor.name());
        setIcon(() -> Ui.avatar(investor.name(), investor.id()));
        boolean canWithdraw = investor.balance().signum() > 0;
        withdraw.setEnabled(canWithdraw);
        withdraw.setTooltipText(canWithdraw ? null : "Nothing to withdraw yet");

        Button first = new Button("Add money", event -> dialogs.addMoney(investor.id(), this::refresh));
        first.addClassName("accent-button");
        history.setEmptyState(Ui.emptyFolder("No money recorded yet.",
                "When " + investor.name() + " invests, add it here to start tracking.", first));
        history.setItems(InvestmentParts.withBalances(investments.transactions(investor.id())));
        setDetails(InvestmentParts.investorDetails(investor, money));
    }
}
