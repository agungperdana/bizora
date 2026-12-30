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
import java.util.List;

@Route(value = "products", layout = MainLayout.class)
@PageTitle("Products · Bizora")
@jakarta.annotation.security.PermitAll
public class ProductsView extends Workspace {

    private static final int LOW_STOCK = 10;

    record Product(String name, String category, String code, int stock, BigDecimal price) {
    }

    static final List<Product> PRODUCTS = List.of(
            new Product("Everyday Tote", "Accessories", "PRD-001", 42, new BigDecimal("380000")),
            new Product("Studio Water Bottle", "Drinkware", "PRD-002", 28, new BigDecimal("240000")),
            new Product("The Daily Notebook", "Stationery", "PRD-003", 8, new BigDecimal("160000")),
            new Product("Classic Crewneck", "Apparel", "PRD-004", 34, new BigDecimal("580000")),
            new Product("Canvas Pencil Case", "Accessories", "PRD-005", 16, new BigDecimal("180000")));

    final ItemBrowser<Product> browser;

    public ProductsView(MoneyFormat money) {
        super(() -> Ui.folder(FluentIcon.PRODUCTS), "Products");
        setPath(new Crumb("Home", HomeView.class));
        int inStock = PRODUCTS.stream().mapToInt(Product::stock).sum();
        long lowStock = PRODUCTS.stream().filter(product -> product.stock() <= LOW_STOCK).count();
        Component[] summary = {
                Ui.detailsHeader(Ui.folder(FluentIcon.PRODUCTS), "Products", PRODUCTS.size() + " products"),
                Ui.properties("Stock",
                        Ui.property("Items in stock", String.valueOf(inStock)),
                        Ui.property("Low stock", lowStock + (lowStock == 1 ? " product" : " products"))),
                Ui.text("details-hint", "Select a product to see its details.")};

        browser = new ItemBrowser<>("product", "products",
                List.of(Column.text("Name"), Column.text("Category"), Column.text("Code"),
                        Column.number("In stock"), Column.number("Price")),
                Product::code,
                product -> new ItemBrowser.Entry(ColorIcon.PACKAGE::create, product.name(), money.format(product.price()),
                        isLow(product) ? "Low stock" : null,
                        List.of(product.name(), product.category(), product.code(),
                                String.valueOf(product.stock()), money.format(product.price()))));
        browser.setItems(PRODUCTS);
        addTool(browser.createViewSwitch());
        setSearch(browser.createSearchField("Search Products"));
        setDetails(summary);
        browser.addSelectionListener(selection -> setDetails(selection
                .map(product -> new Component[]{
                        Ui.detailsHeader(ColorIcon.PACKAGE.create(), product.name(), product.category()),
                        Ui.properties("Product",
                                Ui.property("Code", product.code()),
                                Ui.property("Price", money.format(product.price())),
                                Ui.property("In stock", String.valueOf(product.stock())),
                                Ui.property("Status", isLow(product) ? "Low stock" : "In stock"))})
                .orElse(summary)));

        content().add(sampleNote(), browser);
        setSubtitle(browser.statusLabel());
    }

    private static boolean isLow(Product product) {
        return product.stock() <= LOW_STOCK;
    }

    static Component sampleNote() {
        return Ui.infoBar("Example data", "These records show how this page will look. "
                + "They aren't saved and aren't connected to your investments.", null);
    }
}
