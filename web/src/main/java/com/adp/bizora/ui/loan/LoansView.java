package com.adp.bizora.ui.loan;

import com.adp.bizora.loan.application.LoanService;
import com.adp.bizora.loan.domain.Loan;
import com.adp.bizora.shared.money.Money;
import com.adp.bizora.security.domain.Permission;
import com.adp.bizora.ui.HomeView;
import com.adp.bizora.ui.MainLayout;
import com.adp.bizora.ui.component.FluentIcon;
import com.adp.bizora.ui.component.ColorIcon;
import com.adp.bizora.ui.component.ItemBrowser;
import com.adp.bizora.ui.component.ItemBrowser.Column;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Ui;
import com.adp.bizora.ui.component.Workspace;
import com.adp.bizora.ui.signin.SignedInUser;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.contextmenu.MenuItem;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;

import java.util.List;
import java.util.Comparator;
import java.util.Currency;

@Route(value = "loans", layout = MainLayout.class)
@PageTitle("Loans · Bizora")
@RolesAllowed("LOAN_VIEW")
public class LoansView extends Workspace {
    private final LoanService service;
    private final MoneyFormat money;
    final ItemBrowser<Loan> browser;
    private final Div totals = Ui.div("drives loan-totals");
    private List<Loan> loans = List.of();

    public LoansView(LoanService service, MoneyFormat money, LoanDialogs dialogs, SignedInUser user) {
        super(() -> Ui.folder(FluentIcon.MONEY_OUT), "Loans");
        this.service = service;
        this.money = money;
        setPath(new Crumb("Home", HomeView.class));
        browser = new ItemBrowser<>("loan", "loans",
                List.of(Column.text("Lender"), Column.number("Principal"), Column.number("Outstanding"),
                        Column.text("Borrowed on"), Column.text("Due date"), Column.text("Status")),
                loan -> loan.loanId().value(),
                loan -> new ItemBrowser.Entry(() -> FluentIcon.MONEY_OUT.create(), loan.lenderName().value(),
                        money.formatExact(loan.outstandingBalance()), Ui.translate(LoanParts.status(loan)),
                        List.of(loan.lenderName().value(), money.formatExact(loan.amount()),
                                money.formatExact(loan.outstandingBalance()), money.date(loan.borrowedOn()),
                                money.date(LoanParts.finalDueDate(loan)), Ui.translate(LoanParts.status(loan)))));
        browser.setOpenHandler(loan -> dialogs.details(loan.loanId().value()));
        boolean mayCreate = user.may(Permission.LOAN_CREATE);
        boolean mayPay = user.may(Permission.LOAN_RECORD_PAYMENT);
        Button first = new Button(Ui.translate("New loan"), event -> dialogs.newLoan(this::refresh));
        first.addClassName("accent-button");
        first.setVisible(mayCreate);
        browser.setEmptyState(Ui.emptyFolder("This folder is empty.",
                mayCreate ? "Record your first company loan." : "", first));
        Button create = addAction("New loan", FluentIcon.MONEY_IN, "honey", () -> dialogs.newLoan(this::refresh));
        create.addClassName("accent-button");
        create.setVisible(mayCreate);
        addTool(browser.createViewSwitch());
        setSearch(browser.createSearchField("Search loans"));
        bindSelection(browser, loan -> loan.lenderName().value());
        addSelectionAction("Open", FluentIcon.OPEN, "plum", () -> browser.selected().ifPresent(browser::open));
        browser.addContextAction("Open", FluentIcon.OPEN, () -> browser.selected().ifPresent(browser::open));
        Button pay = addSelectionAction("Record payment", FluentIcon.MONEY_OUT, "sage",
                () -> browser.selected().ifPresent(loan -> dialogs.payment(loan.loanId().value(), this::refresh)));
        pay.setVisible(mayPay);
        MenuItem contextPay = browser.addContextAction("Record payment", FluentIcon.MONEY_OUT,
                () -> browser.selected().ifPresent(loan -> dialogs.payment(loan.loanId().value(), this::refresh)));
        contextPay.setVisible(mayPay);
        browser.addSelectionListener(selection -> {
            boolean active = selection.map(loan -> !loan.isPaidOff()).orElse(false);
            pay.setEnabled(active);
            contextPay.setEnabled(active);
            setDetails(selection.map(loan -> LoanParts.details(loan, money))
                    .orElseGet(() -> LoanParts.summary(loans, money)));
        });
        totals.getElement().setAttribute("role", "region");
        totals.getElement().setAttribute("aria-label", Ui.translate("Loan totals"));
        totals.getElement().setAttribute("aria-live", "polite");
        content().add(totals, Ui.infoBar("Company loans",
                "Track debts your company owes. Recording a payment does not transfer funds.", null), browser);
        setSubtitle(browser.statusLabel());
        refresh();
    }

    @Override
    public void refresh() {
        loans = service.loans();
        renderTotals();
        browser.setItems(loans);
        setDetails(browser.selected().map(loan -> LoanParts.details(loan, money))
                .orElseGet(() -> LoanParts.summary(loans, money)));
    }

    private void renderTotals() {
        totals.removeAll();
        List<Currency> currencies = loans.isEmpty()
                ? List.of(Currency.getInstance(money.defaultCurrency().getCurrencyCode()))
                : loans.stream().map(loan -> loan.amount().currency()).distinct()
                        .sorted(Comparator.comparing(Currency::getCurrencyCode)).toList();
        for (Currency currency : currencies) {
            List<Loan> inCurrency = loans.stream().filter(loan -> loan.amount().currency().equals(currency)).toList();
            Money principal = inCurrency.stream().map(Loan::amount).reduce(Money.zero(currency), Money::add);
            Money payable = inCurrency.stream().map(Loan::scheduledTotal).reduce(Money.zero(currency), Money::add);
            Money outstanding = inCurrency.stream().map(Loan::outstandingBalance)
                    .reduce(Money.zero(currency), Money::add);
            totals.add(
                    Ui.drive(ColorIcon.DEPOSIT.create(), Ui.translate("Total principal · {0}",
                            currency.getCurrencyCode()), money.formatExact(principal),
                            Ui.translate("Original amounts borrowed"), -1),
                    Ui.drive(ColorIcon.RECEIPT.create(), Ui.translate("Total loan · {0}",
                            currency.getCurrencyCode()), money.formatExact(payable),
                            Ui.translate("Principal plus planned interest"), -1),
                    Ui.drive(ColorIcon.WITHDRAWAL.create(), Ui.translate("Total outstanding · {0}",
                            currency.getCurrencyCode()), money.formatExact(outstanding),
                            Ui.translate("Remaining after recorded payments"), -1));
        }
    }
}
