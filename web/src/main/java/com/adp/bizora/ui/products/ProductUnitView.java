package com.adp.bizora.ui.products;

import com.adp.bizora.products.application.ProductService;
import com.adp.bizora.products.domain.UnitOfMeasure;
import com.adp.bizora.products.domain.UnitOfMeasureId;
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
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;

import java.util.UUID;

@Route(value = "products/units/:unitId", layout = MainLayout.class)
@RolesAllowed("PRODUCT_VIEW")
public class ProductUnitView extends Workspace implements BeforeEnterObserver, HasDynamicTitle {
    private final ProductService service;
    private final ProductDialogs dialogs;
    private final Button edit;
    private UnitOfMeasureId unitId;
    private UnitOfMeasure unit;
    private String title = Ui.translate("Unit of measure") + " · Bizora";

    public ProductUnitView(ProductService service, ProductDialogs dialogs, SignedInUser user) {
        super(() -> Ui.folder(FluentIcon.PRODUCTS), "Unit of measure");
        this.service = service;
        this.dialogs = dialogs;
        setPath(new Crumb("Home", HomeView.class), new Crumb("Products", ProductsView.class),
                new Crumb("Product catalogs", ProductCatalogsView.class));
        edit = addAction("Edit details", FluentIcon.SETTINGS, "honey", () -> dialogs.editUnit(unit, this::refresh));
        edit.setVisible(user.may(Permission.PRODUCT_MANAGE_CATALOGS));
        edit.setEnabled(false);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        try {
            unitId = new UnitOfMeasureId(UUID.fromString(event.getRouteParameters().get("unitId").orElse("")));
        } catch (IllegalArgumentException e) {
            unitId = null;
        }
        refresh();
    }

    @Override
    public void refresh() {
        unit = unitId == null ? null : service.units().stream().filter(value -> value.unitId().equals(unitId)).findFirst().orElse(null);
        edit.setEnabled(unit != null);
        content().removeAll();
        if (unit == null) {
            title = Ui.translate("Unit of measure not found") + " · Bizora";
            setTitle("Unit of measure not found");
            setSubtitle("");
            content().add(Ui.emptyFolder("Unit of measure not found.",
                    "The record may have been removed or the link is incorrect.",
                    new Button(Ui.translate("Back to catalogs"), event -> UI.getCurrent().navigate(ProductCatalogsView.class))));
            return;
        }
        title = unit.name() + " · Bizora";
        setTitle(unit.name());
        setSubtitle(ProductParts.label(unit.type()));
        content().add(Ui.div("product-overview", Ui.properties("Unit of measure",
                Ui.property("Dimension", ProductParts.label(unit.type())),
                Ui.property("Note (optional)", unit.note() == null ? "" : unit.note()))),
                dialogs.conversionContent(unit, this::refresh));
    }

    @Override
    public String getPageTitle() { return title; }
}
