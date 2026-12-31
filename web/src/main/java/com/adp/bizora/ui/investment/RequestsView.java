package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.application.InvestmentRequestService;
import com.adp.bizora.investment.application.InvestmentRequestService.Overview;
import com.adp.bizora.investment.domain.InvestmentRequest;
import com.adp.bizora.ui.HomeView;
import com.adp.bizora.ui.MainLayout;
import com.adp.bizora.ui.component.FluentIcon;
import com.adp.bizora.ui.component.ItemBrowser;
import com.adp.bizora.ui.component.ItemBrowser.Column;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Ui;
import com.adp.bizora.ui.component.Workspace;
import com.adp.bizora.investment.domain.Investment;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Requests raised by investors, for staff to approve or reject. */
@Route(value = "requests", layout = MainLayout.class)
@PageTitle("Requests · Bizora")
@RolesAllowed("INVESTMENT_REQUEST_MANAGE")
public class RequestsView extends Workspace {
    private final InvestmentRequestService service;
    private final ItemBrowser<Overview> browser;
    private final MoneyFormat money;
    private final InvestmentDialogs dialogs;

    public RequestsView(InvestmentRequestService service, MoneyFormat money, InvestmentDialogs dialogs) {
        super(() -> Ui.folder(FluentIcon.INVESTMENTS), "Requests");
        this.service = service;
        setPath(new Crumb("Home", HomeView.class));
        this.money = money;
        this.dialogs = dialogs;
        browser = new ItemBrowser<>("request", "requests", List.of(Column.text("Investor")),
                item -> item.request().id(),
                item -> new ItemBrowser.Entry(() -> RequestParts.icon(item.request()), name(item),
                        RequestParts.name(item.request()) + (item.request().amount() == null ? ""
                                : " · " + RequestParts.amount(item.request(), money)),
                        RequestParts.badge(item.request()),
                        List.of(name(item))));
        browser.useOnly(ItemBrowser.Mode.SMALL_ICONS);
        browser.groupBy(RequestParts.GROUPS, item -> RequestParts.badge(item.request()));
        browser.setEmptyState(Ui.emptyFolder("No requests yet.", "", null));
        setSearch(browser.createSearchField("Search requests"));
        browser.addSelectionListener(this::select);
        content().add(browser);
        setSubtitle(browser.statusLabel());
        refresh();
    }

    @Override
    public void refresh() {
        browser.setItems(service.requests());
        MainLayout layout = findAncestor(MainLayout.class);
        if (layout != null) {
            layout.refreshRequestCount();
        }
    }

    private void select(Optional<Overview> selection) {
        if (selection.isEmpty()) {
            setDetails(Ui.text("details-hint", "Select a request to see its details."));
            return;
        }
        showDetails(selection.get());
    }

    private void showDetails(Overview item) {
        InvestmentRequest request = item.request();
        Investment investment = item.investment();
        List<Component> parts = new ArrayList<>(List.of(
                Ui.detailsHeader(RequestParts.icon(request), name(item), RequestParts.name(request)),
                RequestParts.properties(request, money),
                Ui.properties("Investment",
                        Ui.property("Balance", money.format(investment.investAmount())),
                        Ui.property("State", investment.isClosed() ? "Closed" : "Open"),
                        Ui.property("Investor ID", investment.investorId().value()),
                        Ui.property("Email", investment.email() == null ? "—" : investment.email().value()),
                        Ui.property("Phone", investment.phone() == null ? "—" : investment.phone().value()))));
        if (request.status() == InvestmentRequest.Status.PENDING) {
            if (request.type() == InvestmentRequest.Type.WITHDRAW
                    && request.amount().equals(investment.investAmount())) {
                parts.add(Ui.text("details-hint",
                        "This is the whole balance: approving also closes the investment."));
            }
            parts.add(Ui.div("details-actions",
                    action("Approve", FluentIcon.MONEY_IN, "sage",
                            () -> dialogs.approveRequest(request.id(), this::refresh)),
                    action("Reject", FluentIcon.DISMISS, "peach",
                            () -> dialogs.rejectRequest(request.id(), this::refresh))));
        }
        setDetails(parts.toArray(Component[]::new));
    }

    private static Button action(String label, FluentIcon icon, String tone, Runnable onClick) {
        Button button = new Button(Ui.translate(label), Ui.div("command-icon tone-" + tone, icon.create()),
                event -> onClick.run());
        button.addClassName("header-button");
        return button;
    }

    private static String name(Overview item) {
        return item.investment().investorName().value();
    }
}
