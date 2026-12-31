package com.adp.bizora.ui.products;

import com.adp.bizora.products.application.ProductService;
import com.adp.bizora.products.domain.Product;
import com.adp.bizora.security.domain.Permission;
import com.adp.bizora.ui.HomeView;
import com.adp.bizora.ui.MainLayout;
import com.adp.bizora.ui.ProductsView;
import com.adp.bizora.ui.component.FluentIcon;
import com.adp.bizora.ui.component.Ui;
import com.adp.bizora.ui.component.Workspace;
import com.adp.bizora.ui.signin.SignedInUser;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;

import java.util.UUID;

@Route(value = "products/:productId", layout = MainLayout.class)
@RolesAllowed("PRODUCT_VIEW")
public class ProductView extends Workspace implements BeforeEnterObserver, HasDynamicTitle {
    private final ProductService service;
    private final ProductDialogs dialogs;
    private final Button edit;
    private final Button remove;
    private UUID productId;
    private Product product;
    private TabSheet tabs;
    private String title = Ui.translate("Product") + " · Bizora";

    public ProductView(ProductService service, ProductDialogs dialogs, SignedInUser user) {
        super(() -> Ui.folder(FluentIcon.PRODUCTS), "Product");
        this.service = service;
        this.dialogs = dialogs;
        setPath(new Crumb("Home", HomeView.class), new Crumb("Products", ProductsView.class));
        edit = addAction("Edit details", FluentIcon.SETTINGS, "honey", () -> dialogs.editDetails(product, this::refresh));
        edit.setVisible(user.may(Permission.PRODUCT_UPDATE));
        edit.setEnabled(false);
        addAction("Catalogs", FluentIcon.SETTINGS, "sage", () -> UI.getCurrent().navigate(ProductCatalogsView.class));
        remove = addAction("Remove", FluentIcon.DISMISS, "peach",
                () -> dialogs.removeProduct(product, () -> UI.getCurrent().navigate(ProductsView.class)));
        remove.setVisible(user.may(Permission.PRODUCT_REMOVE));
        remove.setEnabled(false);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        tabs = null;
        try {
            productId = UUID.fromString(event.getRouteParameters().get("productId").orElse(""));
        } catch (IllegalArgumentException e) {
            productId = null;
        }
        refresh();
    }

    @Override
    public void refresh() {
        product = productId == null ? null : service.product(productId).orElse(null);
        edit.setEnabled(product != null);
        remove.setEnabled(product != null);
        int selected = tabs == null ? 0 : tabs.getSelectedIndex();
        content().removeAll();
        if (product == null) {
            tabs = null;
            title = Ui.translate("Product not found") + " · Bizora";
            setTitle("Product not found");
            setSubtitle("");
            content().add(Ui.emptyFolder("Product not found.",
                    "The record may have been removed or the link is incorrect.",
                    new Button(Ui.translate("Back to products"), event -> UI.getCurrent().navigate(ProductsView.class))));
            return;
        }
        title = product.name().value() + " · Bizora";
        setTitle(product.name().value());
        setSubtitle(ProductParts.type(product) + " - " + ProductParts.status(product));
        tabs = dialogs.productContent(product, this::refresh, selected);
        content().add(tabs);
    }

    @Override
    public String getPageTitle() { return title; }
}
