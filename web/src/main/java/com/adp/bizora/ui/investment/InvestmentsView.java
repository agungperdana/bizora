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
import java.util.UUID;

@Route(value = "investments", layout = MainLayout.class)
@PageTitle("Investments · Bizora")
@RolesAllowed("INVESTMENT_VIEW_ALL")
public class InvestmentsView extends Workspace {
    private final InvestmentService service;
    private final MoneyFormat money;
    private final ItemBrowser<Investment> browser;
    private List<Investment> investments = List.of();

    public InvestmentsView(InvestmentService service, MoneyFormat money, InvestmentDialogs dialogs,
                           SignedInUser user) {
        super(() -> Ui.folder(FluentIcon.INVESTMENTS), "Investments");
        this.service = service;
        this.money = money;
        boolean mayCreate = user.may(Permission.INVESTMENT_CREATE);
        boolean mayAdd = user.may(Permission.INVESTMENT_ADD_MONEY);
        boolean mayWithdraw = user.may(Permission.INVESTMENT_WITHDRAW);
        boolean mayManageAccounts = user.may(Permission.INVESTMENT_MANAGE_ACCOUNTS);
        setPath(new Crumb("Home", HomeView.class));
        browser = new ItemBrowser<>("investment", "investments",
                List.of(Column.text("Investor"), Column.text("Investor ID"), Column.text("Status"),
                        Column.number("Invested"), Column.number("Withdrawn"), Column.number("With you now")),
                item -> item.investmentId().value(),
                item -> new ItemBrowser.Entry(() -> InvestmentParts.avatar(item), item.investorName().value(),
                        money.format(item.investAmount()), item.isClosed() ? "Closed" : null,
                        List.of(item.investorName().value(), item.investorId().value(),
                                item.isClosed() ? "Closed" : "Open",
                                money.format(InvestmentParts.total(item, true)),
                                money.format(InvestmentParts.total(item, false)), money.format(item.investAmount()))));
        browser.setOpenHandler(item -> UI.getCurrent().navigate(InvestmentView.class, item.investmentId().value().toString()));
        Button first = new Button(Ui.translate("New investment"), event -> dialogs.newInvestment(this::refresh));
        first.addClassName("accent-button");
        first.setVisible(mayCreate);
        browser.setEmptyState(Ui.emptyFolder("This folder is empty.",
                mayCreate ? "Record your first investment." : "", first));
        Button create = addAction("New investment", FluentIcon.USER_PLUS, "honey",
                () -> dialogs.newInvestment(this::refresh));
        create.addClassName("accent-button");
        create.setVisible(mayCreate);
        addTool(browser.createViewSwitch());
        setSearch(browser.createSearchField("Search Investments"));
        bindSelection(browser, item -> item.investorName().value());
        addSelectionAction("Open", FluentIcon.OPEN, "plum", () -> browser.selected().ifPresent(browser::open));
        Button add = addSelectionAction("Add money", FluentIcon.MONEY_IN, "sage",
                () -> dialogs.money(false, selectedId(), this::refresh));
        Button withdraw = addSelectionAction("Withdraw", FluentIcon.MONEY_OUT, "peach",
                () -> dialogs.money(true, selectedId(), this::refresh));
        addSelectionAction("User accounts", FluentIcon.USER, "plum",
                () -> dialogs.accounts(selectedId(), this::refresh)).setVisible(mayManageAccounts);
        add.setVisible(mayAdd);
        withdraw.setVisible(mayWithdraw);
        browser.addContextAction("Open", FluentIcon.OPEN, () -> browser.selected().ifPresent(browser::open));
        browser.addContextAction("User accounts", FluentIcon.USER,
                () -> dialogs.accounts(selectedId(), this::refresh)).setVisible(mayManageAccounts);
        MenuItem contextAdd = browser.addContextAction("Add money", FluentIcon.MONEY_IN,
                () -> dialogs.money(false, selectedId(), this::refresh));
        MenuItem contextWithdraw = browser.addContextAction("Withdraw", FluentIcon.MONEY_OUT,
                () -> dialogs.money(true, selectedId(), this::refresh));
        contextAdd.setVisible(mayAdd);
        contextWithdraw.setVisible(mayWithdraw);
        browser.addContextAction("New investment", FluentIcon.USER_PLUS, () -> dialogs.newInvestment(this::refresh))
                .setVisible(mayCreate);
        browser.addSelectionListener(selection -> {
            boolean open = selection.map(item -> !item.isClosed()).orElse(false);
            add.setEnabled(open);
            withdraw.setEnabled(open);
            contextAdd.setEnabled(open);
            contextWithdraw.setEnabled(open);
            setDetails(selection.map(item -> InvestmentParts.investmentDetails(item, money))
                    .orElseGet(() -> InvestmentParts.portfolioDetails(investments, money)));
        });
        content().add(browser);
        setSubtitle(browser.statusLabel());
        refresh();
    }

    @Override
    public void refresh() {
        investments = service.investments();
        browser.setItems(investments);
    }

    private UUID selectedId() {
        return browser.selected().map(item -> item.investmentId().value()).orElse(null);
    }
}
