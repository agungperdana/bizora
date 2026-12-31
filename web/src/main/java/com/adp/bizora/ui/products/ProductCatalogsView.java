package com.adp.bizora.ui.products;

import com.adp.bizora.ui.HomeView;
import com.adp.bizora.ui.MainLayout;
import com.adp.bizora.ui.ProductsView;
import com.adp.bizora.ui.component.FluentIcon;
import com.adp.bizora.ui.component.Ui;
import com.adp.bizora.ui.component.Workspace;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;

@Route(value = "products/catalogs", layout = MainLayout.class)
@PageTitle("Product catalogs · Bizora")
@RolesAllowed("PRODUCT_VIEW")
public class ProductCatalogsView extends Workspace {
    private final ProductDialogs dialogs;
    private TabSheet tabs;

    public ProductCatalogsView(ProductDialogs dialogs) {
        super(() -> Ui.folder(FluentIcon.PRODUCTS), "Product catalogs");
        this.dialogs = dialogs;
        setPath(new Crumb("Home", HomeView.class), new Crumb("Products", ProductsView.class));
        setSubtitle("Units, categories, and feature definitions shared by your products.");
        refresh();
    }

    @Override
    public void refresh() {
        int selected = tabs == null ? 0 : tabs.getSelectedIndex();
        tabs = dialogs.catalogContent(this::refresh, selected);
        content().removeAll();
        content().add(Ui.infoBar("Product catalogs",
                "Create units first. Categories and features can be linked from a product page.", null), tabs);
    }
}
