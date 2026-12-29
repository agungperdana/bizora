package com.adp.bizora.ui.component;

import com.adp.bizora.ui.component.ItemBrowser.Column;
import com.adp.bizora.ui.component.ItemBrowser.Mode;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Span;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class ItemBrowserTest {

    record Fruit(String id, String name, int count) {
    }

    private static final Fruit APPLE = new Fruit("a", "Apple", 3);
    private static final Fruit BANANA = new Fruit("b", "Banana", 5);
    private static final Fruit CHERRY = new Fruit("c", "Cherry", 0);

    private final List<Optional<Fruit>> selections = new ArrayList<>();
    private final List<Fruit> opened = new ArrayList<>();
    private final ItemBrowser<Fruit> browser = new ItemBrowser<>("fruit", "fruits",
            List.of(Column.text("Name"), Column.number("Count")), Fruit::id,
            fruit -> new ItemBrowser.Entry(() -> new Span("icon"), fruit.name(), fruit.count() + " left",
                    fruit.count() == 0 ? "Sold out" : null, List.of(fruit.name(), String.valueOf(fruit.count()))));

    ItemBrowserTest() {
        browser.setItems(List.of(APPLE, BANANA, CHERRY));
        browser.addSelectionListener(selections::add);
        browser.setOpenHandler(opened::add);
    }

    @Test
    void selectsAndOpensItems() {
        browser.select(BANANA);
        assertThat(browser.selected()).contains(BANANA);
        assertThat(browser.statusLabel().getText()).isEqualTo("3 fruits · 1 selected");
        assertThat(selections).containsExactly(Optional.of(BANANA));

        browser.open(APPLE);
        assertThat(opened).containsExactly(APPLE);
        assertThat(browser.selected()).contains(APPLE);

        browser.select(null);
        assertThat(browser.statusLabel().getText()).isEqualTo("3 fruits");
    }

    @Test
    void filtersAndDropsASelectionThatIsNoLongerVisible() {
        browser.select(APPLE);
        browser.setFilter("  SOLD out ");

        assertThat(browser.visibleItems()).containsExactly(CHERRY);
        assertThat(browser.selected()).isEmpty();
        assertThat(browser.statusLabel().getText()).isEqualTo("1 of 3 fruits");

        browser.setFilter("kiwi");
        assertThat(texts(browser)).contains("No fruits match \"kiwi\".");
    }

    @Test
    void keepsTheSelectionWhenItemsAreRefreshed() {
        browser.select(BANANA);
        Fruit fewerBananas = new Fruit("b", "Banana", 4);

        browser.setItems(List.of(APPLE, fewerBananas));

        assertThat(browser.selected()).contains(fewerBananas);
        assertThat(texts(browser)).contains("4 left");
    }

    @Test
    void switchesBetweenIconsAndAListWithColumns() {
        assertThat(browser.mode()).isEqualTo(Mode.GRID);
        assertThat(texts(browser)).doesNotContain("Count");

        browser.setMode(Mode.LIST);

        assertThat(browser.mode()).isEqualTo(Mode.LIST);
        assertThat(texts(browser)).contains("Name", "Count", "Apple", "3", "Sold out");
    }

    private static List<String> texts(Component root) {
        return descendants(root).filter(Span.class::isInstance).map(component -> ((Span) component).getText()).toList();
    }

    private static Stream<Component> descendants(Component root) {
        return Stream.concat(Stream.of(root), root.getChildren().flatMap(ItemBrowserTest::descendants));
    }
}
