package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.InvestorSummary;
import com.adp.bizora.investment.PortfolioSummary;
import com.adp.bizora.investment.TransactionRecord;
import com.adp.bizora.investment.TransactionType;
import com.adp.bizora.ui.component.ColorIcon;
import com.adp.bizora.ui.component.FluentIcon;
import com.adp.bizora.ui.component.ItemBrowser;
import com.adp.bizora.ui.component.ItemBrowser.Column;
import com.adp.bizora.ui.component.ItemBrowser.Mode;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Ui;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Builds the investment parts shared by several pages: transaction lists and details pane contents.
 */
public final class InvestmentParts {

    /** A transaction in an investor's history, with their balance right after it. */
    public record HistoryRow(TransactionRecord transaction, BigDecimal balance) {
    }

    private InvestmentParts() {
    }

    /** A details list of transactions from all investors, newest first. */
    public static ItemBrowser<TransactionRecord> recentList(MoneyFormat money) {
        ItemBrowser<TransactionRecord> list = new ItemBrowser<>("transaction", "transactions",
                List.of(Column.text("Name"), Column.text("Investor"), Column.text("Date"), Column.text("Note"),
                        Column.signed("Amount")),
                TransactionRecord::id,
                transaction -> new ItemBrowser.Entry(() -> icon(transaction), name(transaction),
                        signedAmount(transaction, money), null,
                        List.of(name(transaction), transaction.investorName(), money.date(transaction.date()),
                                orDash(transaction.note()), signedAmount(transaction, money))));
        list.useOnly(Mode.LIST);
        return list;
    }

    /** A details list of one investor's transactions, newest first, with the balance after each one. */
    public static ItemBrowser<HistoryRow> historyList(MoneyFormat money) {
        ItemBrowser<HistoryRow> list = new ItemBrowser<>("transaction", "transactions",
                List.of(Column.text("Name"), Column.text("Date"), Column.text("Note"), Column.signed("Amount"),
                        Column.number("Balance")),
                row -> row.transaction().id(),
                row -> {
                    TransactionRecord transaction = row.transaction();
                    return new ItemBrowser.Entry(() -> icon(transaction), name(transaction),
                            signedAmount(transaction, money), null,
                            List.of(name(transaction), money.date(transaction.date()), orDash(transaction.note()),
                                    signedAmount(transaction, money), money.format(row.balance())));
                });
        list.useOnly(Mode.LIST);
        return list;
    }

    /** Pairs each transaction, newest first, with the investor's balance right after it. */
    public static List<HistoryRow> withBalances(List<TransactionRecord> newestFirst) {
        List<HistoryRow> rows = new ArrayList<>();
        BigDecimal running = BigDecimal.ZERO;
        for (TransactionRecord transaction : newestFirst.reversed()) {
            running = transaction.type() == TransactionType.DEPOSIT
                    ? running.add(transaction.amount()) : running.subtract(transaction.amount());
            rows.addFirst(new HistoryRow(transaction, running));
        }
        return rows;
    }

    /** The details pane for one investor. */
    public static Component[] investorDetails(InvestorSummary investor, MoneyFormat money) {
        Div contact = Ui.properties("Contact",
                Ui.property("Phone", orDash(investor.phone())),
                Ui.property("Email", orDash(investor.email())),
                Ui.property("Note", orDash(investor.note())));
        return new Component[]{
                Ui.detailsHeader(Ui.avatar(investor.name(), investor.id()), investor.name(), "Investor"),
                Ui.properties("Money",
                        Ui.property("With you now", money.format(investor.balance())),
                        Ui.property("Invested", money.format(investor.totalInvested())),
                        Ui.property("Withdrawn", money.format(investor.totalWithdrawn())),
                        Ui.property("Last activity", investor.lastActivity() == null
                                ? "No activity yet" : money.date(investor.lastActivity()))),
                contact};
    }

    /** The details pane for all investments together. */
    public static Component[] portfolioDetails(PortfolioSummary portfolio, MoneyFormat money) {
        int count = portfolio.investorCount();
        return new Component[]{
                Ui.detailsHeader(Ui.folder(FluentIcon.INVESTMENTS), "Investments",
                        count + (count == 1 ? " investor" : " investors")),
                Ui.properties("Money",
                        Ui.property("With you now", money.format(portfolio.balance())),
                        Ui.property("Invested", money.format(portfolio.totalInvested())),
                        Ui.property("Withdrawn", money.format(portfolio.totalWithdrawn()))),
                Ui.text("details-hint", "Select an investor to see their details.")};
    }

    static String orDash(String value) {
        return value == null || value.isEmpty() ? "—" : value;
    }

    private static Component icon(TransactionRecord transaction) {
        return (transaction.type() == TransactionType.DEPOSIT ? ColorIcon.DEPOSIT : ColorIcon.WITHDRAWAL).create();
    }

    private static String name(TransactionRecord transaction) {
        return transaction.type() == TransactionType.DEPOSIT ? "Added money" : "Withdrew money";
    }

    private static String signedAmount(TransactionRecord transaction, MoneyFormat money) {
        return (transaction.type() == TransactionType.DEPOSIT ? "+ " : "− ") + money.format(transaction.amount());
    }
}
