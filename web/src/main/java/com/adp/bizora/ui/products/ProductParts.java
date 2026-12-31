package com.adp.bizora.ui.products;

import com.adp.bizora.products.domain.*;
import com.adp.bizora.ui.component.ColorIcon;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Ui;
import com.vaadin.flow.component.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Arrays;
import java.util.stream.Stream;

public final class ProductParts {
    private ProductParts() {}

    static String label(Enum<?> value) {
        if (value instanceof ProductIdentificationType && List.of("UPC", "RFID", "ISBN", "SKU").contains(value.name())) {
            return value.name();
        }
        String label = value.name().toLowerCase(Locale.ROOT).replace('_', ' ');
        return Ui.translate(Character.toUpperCase(label.charAt(0)) + label.substring(1));
    }

    public static String unitName(Product product, List<UnitOfMeasure> units) {
        return unitName(product.unitOfMeasureId(), units);
    }

    static String unitName(UnitOfMeasureId id, List<UnitOfMeasure> units) {
        return units.stream().filter(unit -> unit.unitId().equals(id)).map(UnitOfMeasure::name)
                .findFirst().orElse(id.value().toString());
    }

    static String productName(ProductId id, List<Product> products) {
        return products.stream().filter(product -> product.productId().equals(id)).map(product -> product.name().value())
                .findFirst().orElse(id.value().toString());
    }

    static String categoryName(ProductCategoryId id, List<ProductCategory> categories) {
        return categories.stream().filter(category -> category.categoryId().equals(id)).map(ProductCategory::name)
                .findFirst().orElse(id.value().toString());
    }

    static String featureName(ProductFeatureId id, List<ProductFeature> features) {
        return features.stream().filter(feature -> feature.featureId().equals(id)).map(ProductFeature::value)
                .findFirst().orElse(id.value().toString());
    }

    public static String codes(Product product) {
        return String.join(", ", product.codes().stream().map(value -> value.code().value()).sorted().toList());
    }

    public static String type(Product product) { return label(product.type()); }

    public static String status(Product product) {
        LocalDate today = LocalDate.now();
        return Ui.translate(product.lifecycle().isAvailableOn(today) ? "Available"
                : product.lifecycle().introductionDate() != null && today.isBefore(product.lifecycle().introductionDate())
                ? "Not introduced" : "Discontinued");
    }

    static String date(LocalDate date, MoneyFormat money) {
        return date == null ? Ui.translate("Not set") : money.date(date);
    }

    static String period(EffectivePeriod period, MoneyFormat money) {
        return (period.start() == null ? Ui.translate("Unbounded") : money.date(period.start())) + " - "
                + (period.end() == null ? Ui.translate("Unbounded") : money.date(period.end()));
    }

    public static Component[] details(Product product, List<UnitOfMeasure> units, MoneyFormat money) {
        return Stream.concat(Arrays.stream(overview(product, units, money)),
                Stream.of(Ui.text("details-hint", "Open a product to manage its details and relationships.")))
                .toArray(Component[]::new);
    }

    static Component[] overview(Product product, List<UnitOfMeasure> units, MoneyFormat money) {
        return new Component[]{
                Ui.detailsHeader(ColorIcon.PACKAGE.create(), product.name().value(), type(product)),
                Ui.properties("Product",
                        Ui.property("Identifiers", codes(product)),
                        Ui.property("Unit of measure", unitName(product, units)),
                        Ui.property("Status", status(product)),
                        Ui.property("Introduction date", date(product.lifecycle().introductionDate(), money)),
                        Ui.property("Discontinuation date", date(product.lifecycle().discontinuationDate(), money)),
                        Ui.property("Support discontinuation date", date(product.lifecycle().supportDiscontinuationDate(), money)),
                        Ui.property("Comment", product.comment() == null ? "" : product.comment())),
                Ui.properties("Relationships",
                        Ui.property("Components", String.valueOf(product.components().size())),
                        Ui.property("Classifications", String.valueOf(product.classifications().size())),
                        Ui.property("Features", String.valueOf(product.features().size())),
                        Ui.property("Prices", String.valueOf(product.prices().size())),
                        Ui.property("Costs", String.valueOf(product.costs().size())),
                        Ui.property("Suppliers", String.valueOf(product.suppliers().size())))};
    }
}
