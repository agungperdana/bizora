package com.adp.bizora.ui;

import com.adp.bizora.investment.application.Activity;
import com.adp.bizora.investment.application.InvestmentService;
import com.adp.bizora.investment.application.PortfolioSummary;
import com.adp.bizora.investment.application.PortfolioSummary.CurrencyTotals;
import com.adp.bizora.investment.domain.Money;
import com.adp.bizora.ui.component.ColorIcon;
import com.adp.bizora.ui.component.FluentIcon;
import com.adp.bizora.ui.component.ItemBrowser;
import com.adp.bizora.ui.component.ItemBrowser.Mode;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Ui;
import com.adp.bizora.ui.component.Workspace;
import com.adp.bizora.ui.investment.InvestmentDialogs;
import com.adp.bizora.ui.investment.InvestmentParts;
import com.adp.bizora.ui.investment.InvestmentsView;
import com.adp.bizora.ui.investment.InvestmentView;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import javax.money.MonetaryAmount;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalTime;
import java.util.List;

/**
 * The start page, like Home in File Explorer: quick access to each place, the money at a glance,
 * and recent activity.
 */
@Route(value = "", layout = MainLayout.class)
@PageTitle("Home · Bizora")
public class HomeView extends Workspace {

    record Place(String title, String caption, FluentIcon emblem, Class<? extends Component> view) {
    }

    private final InvestmentService investments;
    private final MoneyFormat money;
    private final InvestmentDialogs dialogs;
    final ItemBrowser<Place> places;
    final ItemBrowser<Activity> recent;

    public HomeView(InvestmentService investments, MoneyFormat money, InvestmentDialogs dialogs) {
        super(ColorIcon.HOME::create, "Home");
        this.investments = investments;
        this.money = money;
        this.dialogs = dialogs;
        addAction("New investment", FluentIcon.USER_PLUS, "honey", dialogs::newInvestment);
        addAction("Withdraw", FluentIcon.MONEY_OUT, "peach", () -> dialogs.withdraw(null, this::refresh));
        addAction("Add money", FluentIcon.MONEY_IN, "sage", () -> dialogs.addMoney(null, this::refresh))
                .addClassName("accent-button");

        places = new ItemBrowser<>("place", "places", List.of(), Place::title,
                place -> new ItemBrowser.Entry(() -> Ui.folder(place.emblem()), place.title(), place.caption(),
                        null, List.of(place.title())));
        places.useOnly(Mode.GRID);
        places.setOpenHandler(place -> UI.getCurrent().navigate(place.view()));
        places.addContextAction("Open", FluentIcon.OPEN, () -> places.selected().ifPresent(places::open));

        recent = InvestmentParts.recentList(money);
        recent.setOpenHandler(activity -> UI.getCurrent().navigate(InvestmentView.class, activity.investmentId().toString()));
        recent.setEmptyState(Ui.emptyFolder("Nothing here yet.",
                "Money you add or withdraw will appear here.", null));
        recent.addContextAction("Open investment", FluentIcon.OPEN, () -> recent.selected().ifPresent(recent::open));

        // Only one item on the page is selected at a time.
        places.addSelectionListener(selection -> selection.ifPresent(place -> recent.select(null)));
        recent.addSelectionListener(selection -> selection.ifPresent(activity -> places.select(null)));
        bindSelection(places, Place::title);
        bindSelection(recent, activity -> activity.investorName() + " · " + money.date(activity.date()));
        addSelectionAction("Open", FluentIcon.OPEN, "plum", () -> places.selected().ifPresentOrElse(places::open,
                () -> recent.selected().ifPresent(recent::open)));
        refresh();
    }

    @Override
    public void refresh() {
        PortfolioSummary portfolio = investments.portfolio();
        int count = portfolio.investmentCount();
        places.setItems(List.of(
                new Place("Investments", InvestmentParts.count(count), FluentIcon.INVESTMENTS, InvestmentsView.class),
                new Place("Products", "Example catalog", FluentIcon.PRODUCTS, ProductsView.class),
                new Place("Sales", "Example orders", FluentIcon.SALES, SalesView.class)));
        recent.setItems(investments.recentActivity(8));

        content().removeAll();
        if (count == 0) {
            Button add = new Button("New investment", event -> dialogs.newInvestment());
            add.addClassName("accent-button");
            content().add(Ui.infoBar("Get started",
                    "Record the first investment in your business, then the money investors add or take out.",
                    add));
        }
        List<CurrencyTotals> totals = InvestmentParts.totals(portfolio, money);
        Div drives = Ui.div("drives");
        for (CurrencyTotals total : totals) {
            String suffix = totals.size() > 1 ? " (" + total.currency().getCurrencyCode() + ")" : "";
            drives.add(
                    Ui.drive(ColorIcon.WALLET.create(), "With you now" + suffix, money.format(total.balance()),
                            share(total.balance(), total.invested()) + " of all money invested",
                            ratio(total.balance(), total.invested())),
                    Ui.drive(ColorIcon.DEPOSIT.create(), "Total invested" + suffix, money.format(total.invested()),
                            "From " + InvestmentParts.count(total.investmentCount()), -1),
                    Ui.drive(ColorIcon.WITHDRAWAL.create(), "Total withdrawn" + suffix, money.format(total.withdrawn()),
                            share(total.withdrawn(), total.invested()) + " of all money invested",
                            ratio(total.withdrawn(), total.invested())));
        }
        content().add(
                Ui.section("Quick access", places),
                Ui.section("Money", drives),
                Ui.section("Recent activity", recent));
        setSubtitle(greeting() + " · " + InvestmentParts.count(count)
                + " · " + money.format(totals.getFirst().balance()) + " with you now");
    }

    private static String greeting() {
        int hour = LocalTime.now().getHour();
        return hour < 11 ? "Good morning" : hour < 15 ? "Good afternoon" : hour < 19 ? "Good evening" : "Good night";
    }

    private static double ratio(MonetaryAmount part, MonetaryAmount whole) {
        BigDecimal total = Money.toDecimal(whole);
        return total.signum() == 0 ? 0 : Money.toDecimal(part).divide(total, 4, RoundingMode.HALF_UP).doubleValue();
    }

    private static String share(MonetaryAmount part, MonetaryAmount whole) {
        return Math.round(ratio(part, whole) * 100) + "%";
    }
}