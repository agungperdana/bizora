package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.application.InvestmentService;
import com.adp.bizora.investment.application.InvestmentSummary;
import com.adp.bizora.investment.application.PortfolioSummary;
import com.adp.bizora.investment.domain.InvestmentId;
import com.adp.bizora.ui.HomeView;
import com.adp.bizora.ui.MainLayout;
import com.adp.bizora.ui.component.FluentIcon;
import com.adp.bizora.ui.component.ItemBrowser;
import com.adp.bizora.ui.component.ItemBrowser.Column;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Ui;
import com.adp.bizora.ui.component.Workspace;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.contextmenu.MenuItem;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.util.List;
import java.util.Optional;

/**
 * All investments, shown like files in a folder, each with its investor's name.
 */
@Route(value = "investments", layout = MainLayout.class)
@PageTitle("Investments · Bizora")
public class InvestmentsView extends Workspace {

    private final InvestmentService investments;
    private final MoneyFormat money;
    private final MenuItem withdrawItem;
    private PortfolioSummary portfolio;
    final ItemBrowser<InvestmentSummary> browser;
    final Button addMoney;
    final Button withdraw;
    final Button open;

    public InvestmentsView(InvestmentService investments, MoneyFormat money, InvestmentDialogs dialogs) {
        super(() -> Ui.folder(FluentIcon.INVESTMENTS), "Investments");
        this.investments = investments;
        this.money = money;
        setPath(new Crumb("Home", HomeView.class));

        browser = new ItemBrowser<>("investment", "investments",
                List.of(Column.text("Investor"), Column.text("Identity number"), Column.text("Phone"),
                        Column.number("Invested"), Column.number("Withdrawn"), Column.number("With you now")),
                InvestmentSummary::id,
                investment -> new ItemBrowser.Entry(() -> InvestmentParts.avatar(investment),
                        investment.investorName(), money.format(investment.balance()),
                        investment.currency().equals(money.defaultCurrency())
                                ? null : investment.currency().getCurrencyCode(),
                        List.of(investment.investorName(), investment.identityNumber(),
                                InvestmentParts.orDash(investment.phone()), money.format(investment.totalInvested()),
                                money.format(investment.totalWithdrawn()), money.format(investment.balance()))));
        browser.setOpenHandler(investment -> UI.getCurrent().navigate(InvestmentView.class, investment.id().toString()));
        Button first = new Button("New investment", event -> dialogs.newInvestment());
        first.addClassName("accent-button");
        browser.setEmptyState(Ui.emptyFolder("This folder is empty.",
                "Record the money people invest in your business, then keep track of what they add or take out.",
                first));

        addAction("New investment", FluentIcon.USER_PLUS, "honey", dialogs::newInvestment);
        addTool(browser.createViewSwitch());
        setSearch(browser.createSearchField("Search Investments"));
        bindSelection(browser, InvestmentSummary::investorName);
        open = addSelectionAction("Open", FluentIcon.OPEN, "plum", () -> browser.selected().ifPresent(browser::open));
        addMoney = addSelectionAction("Add money", FluentIcon.MONEY_IN, "sage",
                () -> dialogs.addMoney(selectedId(), this::refresh));
        withdraw = addSelectionAction("Withdraw", FluentIcon.MONEY_OUT, "peach",
                () -> dialogs.withdraw(selectedId(), this::refresh));

        browser.addContextAction("Open", FluentIcon.OPEN, () -> browser.selected().ifPresent(browser::open));
        browser.addContextAction("Add money", FluentIcon.MONEY_IN, () -> dialogs.addMoney(selectedId(), this::refresh));
        withdrawItem = browser.addContextAction("Withdraw", FluentIcon.MONEY_OUT,
                () -> dialogs.withdraw(selectedId(), this::refresh));
        browser.addContextAction("New investment", FluentIcon.USER_PLUS, dialogs::newInvestment);

        browser.addSelectionListener(this::onSelectionChanged);
        content().add(browser);
        setSubtitle(browser.statusLabel());
        refresh();
    }

    @Override
    public void refresh() {
        portfolio = investments.portfolio();
        browser.setItems(investments.investments());
    }

    private void onSelectionChanged(Optional<InvestmentSummary> selection) {
        open.setEnabled(selection.isPresent());
        boolean nothingToWithdraw = selection.map(investment -> !investment.balance().isPositive()).orElse(false);
        withdraw.setEnabled(!nothingToWithdraw);
        withdraw.setTooltipText(nothingToWithdraw ? "Nothing to withdraw" : null);
        withdrawItem.setEnabled(!nothingToWithdraw);
        setDetails(selection.map(investment -> InvestmentParts.investmentDetails(investment, money))
                .orElseGet(() -> InvestmentParts.portfolioDetails(portfolio, money)));
    }

    private InvestmentId selectedId() {
        return browser.selected().map(InvestmentSummary::id).orElse(null);
    }
}
