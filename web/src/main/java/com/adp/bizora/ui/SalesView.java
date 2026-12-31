package com.adp.bizora.ui;

import com.adp.bizora.ui.component.ColorIcon;
import com.adp.bizora.ui.component.FluentIcon;
import com.adp.bizora.ui.component.ItemBrowser;
import com.adp.bizora.ui.component.ItemBrowser.Column;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Ui;
import com.adp.bizora.ui.component.Workspace;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

@Route(value = "sales", layout = MainLayout.class)
@PageTitle("Sales · Bizora")
@jakarta.annotation.security.PermitAll
public class SalesView extends Workspace {

    record Order(String number, String items, String channel, LocalDate date, BigDecimal amount) {
    }

    static final List<Order> ORDERS = List.of(
            new Order("Order #1048", "Everyday Tote, The Daily Notebook", "Online store", LocalDate.of(2026, 12, 28), new BigDecimal("540000")),
            new Order("Order #1047", "Classic Crewneck", "Online store", LocalDate.of(2026, 12, 27), new BigDecimal("580000")),
            new Order("Order #1046", "Studio Water Bottle × 2", "In person", LocalDate.of(2026, 12, 26), new BigDecimal("480000")),
            new Order("Order #1045", "Canvas Pencil Case, Everyday Tote", "Online store", LocalDate.of(2026, 12, 24), new BigDecimal("560000")));

    final ItemBrowser<Order> browser;

    public SalesView(MoneyFormat money) {
        super(() -> Ui.folder(FluentIcon.SALES), "Sales");
        setPath(new Crumb("Home", HomeView.class));
        BigDecimal total = ORDERS.stream().map(Order::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal average = total.divide(BigDecimal.valueOf(ORDERS.size()), 0, RoundingMode.HALF_UP);
        Component[] summary = {
                Ui.detailsHeader(Ui.folder(FluentIcon.SALES), "Sales", Ui.translate("{0} orders", ORDERS.size())),
                Ui.properties("Sales",
                        Ui.property("Total sales", money.format(total)),
                        Ui.property("Average order", money.format(average))),
                Ui.text("details-hint", "Select an order to see its details.")};

        browser = new ItemBrowser<>("order", "orders",
                List.of(Column.text("Order"), Column.text("Items"), Column.text("Channel"),
                        Column.text("Date"), Column.number("Amount")),
                Order::number,
                order -> new ItemBrowser.Entry(ColorIcon.RECEIPT::create, order.number(), money.format(order.amount()), null,
                        List.of(order.number(), order.items(), order.channel(), money.date(order.date()),
                                money.format(order.amount()))));
        browser.setItems(ORDERS);
        addTool(browser.createViewSwitch());
        setSearch(browser.createSearchField("Search Sales"));
        setDetails(summary);
        browser.addSelectionListener(selection -> setDetails(selection
                .map(order -> new Component[]{
                        Ui.detailsHeader(ColorIcon.RECEIPT.create(), order.number(), order.channel()),
                        Ui.properties("Order",
                                Ui.property("Items", order.items()),
                                Ui.property("Date", money.date(order.date())),
                                Ui.property("Amount", money.format(order.amount())))})
                .orElse(summary)));

        content().add(Ui.infoBar("Example data", "These records show how this page will look. "
                + "They aren't saved and aren't connected to your investments.", null), browser);
        setSubtitle(browser.statusLabel());
    }
}
