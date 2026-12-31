package com.adp.bizora.ui.investment;

import com.adp.bizora.investment.domain.Investment;
import com.adp.bizora.investment.domain.InvestmentMovement;
import com.adp.bizora.investment.domain.ProfitRecord;
import com.adp.bizora.investment.domain.UserAccountName;
import com.adp.bizora.shared.money.Money;
import com.adp.bizora.ui.component.ColorIcon;
import com.adp.bizora.ui.component.FluentIcon;
import com.adp.bizora.ui.component.ItemBrowser;
import com.adp.bizora.ui.component.ItemBrowser.Column;
import com.adp.bizora.ui.component.ItemBrowser.Mode;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Ui;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Currency;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public final class InvestmentParts {
    public record Activity(Investment investment, String key, Instant occurredAt, InvestmentMovement movement,
                           ProfitRecord profit) {
        public LocalDate date() {
            return occurredAt.atZone(ZoneId.systemDefault()).toLocalDate();
        }
    }

    private InvestmentParts() {
    }

    /** Movements and profits of an investment, newest first. */
    public static List<Activity> history(Investment investment) {
        String id = investment.investmentId().value().toString();
        List<InvestmentMovement> movements = investment.history();
        List<ProfitRecord> profits = investment.profits();
        return Stream.concat(
                        IntStream.range(0, movements.size()).mapToObj(index -> new Activity(investment,
                                id + ":" + index, movements.get(index).occurredAt(), movements.get(index), null)),
                        IntStream.range(0, profits.size()).mapToObj(index -> new Activity(investment,
                                id + ":profit:" + index, profits.get(index).occurredAt(), null, profits.get(index))))
                .sorted(Comparator.comparing(Activity::occurredAt))
                .toList().reversed();
    }

    public static List<Activity> recent(List<Investment> investments, int limit) {
        return investments.stream().flatMap(investment -> history(investment).stream())
                .sorted(Comparator.comparing(Activity::occurredAt).reversed())
                .limit(limit).toList();
    }

    public static ItemBrowser<Activity> recentList(MoneyFormat money) {
        ItemBrowser<Activity> list = new ItemBrowser<>("activity", "activities",
                List.of(Column.text("Activity"), Column.text("Investor"), Column.text("Date"), Column.signed("Amount")),
                Activity::key, activity -> new ItemBrowser.Entry(() -> icon(activity), name(activity, money),
                        signed(activity, money), null,
                        List.of(name(activity, money), activity.investment().investorName().value(),
                                money.date(activity.date()), signed(activity, money))));
        list.useOnly(Mode.LIST);
        return list;
    }

    public static ItemBrowser<Activity> historyList(MoneyFormat money) {
        ItemBrowser<Activity> list = new ItemBrowser<>("activity", "activities",
                List.of(Column.text("Activity"), Column.text("Date"), Column.signed("Amount")),
                Activity::key, activity -> new ItemBrowser.Entry(() -> icon(activity), name(activity, money),
                        signed(activity, money), null,
                        List.of(name(activity, money), money.date(activity.date()), signed(activity, money))));
        list.useOnly(Mode.LIST);
        return list;
    }

    public static Component[] investmentDetails(Investment investment, MoneyFormat money) {
        String accounts = investment.userAccounts().stream().map(UserAccountName::value).sorted()
                .reduce((first, second) -> first + ", " + second).orElse("—");
        return new Component[]{
                Ui.detailsHeader(avatar(investment), investment.investorName().value(),
                        investment.isClosed() ? "Closed investment" : "Investment"),
                Ui.properties("Money",
                        Ui.property("With you now", money.format(investment.investAmount())),
                        Ui.property("Initial investment", money.format(investment.history().getFirst().amount())),
                        Ui.property("Profit sharing", investment.profitSharing().value().toPlainString() + "%"),
                        Ui.property("Profit share earned", money.format(investment.totalProfit())),
                        Ui.property("Invested", money.format(total(investment, true))),
                        Ui.property("Withdrawn", money.format(total(investment, false))),
                        Ui.property("Started", money.date(investment.investStart().value()))),
                Ui.properties("Investor",
                        Ui.property("Investor ID", investment.investorId().value()),
                        Ui.property("Phone", investment.phone() == null ? "—" : investment.phone().value()),
                        Ui.property("Email", investment.email() == null ? "—" : investment.email().value()),
                        Ui.property("User accounts", accounts))};
    }

    public static Component[] portfolioDetails(List<Investment> investments, MoneyFormat money) {
        List<Component> details = new ArrayList<>();
        details.add(Ui.detailsHeader(Ui.folder(FluentIcon.INVESTMENTS), "Investments", count(investments.size())));
        investments.stream().map(investment -> investment.investAmount().currency()).distinct()
                .sorted(Comparator.comparing(Currency::getCurrencyCode)).forEach(currency -> {
                    List<Investment> sameCurrency = investments.stream()
                            .filter(investment -> investment.investAmount().currency().equals(currency)).toList();
                    Money balance = sameCurrency.stream().map(Investment::investAmount)
                            .reduce(Money.zero(currency), Money::add);
                    details.add(Ui.properties(Ui.translate("Money · {0}", currency.getCurrencyCode()),
                            Ui.property("With you now", money.format(balance)),
                            Ui.property("Invested", money.format(total(sameCurrency, currency, true))),
                            Ui.property("Withdrawn", money.format(total(sameCurrency, currency, false)))));
                });
        details.add(Ui.text("details-hint", "Select an investment to see its details."));
        return details.toArray(Component[]::new);
    }

    public static Money total(Investment investment, boolean incoming) {
        return investment.history().stream().filter(movement -> incoming == incoming(movement))
                .map(InvestmentMovement::amount)
                .reduce(Money.zero(investment.investAmount().currency()), Money::add);
    }

    public static Money total(List<Investment> investments, Currency currency, boolean incoming) {
        return investments.stream().filter(investment -> investment.investAmount().currency().equals(currency))
                .map(investment -> total(investment, incoming)).reduce(Money.zero(currency), Money::add);
    }

    public static String count(int count) {
        return Ui.translate("{0} {1}", count, Ui.translate(count == 1 ? "investment" : "investments"));
    }

    public static Div avatar(Investment investment) {
        return Ui.avatar(investment.investorName().value(),
                investment.investmentId().value().getLeastSignificantBits() >>> 1);
    }

    private static boolean incoming(InvestmentMovement movement) {
        return movement.type() == InvestmentMovement.Type.OPENING || movement.type() == InvestmentMovement.Type.INCREASE;
    }

    private static Component icon(Activity activity) {
        return (activity.profit() != null || incoming(activity.movement())
                || activity.movement().type() == InvestmentMovement.Type.REOPENING
                ? ColorIcon.DEPOSIT : ColorIcon.WITHDRAWAL).create();
    }

    private static String name(Activity activity, MoneyFormat money) {
        if (activity.profit() != null) {
            return Ui.translate("Profit share of {0}", money.format(activity.profit().businessProfit()));
        }
        return switch (activity.movement().type()) {
            case OPENING -> "Initial investment";
            case INCREASE -> "Added money";
            case WITHDRAWAL -> "Withdrew money";
            case CLOSING_WITHDRAWAL -> "Closed investment";
            case REOPENING -> "Reopened investment";
        };
    }

    private static String signed(Activity activity, MoneyFormat money) {
        if (activity.profit() != null) {
            return "+ " + money.format(activity.profit().investorShare());
        }
        if (activity.movement().type() == InvestmentMovement.Type.REOPENING) {
            return money.format(activity.movement().amount());
        }
        return (incoming(activity.movement()) ? "+ " : "− ") + money.format(activity.movement().amount());
    }
}
