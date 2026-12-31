package com.adp.bizora.ui;

import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.products.application.ProductService;
import com.adp.bizora.products.domain.*;
import com.adp.bizora.security.domain.Permission;
import com.adp.bizora.ui.products.ProductDialogs;
import com.adp.bizora.ui.products.ProductView;
import com.adp.bizora.ui.signin.SignedInUser;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Span;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import com.vaadin.flow.router.RouteParameters;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ProductsAndSalesViewTest {

    private final MoneyFormat money = new MoneyFormat("IDR", "Rp", "id-ID", 0);

    @Test
    void productsBrowseAndRefreshSavedCatalogWithoutInventingStockOrPrices() {
        ProductService service = mock(ProductService.class);
        ProductDialogs dialogs = mock(ProductDialogs.class);
        SignedInUser user = mock(SignedInUser.class);
        UnitOfMeasure unit = UnitOfMeasure.create(new UnitOfMeasureId(UUID.randomUUID()), "Piece", null, UOMType.COUNT);
        Product product = Product.create(new ProductId(UUID.randomUUID()), new ProductName("Saved tote"), ProductType.FINISHED_GOODS, unit.unitId());
        product.addIdentification(new ProductIdentification(UUID.randomUUID(), new ProductCode("SAVED-001"), ProductIdentificationType.SKU, null));
        when(service.units()).thenReturn(List.of(unit));
        when(service.products()).thenReturn(List.of(product));
        when(user.may(Permission.PRODUCT_CREATE)).thenReturn(true);
        ProductsView view = new ProductsView(service, money, dialogs, user);
        assertThat(texts(view)).contains("Saved tote", "Finished goods - Piece", "1 product")
                .doesNotContain("Everyday Tote", "Example data", "Low stock");
        view.browser.setFilter("saved-001");
        assertThat(view.browser.visibleItems()).containsExactly(product);
        view.browser.select(product);
        assertThat(texts(view)).contains("SAVED-001", "Relationships", "Prices", "Components");
        UI ui = mock(UI.class);
        UI.setCurrent(ui);
        try {
            view.browser.open(product);
            ArgumentCaptor<RouteParameters> parameters = ArgumentCaptor.forClass(RouteParameters.class);
            verify(ui).navigate(eq(ProductView.class), parameters.capture());
            assertThat(parameters.getValue().get("productId")).contains(product.productId().value().toString());
        } finally { UI.setCurrent(null); }
        product.reviseDetails(new ProductName("Updated tote"), ProductLifecycle.unspecified(), "New details");
        view.refresh();
        assertThat(texts(view)).contains("Updated tote", "New details");
    }

    @Test
    void viewOnlyUsersSeeNoProductMutationsAndNoSampleRecords() {
        ProductService service = mock(ProductService.class);
        when(service.products()).thenReturn(List.of());
        when(service.units()).thenReturn(List.of());
        ProductsView view = new ProductsView(service, money, mock(ProductDialogs.class), mock(SignedInUser.class));
        assertThat(texts(view)).doesNotContain("Everyday Tote", "Example data");
        assertThat(descendants(view).filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> List.of("New product", "Remove").contains(button.getText())))
                .allMatch(button -> !button.isVisible());
    }

    @Test
    void emptyCatalogOffersUnitSetupInsteadOfAnUnexplainedDisabledCreateButton() {
        ProductService service = mock(ProductService.class);
        ProductDialogs dialogs = mock(ProductDialogs.class);
        SignedInUser user = mock(SignedInUser.class);
        when(user.may(Permission.PRODUCT_CREATE)).thenReturn(true);
        when(user.may(Permission.PRODUCT_MANAGE_CATALOGS)).thenReturn(true);
        when(service.products()).thenReturn(List.of());
        when(service.units()).thenReturn(List.of());
        ProductsView view = new ProductsView(service, money, dialogs, user);
        Button setup = descendants(view).filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> button.getText().equals("Create unit of measure")).findFirst().orElseThrow();
        assertThat(setup.isVisible()).isTrue();
        setup.click();
        verify(dialogs).newUnit(any(Runnable.class));
        assertThat(descendants(view).filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> button.getText().equals("New product"))).allMatch(button -> !button.isEnabled());
        when(service.units()).thenReturn(List.of(UnitOfMeasure.create(new UnitOfMeasureId(UUID.randomUUID()), "Piece", null, UOMType.COUNT)));
        view.refresh();
        assertThat(descendants(view).filter(component -> component.getElement().getClassList().contains("product-setup")))
                .allMatch(component -> !component.isVisible());
        assertThat(descendants(view).filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> button.getText().equals("New product"))).allMatch(Button::isEnabled);
    }

    @Test
    void productSearchUsesTranslatedTypeAndStatus() {
        UI ui = new UI();
        ui.setLocale(java.util.Locale.forLanguageTag("id-ID"));
        UI.setCurrent(ui);
        try {
            ProductService service = mock(ProductService.class);
            UnitOfMeasure unit = UnitOfMeasure.create(new UnitOfMeasureId(UUID.randomUUID()), "Kilogram", null, UOMType.MASS);
            Product product = Product.create(new ProductId(UUID.randomUUID()), new ProductName("Canvas"), ProductType.RAW_MATERIAL, unit.unitId());
            when(service.units()).thenReturn(List.of(unit));
            when(service.products()).thenReturn(List.of(product));
            ProductsView view = new ProductsView(service, money, mock(ProductDialogs.class), mock(SignedInUser.class));
            view.browser.setFilter("bahan baku");
            assertThat(view.browser.visibleItems()).containsExactly(product);
            view.browser.setFilter("tersedia");
            assertThat(view.browser.visibleItems()).containsExactly(product);
        } finally { UI.setCurrent(null); }
    }

    @Test
    void salesShowOrdersAndTotals() {
        SalesView view = new SalesView(money);

        assertThat(texts(view)).contains("Order #1048", "Rp 2.160.000", "Rp 540.000", "4 orders");

        view.browser.setFilter("in person");
        assertThat(texts(view)).contains("Order #1046").doesNotContain("Order #1048");
    }

    private static List<String> texts(Component root) {
        return descendants(root).filter(Span.class::isInstance).map(component -> ((Span) component).getText()).toList();
    }

    private static Stream<Component> descendants(Component root) {
        return Stream.concat(Stream.of(root), root.getChildren().flatMap(ProductsAndSalesViewTest::descendants));
    }
}
