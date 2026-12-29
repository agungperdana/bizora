package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.InvestmentService;
import com.adp.bizora.investment.InvestorSummary;
import com.adp.bizora.investment.PortfolioSummary;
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
 * Everyone who invests in the business, shown like files in a folder.
 */
@Route(value = "investments", layout = MainLayout.class)
@PageTitle("Investments · Bizora")
public class InvestmentsView extends Workspace {

    private final InvestmentService investments;
    private final MoneyFormat money;
    private final MenuItem withdrawItem;
    private PortfolioSummary portfolio;
    final ItemBrowser<InvestorSummary> browser;
    final Button addMoney;
    final Button withdraw;
    final Button open;

    public InvestmentsView(InvestmentService investments, MoneyFormat money, InvestmentDialogs dialogs) {
        super(() -> Ui.folder(FluentIcon.INVESTMENTS), "Investments");
        this.investments = investments;
        this.money = money;
        setPath(new Crumb("Home", HomeView.class));

        browser = new ItemBrowser<>("investor", "investors",
                List.of(Column.text("Name"), Column.text("Phone"), Column.text("Email"),
                        Column.number("Invested"), Column.number("Withdrawn"), Column.number("With you now")),
                InvestorSummary::id,
                investor -> new ItemBrowser.Entry(() -> Ui.avatar(investor.name(), investor.id()),
                        investor.name(), money.format(investor.balance()), null,
                        List.of(investor.name(), InvestmentParts.orDash(investor.phone()),
                                InvestmentParts.orDash(investor.email()), money.format(investor.totalInvested()),
                                money.format(investor.totalWithdrawn()), money.format(investor.balance()))));
        browser.setOpenHandler(investor -> UI.getCurrent().navigate(InvestorView.class, investor.id()));
        Button first = new Button("New investor", event -> dialogs.addInvestor());
        first.addClassName("accent-button");
        browser.setEmptyState(Ui.emptyFolder("This folder is empty.",
                "Add the people who invest in your business, then keep track of the money they put in or take out.",
                first));

        addAction("New investor", FluentIcon.USER_PLUS, "honey", dialogs::addInvestor);
        addTool(browser.createViewSwitch());
        setSearch(browser.createSearchField("Search Investments"));
        bindSelection(browser, InvestorSummary::name);
        open = addSelectionAction("Open", FluentIcon.OPEN, "plum", () -> browser.selected().ifPresent(browser::open));
        addMoney = addSelectionAction("Add money", FluentIcon.MONEY_IN, "sage",
                () -> dialogs.addMoney(selectedId(), this::refresh));
        withdraw = addSelectionAction("Withdraw", FluentIcon.MONEY_OUT, "peach",
                () -> dialogs.withdraw(selectedId(), this::refresh));

        browser.addContextAction("Open", FluentIcon.OPEN, () -> browser.selected().ifPresent(browser::open));
        browser.addContextAction("Add money", FluentIcon.MONEY_IN, () -> dialogs.addMoney(selectedId(), this::refresh));
        withdrawItem = browser.addContextAction("Withdraw", FluentIcon.MONEY_OUT,
                () -> dialogs.withdraw(selectedId(), this::refresh));
        browser.addContextAction("New investor", FluentIcon.USER_PLUS, dialogs::addInvestor);

        browser.addSelectionListener(this::onSelectionChanged);
        content().add(browser);
        setSubtitle(browser.statusLabel());
        refresh();
    }

    @Override
    public void refresh() {
        portfolio = investments.portfolio();
        browser.setItems(investments.investors());
    }

    private void onSelectionChanged(Optional<InvestorSummary> selection) {
        open.setEnabled(selection.isPresent());
        boolean nothingToWithdraw = selection.map(investor -> investor.balance().signum() <= 0).orElse(false);
        withdraw.setEnabled(!nothingToWithdraw);
        withdraw.setTooltipText(nothingToWithdraw ? "Nothing to withdraw yet" : null);
        withdrawItem.setEnabled(!nothingToWithdraw);
        setDetails(selection.map(investor -> InvestmentParts.investorDetails(investor, money))
                .orElseGet(() -> InvestmentParts.portfolioDetails(portfolio, money)));
    }

    private Long selectedId() {
        return browser.selected().map(InvestorSummary::id).orElse(null);
    }
}
