package com.adp.bizora.ui.products;

import com.adp.bizora.products.application.ProductService;
import com.adp.bizora.products.domain.*;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.signin.SignedInUser;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.component.textfield.TextField;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ProductDialogsTest {
    private final ProductService service = mock(ProductService.class);
    private final SignedInUser user = mock(SignedInUser.class);
    private final MoneyFormat money = new MoneyFormat("IDR", "Rp", "id-ID", 0);
    private final ProductDialogs dialogs = new ProductDialogs(service, money, user);
    private final UnitOfMeasure unit = UnitOfMeasure.create(new UnitOfMeasureId(UUID.randomUUID()), "Piece", null, UOMType.COUNT);

    @Test
    void productCreationSavesChosenUnitAndRejectsMissingRequiredValuesAndInvalidDates() {
        when(service.units()).thenReturn(List.of(unit));
        AtomicInteger saved = new AtomicInteger();
        Dialog dialog = dialogs.newProductDialog(saved::incrementAndGet);
        field(dialog, "Name").setValue("Tote");
        save(dialog).click();
        verify(service, never()).create(anyString(), any(), any(), any(), any());
        assertThat(texts(dialog)).contains("Complete all required fields.");
        ComboBox<?> units = descendants(dialog).filter(ComboBox.class::isInstance).map(ComboBox.class::cast)
                .filter(combo -> combo.getLabel().equals("Unit of measure")).findFirst().orElseThrow();
        selectFirst(units);
        date(dialog, "Introduction date").setValue(LocalDate.of(2026, 2, 1));
        date(dialog, "Discontinuation date").setValue(LocalDate.of(2026, 1, 1));
        save(dialog).click();
        assertThat(texts(dialog)).contains("Product lifecycle dates must be in chronological order");
        verify(service, never()).create(anyString(), any(), any(), any(), any());
        date(dialog, "Discontinuation date").setValue(LocalDate.of(2026, 3, 1));
        save(dialog).click();
        verify(service).create(eq("Tote"), eq(ProductType.RAW_MATERIAL), eq(unit.unitId()), eq(new ProductLifecycle(
                LocalDate.of(2026, 2, 1), LocalDate.of(2026, 3, 1), null)), eq(""));
        assertThat(saved).hasValue(1);
    }

    private static <T> void selectFirst(ComboBox<T> field) {
        field.setValue(field.getListDataView().getItems().findFirst().orElseThrow());
    }

    @Test
    void fullProductEditorShowsAllTabsAndCatalogsExposeReadOnlyConversions() {
        Product product = Product.create(new ProductId(UUID.randomUUID()), new ProductName("Saved product"), ProductType.FINISHED_GOODS, unit.unitId());
        when(service.products()).thenReturn(List.of(product));
        when(service.units()).thenReturn(List.of(unit));
        when(service.categories()).thenReturn(List.of());
        when(service.features()).thenReturn(List.of());
        TabSheet tabs = dialogs.productContent(product, () -> {}, 0);
        assertThat(tabs.getTabCount()).isEqualTo(8);
        assertThat(descendants(tabs).filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> button.getText().startsWith("Add ")))
                .allMatch(button -> !button.isVisible());
        assertThat(dialogs.catalogContent(() -> {}, 0).getTabCount()).isEqualTo(3);
        assertThat(texts(tabs)).contains("No records yet.", "No saved records in this section.");
    }

    @Test
    void successfulCreationReturnsTheSavedProductForNavigation() {
        when(service.units()).thenReturn(List.of(unit));
        Product product = Product.create(new ProductId(UUID.randomUUID()), new ProductName("Tote"), ProductType.RAW_MATERIAL, unit.unitId());
        when(service.create(eq("Tote"), any(), any(), any(), any())).thenReturn(product);
        AtomicReference<Product> saved = new AtomicReference<>();
        Dialog dialog = dialogs.newProductDialog(saved::set);
        field(dialog, "Name").setValue("Tote");
        ComboBox<?> units = descendants(dialog).filter(ComboBox.class::isInstance).map(ComboBox.class::cast)
                .filter(combo -> combo.getLabel().equals("Unit of measure")).findFirst().orElseThrow();
        selectFirst(units);
        save(dialog).click();
        assertThat(saved).hasValue(product);
    }

    @Test
    void validationAndProductTypeLabelsUseIndonesian() {
        UI ui = new UI();
        ui.setLocale(java.util.Locale.forLanguageTag("id-ID"));
        UI.setCurrent(ui);
        try {
            when(service.units()).thenReturn(List.of(unit));
            Dialog dialog = dialogs.newProductDialog(() -> {});
            footer(dialog, "Simpan").click();
            assertThat(texts(dialog)).contains("Lengkapi semua kolom wajib.");
            assertThat(ProductParts.label(ProductType.SUBASSEMBLY)).isEqualTo("Barang setengah jadi");
            assertThat(ProductParts.label(ProductCostType.ESTIMATED_MATERIAL_COST)).isEqualTo("Estimasi biaya bahan");
        } finally { UI.setCurrent(null); }
    }

    private static TextField field(Dialog dialog, String label) {
        return descendants(dialog).filter(TextField.class::isInstance).map(TextField.class::cast)
                .filter(field -> field.getLabel().equals(label)).findFirst().orElseThrow();
    }

    private static DatePicker date(Dialog dialog, String label) {
        return descendants(dialog).filter(DatePicker.class::isInstance).map(DatePicker.class::cast)
                .filter(field -> field.getLabel().equals(label)).findFirst().orElseThrow();
    }

    private static Button save(Dialog dialog) { return footer(dialog, "Save"); }
    private static Button footer(Dialog dialog, String text) {
        return dialog.getFooter().getElement().getChildren().map(element -> element.getComponent().orElse(null))
                .filter(Button.class::isInstance).map(Button.class::cast).filter(button -> button.getText().equals(text)).findFirst().orElseThrow();
    }

    private static List<String> texts(Component component) {
        return descendants(component).filter(Span.class::isInstance).map(Span.class::cast).map(Span::getText).toList();
    }

    private static Stream<Component> descendants(Component component) {
        return Stream.concat(Stream.of(component), component.getChildren().flatMap(ProductDialogsTest::descendants));
    }
}
