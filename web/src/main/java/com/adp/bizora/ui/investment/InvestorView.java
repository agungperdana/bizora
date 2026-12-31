package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.application.InvestmentService;
import com.adp.bizora.investment.application.InvestmentRequestService;
import com.adp.bizora.investment.domain.Investment;
import com.adp.bizora.investment.domain.InvestmentRequest;
import com.adp.bizora.ui.component.ItemBrowser.Column;
import com.adp.bizora.ui.HomeView;
import com.adp.bizora.ui.MainLayout;
import com.adp.bizora.ui.component.FluentIcon;
import com.adp.bizora.ui.component.ItemBrowser;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Ui;
import com.adp.bizora.ui.component.Workspace;
import com.adp.bizora.ui.investment.InvestmentParts.Activity;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;

import java.util.ArrayList;
import java.util.List;

/** The signed-in investor's own investments: their history and user accounts. */
@Route(value = "investor", layout = MainLayout.class)
@PageTitle("Investor · Bizora")
@RolesAllowed("INVESTOR")
public class InvestorView extends Workspace {
    private final InvestmentService service;
    private final MoneyFormat money;
    private final ComboBox<Investment> chooser = new ComboBox<>("Investment");
    private final ItemBrowser<Activity> history;
    private final Button accounts;
    private final InvestmentRequestService requestService;
    private final ItemBrowser<InvestmentRequest> requests;
    private final List<Button> requestActions;

    public InvestorView(InvestmentService service, InvestmentRequestService requestService, MoneyFormat money,
                        InvestmentDialogs dialogs) {
        super(FluentIcon.USER::create, "Investor");
        this.service = service;
        this.money = money;
        setPath(new Crumb("Home", HomeView.class));
        accounts = addAction("User accounts", FluentIcon.USER, "plum",
                () -> dialogs.myAccounts(chooser.getValue().investmentId().value(), this::refresh));
        this.requestService = requestService;
        requestActions = List.of(
                addAction("Request add money", FluentIcon.MONEY_IN, "sage",
                        () -> dialogs.request(chooser.getValue(), InvestmentRequest.Type.ADD_MONEY, this::refresh)),
                addAction("Request withdraw", FluentIcon.MONEY_OUT, "peach",
                        () -> dialogs.request(chooser.getValue(), InvestmentRequest.Type.WITHDRAW, this::refresh)),
                addAction("Request closing", FluentIcon.DISMISS, "peach",
                        () -> dialogs.request(chooser.getValue(), InvestmentRequest.Type.CLOSE, this::refresh)));
        requests = new ItemBrowser<>("request", "requests", List.of(Column.text("Request")),
                InvestmentRequest::id,
                request -> new ItemBrowser.Entry(() -> RequestParts.icon(request), RequestParts.name(request),
                        (request.amount() == null ? "" : RequestParts.amount(request, money) + " · ")
                                + RequestParts.date(request, money),
                        RequestParts.badge(request), List.of(RequestParts.name(request))));
        requests.useOnly(ItemBrowser.Mode.SMALL_ICONS);
        requests.groupBy(RequestParts.GROUPS, RequestParts::badge);
        requests.addSelectionListener(selection -> showDetails(chooser.getValue()));
        requests.setEmptyState(Ui.text("details-hint", "You haven't sent any requests."));
        chooser.setItemLabelGenerator(item -> item.investorName().value() + " · " + item.investorId().value());
        chooser.addValueChangeListener(event -> show(event.getValue()));
        history = InvestmentParts.historyList(money);
        setSearch(history.createSearchField("Search history"));
        content().add(chooser, Ui.text("details-hint", "My requests"), requests,
                Ui.text("details-hint", "History"), history);
        setSubtitle(history.statusLabel());
        refresh();
    }

    @Override
    public void refresh() {
        Investment selected = chooser.getValue();
        List<Investment> mine = service.myInvestments();
        chooser.setItems(mine);
        chooser.setVisible(mine.size() > 1);
        Investment next = mine.stream()
                .filter(item -> selected != null && item.investmentId().equals(selected.investmentId()))
                .findFirst().orElse(mine.isEmpty() ? null : mine.getFirst());
        chooser.setValue(next);
        show(next);
    }

    private void show(Investment investment) {
        accounts.setEnabled(investment != null);
        requestActions.forEach(button -> button.setEnabled(investment != null && !investment.isClosed()));
        requests.setItems(investment == null ? List.of()
                : requestService.myRequests(investment.investmentId().value()));
        if (investment == null) {
            history.setEmptyState(Ui.emptyFolder("No investment is linked to your account.", "", null));
            history.setItems(List.of());
            setDetails();
            return;
        }
        history.setItems(InvestmentParts.history(investment));
        showDetails(investment);
    }

    /** The selected request, if any, above the investment's details. */
    private void showDetails(Investment investment) {
        if (investment == null) {
            return;
        }
        List<Component> parts = new ArrayList<>();
        requests.selected().ifPresent(request -> parts.add(RequestParts.properties(request, money)));
        parts.addAll(List.of(InvestmentParts.investmentDetails(investment, money)));
        setDetails(parts.toArray(Component[]::new));
    }
}
