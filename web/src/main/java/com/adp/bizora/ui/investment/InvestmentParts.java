package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.application.Activity;
import com.adp.bizora.investment.application.InvestmentSummary;
import com.adp.bizora.investment.application.PortfolioSummary;
import com.adp.bizora.investment.application.PortfolioSummary.CurrencyTotals;
import com.adp.bizora.investment.domain.InvestmentId;
import com.adp.bizora.investment.domain.Money;
import com.adp.bizora.ui.component.ColorIcon;
import com.adp.bizora.ui.component.FluentIcon;
import com.adp.bizora.ui.component.ItemBrowser;
import com.adp.bizora.ui.component.ItemBrowser.Column;
import com.adp.bizora.ui.component.ItemBrowser.Mode;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Ui;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;

import javax.money.MonetaryAmount;
import java.util.ArrayList;
import java.util.List;

/**
 * Builds the investment parts shared by several pages: activity lists and details pane contents.
 */
public final class InvestmentParts {

    /** Money moving in or out of an investment, with the investment's balance right after it. */
    public record HistoryRow(Activity activity, MonetaryAmount balance) {
    }

    private InvestmentParts() {
    }

    /** A details list of activity across all investments, newest first. */
    public static ItemBrowser<Activity> recentList(MoneyFormat money) {
        ItemBrowser<Activity> list = new ItemBrowser<>("activity", "activities",
                List.of(Column.text("Name"), Column.text("Investor"), Column.text("Date"), Column.text("Note"),
                        Column.signed("Amount")),
                Activity::key,
                activity -> new ItemBrowser.Entry(() -> icon(activity), name(activity),
                        signed(activity, money), null,
                        List.of(name(activity), activity.investorName(), money.date(activity.date()),
                                orDash(activity.note()), signed(activity, money))));
        list.useOnly(Mode.LIST);
        return list;
    }

    /** A details list of one investment's activity, newest first, with the balance after each one. */
    public static ItemBrowser<HistoryRow> historyList(MoneyFormat money) {
        ItemBrowser<HistoryRow> list = new ItemBrowser<>("activity", "activities",
                List.of(Column.text("Name"), Column.text("Date"), Column.text("Note"), Column.signed("Amount"),
                        Column.number("Balance")),
                row -> row.activity().key(),
                row -> {
                    Activity activity = row.activity();
                    return new ItemBrowser.Entry(() -> icon(activity), name(activity), signed(activity, money), null,
                            List.of(name(activity), money.date(activity.date()), orDash(activity.note()),
                                    signed(activity, money), money.format(row.balance())));
                });
        list.useOnly(Mode.LIST);
        return list;
    }

    /** Pairs each activity, newest first, with the investment's balance right after it. */
    public static List<HistoryRow> withBalances(List<Activity> newestFirst) {
        List<HistoryRow> rows = new ArrayList<>();
        MonetaryAmount running = null;
        for (Activity activity : newestFirst.reversed()) {
            if (running == null) {
                running = Money.zero(activity.amount().getCurrency());
            }
            running = activity.incoming() ? running.add(activity.amount()) : running.subtract(activity.amount());
            rows.addFirst(new HistoryRow(activity, running));
        }
        return rows;
    }

    /** The details pane for one investment. */
    public static Component[] investmentDetails(InvestmentSummary investment, MoneyFormat money) {
        String phone = investment.phone() == null ? "—"
                : investment.phone() + " · " + investment.phoneType().label();
        return new Component[]{
                Ui.detailsHeader(avatar(investment), investment.investorName(),
                        "Investment in " + money.currencyLabel(investment.currency())),
                Ui.properties("Money",
                        Ui.property("With you now", money.format(investment.balance())),
                        Ui.property("Initial investment", money.format(investment.initialAmount())),
                        Ui.property("Invested", money.format(investment.totalInvested())),
                        Ui.property("Withdrawn", money.format(investment.totalWithdrawn())),
                        Ui.property("Started", money.date(investment.openedOn())),
                        Ui.property("Last activity", money.date(investment.lastActivity()))),
                Ui.properties("Investor",
                        Ui.property("Identity number", investment.identityNumber()),
                        Ui.property("Phone", phone),
                        Ui.property("Email", orDash(investment.email())))};
    }

    /** The details pane for all investments together, with totals for each currency. */
    public static Component[] portfolioDetails(PortfolioSummary portfolio, MoneyFormat money) {
        int count = portfolio.investmentCount();
        List<Component> parts = new ArrayList<>();
        parts.add(Ui.detailsHeader(Ui.folder(FluentIcon.INVESTMENTS), "Investments", count(count)));
        for (CurrencyTotals totals : totals(portfolio, money)) {
            parts.add(Ui.properties(portfolio.totals().size() > 1
                            ? "Money in " + totals.currency().getCurrencyCode() : "Money",
                    Ui.property("With you now", money.format(totals.balance())),
                    Ui.property("Invested", money.format(totals.invested())),
                    Ui.property("Withdrawn", money.format(totals.withdrawn()))));
        }
        parts.add(Ui.text("details-hint", "Select an investment to see its details."));
        return parts.toArray(Component[]::new);
    }

    /** The totals for each currency, or zero in the default currency when there are no investments yet. */
    public static List<CurrencyTotals> totals(PortfolioSummary portfolio, MoneyFormat money) {
        if (!portfolio.totals().isEmpty()) {
            return portfolio.totals();
        }
        MonetaryAmount zero = Money.zero(money.defaultCurrency());
        return List.of(new CurrencyTotals(money.defaultCurrency(), 0, zero, zero));
    }

    /** For example "1 investment" or "3 investments". */
    public static String count(int count) {
        return count + (count == 1 ? " investment" : " investments");
    }

    public static Div avatar(InvestmentSummary investment) {
        return Ui.avatar(investment.investorName(), seed(investment.id()));
    }

    static long seed(InvestmentId id) {
        return id.value().getLeastSignificantBits() >>> 1;
    }

    static String orDash(String value) {
        return value == null || value.isEmpty() ? "—" : value;
    }

    private static Component icon(Activity activity) {
        return (activity.incoming() ? ColorIcon.DEPOSIT : ColorIcon.WITHDRAWAL).create();
    }

    private static String name(Activity activity) {
        return switch (activity.type()) {
            case OPENED -> "Initial investment";
            case TOP_UP -> "Added money";
            case WITHDRAWAL -> "Withdrew money";
        };
    }

    private static String signed(Activity activity, MoneyFormat money) {
        return money.signed(activity.amount(), activity.incoming());
    }
}
