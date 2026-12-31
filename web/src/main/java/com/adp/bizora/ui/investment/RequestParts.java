package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.domain.InvestmentRequest;
import com.adp.bizora.ui.component.FluentIcon;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Ui;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;

/** How requests are worded on the investor's and the staff's pages. */
final class RequestParts {

    private RequestParts() {
    }

    static String name(InvestmentRequest request) {
        return switch (request.type()) {
            case ADD_MONEY -> "Add money";
            case WITHDRAW -> "Withdraw money";
            case CLOSE -> "Close investment";
        };
    }

    static String amount(InvestmentRequest request, MoneyFormat money) {
        return request.amount() == null ? "—" : money.format(request.amount());
    }

    static String status(InvestmentRequest request) {
        return switch (request.status()) {
            case PENDING -> "Waiting";
            case APPROVED -> "Approved";
            case REJECTED -> request.note() == null ? "Rejected" : Ui.translate("Rejected: {0}", request.note());
        };
    }

    static String date(InvestmentRequest request, MoneyFormat money) {
        return money.date(LocalDate.ofInstant(request.requestedAt(), ZoneId.systemDefault()));
    }

    /** The status groups, in the order shown. */
    static final List<String> GROUPS = List.of("Waiting", "Approved", "Rejected");

    /** A folder showing the request's type, colored by its status. */
    static Component icon(InvestmentRequest request) {
        Div folder = Ui.folder(switch (request.type()) {
            case ADD_MONEY -> FluentIcon.MONEY_IN;
            case WITHDRAW -> FluentIcon.MONEY_OUT;
            case CLOSE -> FluentIcon.DISMISS;
        });
        folder.addClassName("status-" + badge(request).toLowerCase(Locale.ROOT));
        return folder;
    }

    /** The status without the reason, short enough for the label on a folder. */
    static String badge(InvestmentRequest request) {
        return switch (request.status()) {
            case PENDING -> "Waiting";
            case APPROVED -> "Approved";
            case REJECTED -> "Rejected";
        };
    }

    /** The request's properties, for the details pane. */
    static Div properties(InvestmentRequest request, MoneyFormat money) {
        Div group = Ui.properties("Request",
                Ui.property("Type", name(request)),
                Ui.property("Amount", amount(request, money)),
                Ui.property("Status", badge(request)),
                Ui.property("Requested by", request.requestedBy()),
                Ui.property("Date", date(request, money)));
        if (request.decidedBy() != null) {
            group.add(Ui.property("Decided by", request.decidedBy()));
        }
        if (request.note() != null) {
            group.add(Ui.property("Reason", request.note()));
        }
        return group;
    }
}
