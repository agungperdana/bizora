package com.adp.bizora.ui.products;

import com.adp.bizora.products.application.ProductService;
import com.adp.bizora.products.domain.*;
import com.adp.bizora.security.domain.Permission;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.signin.SignedInUser;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.RouteParameters;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ProductPagesTest {
    private final ProductService service = mock(ProductService.class);
    private final SignedInUser user = mock(SignedInUser.class);
    private final ProductDialogs dialogs = new ProductDialogs(service, new MoneyFormat("IDR", "Rp", "id-ID", 0), user);
    private final UnitOfMeasure unit = UnitOfMeasure.create(new UnitOfMeasureId(UUID.randomUUID()), "Piece", "Counted separately", UOMType.COUNT);

    @Test
    void productPageLoadsDeepLinksAndPreservesTheActiveTabAfterChanges() {
        Product product = Product.create(new ProductId(UUID.randomUUID()), new ProductName("Tote"), ProductType.FINISHED_GOODS, unit.unitId());
        when(service.product(product.productId().value())).thenReturn(Optional.of(product));
        when(service.units()).thenReturn(List.of(unit));
        when(service.products()).thenReturn(List.of(product));
        when(service.categories()).thenReturn(List.of());
        when(service.features()).thenReturn(List.of());
        when(user.may(Permission.PRODUCT_UPDATE)).thenReturn(true);
        ProductView page = new ProductView(service, dialogs, user);
        page.beforeEnter(event("productId", product.productId().value().toString()));
        assertThat(page.getPageTitle()).isEqualTo("Tote · Bizora");
        assertThat(texts(page)).contains("Tote", "Piece", "Relationships", "No records yet.");
        assertThat(tabs(page).getTabCount()).isEqualTo(8);
        tabs(page).setSelectedIndex(4);
        product.addIdentification(new ProductIdentification(UUID.randomUUID(), new ProductCode("BAG-001"), ProductIdentificationType.SKU, null));
        page.refresh();
        assertThat(tabs(page).getSelectedIndex()).isEqualTo(4);
        assertThat(tabs(page).getTabAt(1).getElement().getText()).isEqualTo("Identifiers (1)");
        assertThat(buttons(page, "Edit details")).allMatch(Button::isEnabled);
    }

    @Test
    void malformedAndDeletedProductLinksShowAnExplicitEmptyStateAndDisableMutations() {
        when(user.may(Permission.PRODUCT_UPDATE)).thenReturn(true);
        when(user.may(Permission.PRODUCT_REMOVE)).thenReturn(true);
        ProductView page = new ProductView(service, dialogs, user);
        page.beforeEnter(event("productId", "not-an-id"));
        verify(service, never()).product(any());
        assertThat(texts(page)).contains("Product not found.", "The record may have been removed or the link is incorrect.");
        assertThat(buttons(page, "Edit details")).allMatch(button -> !button.isEnabled());
        assertThat(buttons(page, "Remove")).allMatch(button -> !button.isEnabled());
        UUID deleted = UUID.randomUUID();
        when(service.product(deleted)).thenReturn(Optional.empty());
        page.beforeEnter(event("productId", deleted.toString()));
        assertThat(page.getPageTitle()).isEqualTo("Product not found · Bizora");
    }

    @Test
    void catalogPagesKeepSelectionAndGiveViewOnlyUsersReadOnlyActions() {
        when(service.units()).thenReturn(List.of(unit));
        when(service.categories()).thenReturn(List.of());
        when(service.features()).thenReturn(List.of());
        ProductCatalogsView page = new ProductCatalogsView(dialogs);
        assertThat(tabs(page).getTabCount()).isEqualTo(3);
        tabs(page).setSelectedIndex(2);
        ProductFeature feature = new ProductFeature(new ProductFeatureId(UUID.randomUUID()), "Blue", null, ProductFeatureType.COLOR);
        when(service.features()).thenReturn(List.of(feature));
        page.refresh();
        assertThat(tabs(page).getSelectedIndex()).isEqualTo(2);
        assertThat(tabs(page).getTabAt(2).getElement().getText()).isEqualTo("Feature definitions (1)");
        assertThat(descendants(page).filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> button.getText().startsWith("Add "))).allMatch(button -> !button.isVisible());
    }

    @Test
    void unitPagesShowDefinitionAndConversionsAndRejectMissingLinks() {
        when(service.units()).thenReturn(List.of(unit));
        ProductUnitView page = new ProductUnitView(service, dialogs, user);
        page.beforeEnter(event("unitId", unit.unitId().value().toString()));
        assertThat(page.getPageTitle()).isEqualTo("Piece · Bizora");
        assertThat(texts(page)).contains("Counted separately", "Conversions", "No records yet.");
        assertThat(buttons(page, "Edit details")).allMatch(button -> !button.isVisible());
        page.beforeEnter(event("unitId", UUID.randomUUID().toString()));
        assertThat(texts(page)).contains("Unit of measure not found.");
        page.beforeEnter(event("unitId", "bad-link"));
        assertThat(page.getPageTitle()).isEqualTo("Unit of measure not found · Bizora");
    }

    private static BeforeEnterEvent event(String key, String value) {
        BeforeEnterEvent event = mock(BeforeEnterEvent.class);
        when(event.getRouteParameters()).thenReturn(new RouteParameters(key, value));
        return event;
    }

    private static TabSheet tabs(Component page) {
        return descendants(page).filter(TabSheet.class::isInstance).map(TabSheet.class::cast).findFirst().orElseThrow();
    }

    private static List<Button> buttons(Component page, String label) {
        return descendants(page).filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> button.getText().equals(label)).toList();
    }

    private static List<String> texts(Component component) {
        return descendants(component).filter(Span.class::isInstance).map(Span.class::cast).map(Span::getText).toList();
    }

    private static Stream<Component> descendants(Component component) {
        return Stream.concat(Stream.of(component), component.getChildren().flatMap(ProductPagesTest::descendants));
    }
}
