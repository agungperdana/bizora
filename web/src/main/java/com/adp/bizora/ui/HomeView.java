package com.adp.bizora.ui;

import com.adp.bizora.investment.InvestmentService;
import com.adp.bizora.investment.PortfolioSummary;
import com.adp.bizora.investment.TransactionRecord;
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
import com.adp.bizora.ui.investment.InvestorView;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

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
    final ItemBrowser<TransactionRecord> recent;

    public HomeView(InvestmentService investments, MoneyFormat money, InvestmentDialogs dialogs) {
        super(ColorIcon.HOME::create, "Home");
        this.investments = investments;
        this.money = money;
        this.dialogs = dialogs;
        addAction("New investor", FluentIcon.USER_PLUS, "honey", dialogs::addInvestor);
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
        recent.setOpenHandler(transaction -> UI.getCurrent().navigate(InvestorView.class, transaction.investorId()));
        recent.setEmptyState(Ui.emptyFolder("Nothing here yet.",
                "Money you add or withdraw will appear here.", null));
        recent.addContextAction("Open investor", FluentIcon.OPEN, () -> recent.selected().ifPresent(recent::open));

        // Only one item on the page is selected at a time.
        places.addSelectionListener(selection -> selection.ifPresent(place -> recent.select(null)));
        recent.addSelectionListener(selection -> selection.ifPresent(transaction -> places.select(null)));
        bindSelection(places, Place::title);
        bindSelection(recent, transaction -> transaction.investorName() + " · " + money.date(transaction.date()));
        addSelectionAction("Open", FluentIcon.OPEN, "plum", () -> places.selected().ifPresentOrElse(places::open,
                () -> recent.selected().ifPresent(recent::open)));
        refresh();
    }

    @Override
    public void refresh() {
        PortfolioSummary portfolio = investments.portfolio();
        int count = portfolio.investorCount();
        places.setItems(List.of(
                new Place("Investments", count + (count == 1 ? " investor" : " investors"),
                        FluentIcon.INVESTMENTS, InvestmentsView.class),
                new Place("Products", "Example catalog", FluentIcon.PRODUCTS, ProductsView.class),
                new Place("Sales", "Example orders", FluentIcon.SALES, SalesView.class)));
        recent.setItems(investments.recentTransactions(8));

        content().removeAll();
        if (count == 0) {
            Button add = new Button("New investor", event -> dialogs.addInvestor());
            add.addClassName("accent-button");
            content().add(Ui.infoBar("Get started",
                    "Add the first person who invests in your business, then record the money they put in or take out.",
                    add));
        }
        content().add(
                Ui.section("Quick access", places),
                Ui.section("Money", Ui.div("drives",
                        Ui.drive(ColorIcon.WALLET.create(), "With you now", money.format(portfolio.balance()),
                                share(portfolio.balance(), portfolio.totalInvested()) + " of all money invested",
                                ratio(portfolio.balance(), portfolio.totalInvested())),
                        Ui.drive(ColorIcon.DEPOSIT.create(), "Total invested", money.format(portfolio.totalInvested()),
                                "From " + count + (count == 1 ? " investor" : " investors"), -1),
                        Ui.drive(ColorIcon.WITHDRAWAL.create(), "Total withdrawn", money.format(portfolio.totalWithdrawn()),
                                share(portfolio.totalWithdrawn(), portfolio.totalInvested()) + " of all money invested",
                                ratio(portfolio.totalWithdrawn(), portfolio.totalInvested())))),
                Ui.section("Recent activity", recent));
        setSubtitle(greeting() + " · " + count + (count == 1 ? " investor" : " investors")
                + " · " + money.format(portfolio.balance()) + " with you now");
    }

    private static String greeting() {
        int hour = LocalTime.now().getHour();
        return hour < 11 ? "Good morning" : hour < 15 ? "Good afternoon" : hour < 19 ? "Good evening" : "Good night";
    }

    private static double ratio(BigDecimal part, BigDecimal whole) {
        return whole.signum() == 0 ? 0 : part.divide(whole, 4, RoundingMode.HALF_UP).doubleValue();
    }

    private static String share(BigDecimal part, BigDecimal whole) {
        return Math.round(ratio(part, whole) * 100) + "%";
    }
}
