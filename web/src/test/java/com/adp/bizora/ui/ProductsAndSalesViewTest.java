package com.adp.bizora.ui;

import com.adp.bizora.ui.component.MoneyFormat;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Span;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class ProductsAndSalesViewTest {

    private final MoneyFormat money = new MoneyFormat("IDR", "Rp", "id-ID", 0);

    @Test
    void productsShowCatalogTotalsAndLowStock() {
        ProductsView view = new ProductsView(money);

        assertThat(texts(view)).contains("Everyday Tote", "Rp 380.000", "128", "1 product", "Low stock",
                "5 products", "Example data");

        view.browser.setFilter("notebook");
        assertThat(texts(view)).contains("The Daily Notebook", "1 of 5 products").doesNotContain("Everyday Tote");

        view.browser.select(view.browser.visibleItems().getFirst());
        assertThat(texts(view)).contains("PRD-003", "Stationery", "8");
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
