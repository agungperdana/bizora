package com.adp.bizora.ui;

import com.adp.bizora.investment.domain.Investment;
import com.adp.bizora.investment.application.InvestmentService;
import com.adp.bizora.security.domain.Permission;
import com.adp.bizora.ui.signin.SignedInUser;
import jakarta.annotation.security.PermitAll;
import com.adp.bizora.shared.money.Money;
import com.adp.bizora.ui.component.ColorIcon;
import com.adp.bizora.ui.component.FluentIcon;
import com.adp.bizora.ui.component.ItemBrowser;
import com.adp.bizora.ui.component.ItemBrowser.Mode;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Ui;
import com.adp.bizora.ui.component.Workspace;
import com.adp.bizora.ui.investment.InvestmentDialogs;
import com.adp.bizora.ui.investment.InvestmentParts;
import com.adp.bizora.ui.investment.InvestmentParts.Activity;
import com.adp.bizora.ui.investment.InvestmentsView;
import com.adp.bizora.ui.investment.InvestmentView;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Currency;
import java.util.List;

@Route(value = "", layout = MainLayout.class)
@PageTitle("Home · Bizora")
@PermitAll
public class HomeView extends Workspace {
    record Place(String title, String caption, FluentIcon emblem, Class<? extends Component> view) {
    }

    private final InvestmentService service;
    private final MoneyFormat money;
    final ItemBrowser<Place> places;
    final ItemBrowser<Activity> recent;

    private final SignedInUser user;

    public HomeView(InvestmentService service, MoneyFormat money, InvestmentDialogs dialogs, SignedInUser user) {
        super(ColorIcon.HOME::create, "Home");
        this.service = service;
        this.money = money;
        this.user = user;
        addAction("New investment", FluentIcon.USER_PLUS, "honey", () -> dialogs.newInvestment(this::refresh))
                .setVisible(may(Permission.INVESTMENT_CREATE));
        addAction("Withdraw", FluentIcon.MONEY_OUT, "peach", () -> dialogs.money(true, null, this::refresh))
                .setVisible(may(Permission.INVESTMENT_WITHDRAW));
        addAction("Add money", FluentIcon.MONEY_IN, "sage", () -> dialogs.money(false, null, this::refresh))
                .setVisible(may(Permission.INVESTMENT_ADD_MONEY));
        places = new ItemBrowser<>("place", "places", List.of(), Place::title,
                place -> new ItemBrowser.Entry(() -> Ui.folder(place.emblem()), place.title(), place.caption(),
                        null, List.of(place.title())));
        places.useOnly(Mode.SMALL_ICONS);
        places.setOpenHandler(place -> UI.getCurrent().navigate(place.view()));
        places.addContextAction("Open", FluentIcon.OPEN, () -> places.selected().ifPresent(places::open));
        recent = InvestmentParts.recentList(money);
        recent.setOpenHandler(activity -> UI.getCurrent().navigate(InvestmentView.class,
                activity.investment().investmentId().value().toString()));
        recent.setEmptyState(Ui.emptyFolder("Nothing here yet.", "Investment activity will appear here.", null));
        recent.addContextAction("Open investment", FluentIcon.OPEN, () -> recent.selected().ifPresent(recent::open));
        places.addSelectionListener(selection -> selection.ifPresent(place -> recent.select(null)));
        recent.addSelectionListener(selection -> selection.ifPresent(activity -> places.select(null)));
        bindSelection(places, Place::title);
        bindSelection(recent, activity -> activity.investment().investorName().value() + " · " + money.date(activity.date()));
        addSelectionAction("Open", FluentIcon.OPEN, "plum", () -> places.selected().ifPresentOrElse(places::open,
                () -> recent.selected().ifPresent(recent::open)));
        refresh();
    }

    /** Money actions work on the investments, so they need to be visible too. */
    private boolean may(Permission permission) {
        return user.may(Permission.INVESTMENT_VIEW_ALL) && user.may(permission);
    }

    @Override
    public void refresh() {
        boolean investmentsVisible = user.may(Permission.INVESTMENT_VIEW_ALL);
        List<Investment> investments = investmentsVisible ? service.investments() : List.of();
        List<Place> available = new ArrayList<>();
        if (investmentsVisible) {
            available.add(new Place("Investments", InvestmentParts.count(investments.size()), FluentIcon.INVESTMENTS,
                    InvestmentsView.class));
        }
        if (user.may(Permission.PRODUCT_VIEW)) {
            available.add(new Place("Products", "Product catalog", FluentIcon.PRODUCTS, ProductsView.class));
        }
        available.add(new Place("Sales", "Example orders", FluentIcon.SALES, SalesView.class));
        places.setItems(available);
        recent.setItems(InvestmentParts.recent(investments, 8));
        Div drives = Ui.div("drives");
        investments.stream().map(item -> item.investAmount().currency()).distinct()
                .sorted(Comparator.comparing(Currency::getCurrencyCode)).forEach(currency -> {
                    Money balance = investments.stream().map(Investment::investAmount)
                            .filter(amount -> amount.currency().equals(currency))
                            .reduce(Money.zero(currency), Money::add);
                    Money invested = InvestmentParts.total(investments, currency, true);
                    Money withdrawn = InvestmentParts.total(investments, currency, false);
                    String suffix = Ui.translate(" ({0})", currency.getCurrencyCode());
                    drives.add(
                            Ui.drive(ColorIcon.WALLET.create(), Ui.translate("With you now") + suffix, money.format(balance),
                                    Ui.translate("{0} of all money invested", share(balance.amount(), invested.amount())),
                                    ratio(balance.amount(), invested.amount())),
                            Ui.drive(ColorIcon.DEPOSIT.create(), Ui.translate("Total invested") + suffix, money.format(invested),
                                    Ui.translate("In {0}", currency.getCurrencyCode()), -1),
                            Ui.drive(ColorIcon.WITHDRAWAL.create(), Ui.translate("Total withdrawn") + suffix, money.format(withdrawn),
                                    Ui.translate("{0} of all money invested", share(withdrawn.amount(), invested.amount())),
                                    ratio(withdrawn.amount(), invested.amount())));
                });
        content().removeAll();
        content().add(Ui.section("Quick access", places));
        if (!investments.isEmpty()) {
            content().add(Ui.section("Money", drives));
        }
        if (investmentsVisible) {
            content().add(Ui.section("Recent activity", recent));
        }
        setSubtitle(investmentsVisible ? greeting() + " · " + InvestmentParts.count(investments.size()) : greeting());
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
