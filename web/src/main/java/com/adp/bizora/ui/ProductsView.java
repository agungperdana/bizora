package com.adp.bizora.ui;

import com.adp.bizora.products.application.ProductService;
import com.adp.bizora.products.domain.Product;
import com.adp.bizora.products.domain.UnitOfMeasure;
import com.adp.bizora.security.domain.Permission;
import com.adp.bizora.ui.component.ColorIcon;
import com.adp.bizora.ui.component.FluentIcon;
import com.adp.bizora.ui.component.ItemBrowser;
import com.adp.bizora.ui.component.ItemBrowser.Column;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Ui;
import com.adp.bizora.ui.component.Workspace;
import com.adp.bizora.ui.products.ProductDialogs;
import com.adp.bizora.ui.products.ProductParts;
import com.adp.bizora.ui.products.ProductView;
import com.adp.bizora.ui.products.ProductCatalogsView;
import com.adp.bizora.ui.signin.SignedInUser;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteParameters;
import com.vaadin.flow.component.html.Div;
import jakarta.annotation.security.RolesAllowed;

import java.util.List;

@Route(value = "products", layout = MainLayout.class)
@PageTitle("Products · Bizora")
@RolesAllowed("PRODUCT_VIEW")
public class ProductsView extends Workspace {
    private final ProductService service;
    private final MoneyFormat money;
    private final Button create;
    private final Button first;
    private final Div setup = Ui.div("product-setup");
    private List<Product> products = List.of();
    private List<UnitOfMeasure> units = List.of();
    final ItemBrowser<Product> browser;

    public ProductsView(ProductService service, MoneyFormat money, ProductDialogs dialogs, SignedInUser user) {
        super(() -> Ui.folder(FluentIcon.PRODUCTS), "Products");
        this.service = service;
        this.money = money;
        setPath(new Crumb("Home", HomeView.class));
        browser = new ItemBrowser<>("product", "products",
                List.of(Column.text("Name"), Column.text("Type"), Column.text("Identifiers"),
                        Column.text("Unit of measure"), Column.text("Status")),
                product -> product.productId().value(),
                product -> new ItemBrowser.Entry(ColorIcon.PACKAGE::create, product.name().value(),
                        ProductParts.type(product) + " - " + ProductParts.unitName(product, units),
                        ProductParts.status(product),
                        List.of(product.name().value(), ProductParts.type(product), ProductParts.codes(product),
                                ProductParts.unitName(product, units), ProductParts.status(product))));
        browser.setOpenHandler(this::openProduct);
        boolean mayCreate = user.may(Permission.PRODUCT_CREATE);
        first = new Button(Ui.translate("New product"), event -> dialogs.newProduct(this::openProduct));
        first.addClassName("accent-button");
        first.setVisible(mayCreate);
        create = addAction("New product", FluentIcon.PRODUCTS, "honey", () -> dialogs.newProduct(this::openProduct));
        create.addClassName("accent-button");
        create.setVisible(mayCreate);
        addAction("Catalogs", FluentIcon.SETTINGS, "sage", () -> UI.getCurrent().navigate(ProductCatalogsView.class));
        boolean mayManageCatalogs = user.may(Permission.PRODUCT_MANAGE_CATALOGS);
        Button addUnit = new Button(Ui.translate("Create unit of measure"), event -> dialogs.newUnit(this::refresh));
        addUnit.addClassName("accent-button");
        addUnit.setVisible(mayManageCatalogs);
        setup.add(Ui.infoBar("Product setup", mayManageCatalogs
                ? "Create a unit of measure before adding your first product."
                : "Ask a catalog manager to create a unit of measure before adding products.", addUnit));
        addTool(browser.createViewSwitch());
        setSearch(browser.createSearchField("Search Products"));
        bindSelection(browser, product -> product.name().value());
        addSelectionAction("Open", FluentIcon.OPEN, "plum", () -> browser.selected().ifPresent(browser::open));
        browser.addContextAction("Open", FluentIcon.OPEN, () -> browser.selected().ifPresent(browser::open));
        addSelectionAction("Remove", FluentIcon.DISMISS, "peach", () -> browser.selected()
                .ifPresent(product -> dialogs.removeProduct(product, this::refresh)))
                .setVisible(user.may(Permission.PRODUCT_REMOVE));
        browser.addSelectionListener(selection -> setDetails(selection.map(product -> ProductParts.details(product, units, money))
                .orElseGet(this::summary)));
        content().add(setup, Ui.infoBar("Product catalog",
                "Manage product definitions and relationships. Stock and sales are not tracked here.", null), browser);
        setSubtitle(browser.statusLabel());
        refresh();
    }

    @Override
    public void refresh() {
        units = service.units();
        products = service.products();
        create.setEnabled(!units.isEmpty());
        first.setEnabled(!units.isEmpty());
        create.setTooltipText(Ui.translate(units.isEmpty() ? "Create a unit of measure first." : "New product"));
        setup.setVisible(units.isEmpty());
        browser.setEmptyState(Ui.emptyFolder("No products yet.", units.isEmpty()
                ? "Create a unit of measure, then add your first product." : "Create your first product.",
                units.isEmpty() ? null : first));
        browser.setItems(products);
        setDetails(browser.selected().map(product -> ProductParts.details(product, units, money)).orElseGet(this::summary));
    }

    private void openProduct(Product product) {
        UI.getCurrent().navigate(ProductView.class,
                new RouteParameters("productId", product.productId().value().toString()));
    }

    private Component[] summary() {
        return new Component[]{Ui.detailsHeader(Ui.folder(FluentIcon.PRODUCTS), "Products",
                Ui.translate(products.size() == 1 ? "{0} product" : "{0} products", products.size())),
                Ui.property("Units of measure", String.valueOf(units.size())),
                Ui.text("details-hint", "Open a product to manage its details and relationships.")};
    }
}
