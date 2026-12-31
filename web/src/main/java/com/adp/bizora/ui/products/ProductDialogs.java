package com.adp.bizora.ui.products;

import com.adp.bizora.products.application.ProductService;
import com.adp.bizora.products.application.ProductService.EntryType;
import com.adp.bizora.products.domain.*;
import com.adp.bizora.security.domain.Permission;
import com.adp.bizora.shared.money.Money;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Ui;
import com.adp.bizora.ui.signin.SignedInUser;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.RouteParameters;

import javax.money.Monetary;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.Currency;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;

@org.springframework.stereotype.Component
public class ProductDialogs {
    private final ProductService service;
    private final MoneyFormat money;
    private final SignedInUser user;

    public ProductDialogs(ProductService service, MoneyFormat money, SignedInUser user) {
        this.service = service; this.money = money; this.user = user;
    }

    public void newProduct(Consumer<Product> onSaved) { newProductDialog(onSaved).open(); }

    Dialog newProductDialog(Consumer<Product> onSaved) { return detailsForm(null, onSaved); }

    Dialog newProductDialog(Runnable onSaved) {
        return detailsForm(null, product -> onSaved.run());
    }

    public void editDetails(Product product, Runnable onSaved) {
        detailsForm(product, saved -> onSaved.run()).open();
    }

    private ProductForm detailsForm(Product product, Consumer<Product> onSaved) {
        ProductForm form = new ProductForm(product == null ? "New product" : "Edit details");
        AtomicReference<Product> saved = new AtomicReference<>(product);
        TextField name = text("Name", 120, product == null ? null : product.name().value());
        name.setRequiredIndicatorVisible(true);
        ComboBox<ProductType> type = enumeration("Type", ProductType.values(), product == null ? ProductType.RAW_MATERIAL : product.type());
        List<UnitOfMeasure> units = service.units();
        ComboBox<UnitOfMeasure> unit = choose("Unit of measure", units, UnitOfMeasure::name,
                product == null ? null : units.stream().filter(value -> value.unitId().equals(product.unitOfMeasureId())).findFirst().orElse(null));
        unit.setRequiredIndicatorVisible(true);
        type.setReadOnly(product != null); unit.setReadOnly(product != null);
        ProductLifecycle lifecycle = product == null ? ProductLifecycle.unspecified() : product.lifecycle();
        DatePicker introduction = date("Introduction date", lifecycle.introductionDate());
        DatePicker discontinuation = date("Discontinuation date", lifecycle.discontinuationDate());
        DatePicker support = date("Support discontinuation date", lifecycle.supportDiscontinuationDate());
        TextField comment = text("Comment", 500, product == null ? null : product.comment());
        form.fields(name, Ui.div("form-row", type, unit), introduction, discontinuation, support, comment);
        if (product != null) form.fields(Ui.text("dialog-intro", "Product type and unit are fixed after creation."));
        form.save(() -> {
            ProductLifecycle dates = new ProductLifecycle(introduction.getValue(), discontinuation.getValue(), support.getValue());
            if (product == null) {
                saved.set(service.create(name.getValue(), required(type), required(unit).unitId(), dates, comment.getValue()));
            } else service.revise(product.productId().value(), name.getValue(), dates, comment.getValue());
        }, () -> onSaved.accept(saved.get()));
        return form;
    }

    TabSheet productContent(Product product, Runnable changed, int selected) {
        UUID id = product.productId().value();
        boolean editable = user.may(Permission.PRODUCT_UPDATE);
        List<Product> products = service.products();
        List<UnitOfMeasure> units = service.units();
        List<ProductCategory> categories = service.categories();
        List<ProductFeature> features = service.features();
        TabSheet tabs = new TabSheet();
        tabs.setWidthFull();
        tabs.addClassName("product-tabs");
        tabs.add(Ui.translate("Details"), Ui.div("product-overview", ProductParts.overview(product, units, money)));
        tab(tabs, "Identifiers", product.codes().size(), section("Add identifier", product.codes().stream().sorted(Comparator.comparing(ProductIdentification::id)).toList(),
                value -> value.code().value(), value -> ProductParts.label(value.type()) + note(value.note()),
                value -> identification(id, value, changed), value -> service.removeEntry(id, EntryType.IDENTIFICATION, value.id()),
                editable, changed));
        Div components = section("Add component", product.components().stream().sorted(Comparator.comparing(ProductComponent::id)).toList(),
                value -> ProductParts.productName(value.productId(), products),
                value -> ProductParts.label(value.type()) + " - " + money.numberExact(value.quantity()) + " "
                        + products.stream().filter(item -> item.productId().equals(value.productId()))
                        .map(item -> ProductParts.unitName(item, units)).findFirst().orElse(Ui.translate("Product not found."))
                        + " - " + ProductParts.period(value.period(), money) + note(value.note()),
                value -> component(product, value, products, changed), value -> service.removeEntry(id, EntryType.COMPONENT, value.id()),
                editable && (product.type() == ProductType.FINISHED_GOODS || product.type() == ProductType.SUBASSEMBLY), changed,
                products.stream().anyMatch(candidate -> !candidate.productId().equals(product.productId()))
                        ? null : "Create another product before adding a component.");
        if (product.type() != ProductType.FINISHED_GOODS && product.type() != ProductType.SUBASSEMBLY) {
            components.addComponentAsFirst(Ui.infoBar("Components", "Only finished goods and subassemblies can have components", null));
        }
        tab(tabs, "Components", product.components().size(), components);
        tab(tabs, "Classifications", product.classifications().size(), section("Add classification", product.classifications().stream().sorted(Comparator.comparing(ProductCategoryClassification::id)).toList(),
                value -> ProductParts.categoryName(value.categoryId(), categories),
                value -> ProductParts.period(value.period(), money) + (value.primary() ? " - " + Ui.translate("Primary") : "") + note(value.comment()),
                value -> classification(id, value, categories, changed), value -> service.removeEntry(id, EntryType.CLASSIFICATION, value.id()),
                editable, changed, categories.isEmpty() ? "Create a category in Catalogs first." : null));
        tab(tabs, "Features", product.features().size(), section("Add feature", product.features().stream().sorted(Comparator.comparing(ProductFeatureApplicability::id)).toList(),
                value -> ProductParts.featureName(value.featureId(), features),
                value -> ProductParts.label(value.category()) + " - " + ProductParts.period(value.period(), money),
                value -> feature(id, value, features, changed), value -> service.removeEntry(id, EntryType.FEATURE, value.id()),
                editable, changed, features.isEmpty() ? "Create a feature definition in Catalogs first." : null));
        tab(tabs, "Prices", product.prices().size(), section("Add price", product.prices().stream().sorted(Comparator.comparing(PriceComponent::id)).toList(),
                value -> money.formatExact(value.price()),
                value -> priceDescription(value, categories, features),
                value -> price(id, value, categories, features, changed), value -> service.removeEntry(id, EntryType.PRICE, value.id()),
                editable, changed));
        tab(tabs, "Costs", product.costs().size(), section("Add cost", product.costs().stream().sorted(Comparator.comparing(ProductCost::id)).toList(),
                value -> money.formatExact(value.estimated()),
                value -> ProductParts.label(value.type()) + " - " + ProductParts.period(value.period(), money)
                        + restriction("Geography ID", value.scope().areaId() == null ? null : value.scope().areaId().value())
                        + restriction("Feature", value.scope().featureId() == null ? null : ProductParts.featureName(value.scope().featureId(), features))
                        + restriction("Party ID", value.scope().partyId() == null ? null : value.scope().partyId().value()),
                value -> cost(id, value, features, changed), value -> service.removeEntry(id, EntryType.COST, value.id()),
                editable, changed));
        tab(tabs, "Suppliers", product.suppliers().size(), section("Add supplier", product.suppliers().stream().sorted(Comparator.comparing(ProductSupplier::id)).toList(),
                value -> value.supplierId().value(), value -> ProductParts.period(value.period(), money) + note(value.note()),
                value -> supplier(id, value, changed), value -> service.removeEntry(id, EntryType.SUPPLIER, value.id()),
                editable, changed));
        tabs.setSelectedIndex(selected);
        return tabs;
    }

    public void removeProduct(Product product, Runnable onSaved) {
        confirm(product.name().value(), () -> service.remove(product.productId().value()), onSaved);
    }

    private void identification(UUID product, ProductIdentification value, Runnable changed) {
        ProductForm form = new ProductForm("Identification");
        TextField code = text("Code", 50, value == null ? null : value.code().value());
        ComboBox<ProductIdentificationType> type = enumeration("Identification type", ProductIdentificationType.values(),
                value == null ? ProductIdentificationType.SKU : value.type());
        TextField note = text("Note (optional)", 500, value == null ? null : value.note());
        form.fields(code, type, note);
        form.save(() -> service.put(product, new ProductIdentification(value == null ? UUID.randomUUID() : value.id(),
                new ProductCode(code.getValue()), required(type), note.getValue())), changed);
        form.open();
    }

    private void component(Product product, ProductComponent value, List<Product> products, Runnable changed) {
        ProductForm form = new ProductForm("Component");
        List<Product> candidates = products.stream().filter(item -> !item.productId().equals(product.productId())).toList();
        ComboBox<Product> target = choose("Component product", candidates, item -> item.name().value(),
                value == null ? null : candidates.stream().filter(item -> item.productId().equals(value.productId())).findFirst().orElse(null));
        ComboBox<ProductComponentType> type = enumeration("Relationship type", ProductComponentType.values(),
                value == null ? ProductComponentType.COMPONENT : value.type());
        TextField quantity = number("Quantity per parent unit", value == null ? BigDecimal.ONE : value.quantity());
        TextField note = text("Note (optional)", 500, value == null ? null : value.note());
        form.fields(target, type, quantity, Ui.text("dialog-intro", "Quantity uses the component unit for one unit of the parent product."));
        PeriodFields period = period(form, value == null ? null : value.period());
        form.fields(note);
        form.save(() -> service.put(product.productId().value(), new ProductComponent(value == null ? UUID.randomUUID() : value.id(),
                required(target).productId(), decimal(quantity), required(type), period.value(), note.getValue())), changed);
        form.open();
    }

    private void classification(UUID product, ProductCategoryClassification value, List<ProductCategory> categories, Runnable changed) {
        ProductForm form = new ProductForm("Classification");
        ComboBox<ProductCategory> category = choose("Category", categories, ProductCategory::name,
                value == null ? null : categories.stream().filter(item -> item.categoryId().equals(value.categoryId())).findFirst().orElse(null));
        Checkbox primary = new Checkbox(Ui.translate("Primary"), value != null && value.primary());
        TextField comment = text("Comment", 500, value == null ? null : value.comment());
        form.fields(category, primary);
        PeriodFields period = period(form, value == null ? null : value.period());
        form.fields(comment);
        form.save(() -> service.put(product, new ProductCategoryClassification(value == null ? UUID.randomUUID() : value.id(),
                required(category).categoryId(), period.value(), primary.getValue(), comment.getValue())), changed);
        form.open();
    }

    private void feature(UUID product, ProductFeatureApplicability value, List<ProductFeature> features, Runnable changed) {
        ProductForm form = new ProductForm("Feature applicability");
        ComboBox<ProductFeature> feature = choose("Feature", features, ProductFeature::value,
                value == null ? null : features.stream().filter(item -> item.featureId().equals(value.featureId())).findFirst().orElse(null));
        ComboBox<ProductFeatureCategory> category = enumeration("Feature category", ProductFeatureCategory.values(),
                value == null ? ProductFeatureCategory.STANDARD_FEATURE : value.category());
        form.fields(feature, category);
        PeriodFields period = period(form, value == null ? null : value.period());
        form.save(() -> service.put(product, new ProductFeatureApplicability(value == null ? UUID.randomUUID() : value.id(),
                required(feature).featureId(), period.value(), required(category))), changed);
        form.open();
    }

    private void price(UUID product, PriceComponent value, List<ProductCategory> categories, List<ProductFeature> features, Runnable changed) {
        ProductForm form = new ProductForm("Price");
        ComboBox<Currency> currency = currency(value == null ? null : value.price().currency());
        TextField amount = text("Amount", 80, value == null ? "0" : money.numberExact(value.price().amount()));
        ComboBox<PriceComponentType> type = enumeration("Price type", PriceComponentType.values(),
                value == null ? PriceComponentType.BASE_PRICE : value.type());
        ComboBox<SaleType> sale = enumeration("Sale type", SaleType.values(), value == null ? SaleType.STANDARD_RETAIL_SALES : value.saleType());
        form.fields(Ui.div("form-row", amount, currency), type, sale);
        PeriodFields period = period(form, value == null ? null : value.period());
        PriceScope scope = value == null ? PriceScope.unrestricted() : value.scope();
        TextField area = text("Geography ID", 120, scope.areaId() == null ? null : scope.areaId().value());
        TextField organization = text("Organization ID", 120, scope.organizationId() == null ? null : scope.organizationId().value());
        TextField customer = text("Customer ID", 120, scope.customerId() == null ? null : scope.customerId().value());
        ComboBox<ProductCategory> category = choose("Category restriction", categories, ProductCategory::name,
                categories.stream().filter(item -> item.categoryId().equals(scope.categoryId())).findFirst().orElse(null));
        ComboBox<ProductFeature> feature = choose("Feature restriction", features, ProductFeature::value,
                features.stream().filter(item -> item.featureId().equals(scope.featureId())).findFirst().orElse(null));
        TextField quantityMin = number("Minimum quantity", value == null || value.quantityBreak() == null ? null : value.quantityBreak().min());
        TextField quantityMax = number("Maximum quantity", value == null || value.quantityBreak() == null ? null : value.quantityBreak().max());
        TextField orderMin = number("Minimum order value", value == null || value.orderValue() == null ? null : value.orderValue().min());
        TextField orderMax = number("Maximum order value", value == null || value.orderValue() == null ? null : value.orderValue().max());
        form.fields(Ui.text("form-heading", "Scope restrictions"),
                Ui.text("dialog-intro", "Blank scope fields are unrestricted. Enter both bounds or leave both blank."),
                Ui.text("dialog-intro", "Party and geography IDs are external references, not verified accounts."),
                Ui.div("form-row", area, category), Ui.div("form-row", organization, customer), feature,
                Ui.text("form-heading", "Quantity and order bounds"), Ui.div("form-row", quantityMin, quantityMax),
                Ui.div("form-row", orderMin, orderMax));
        form.save(() -> {
            Currency selected = required(currency);
            service.put(product, new PriceComponent(value == null ? UUID.randomUUID() : value.id(),
                    parseMoney(amount, selected), required(type), period.value(),
                    new PriceScope(area(area), category.getValue() == null ? null : category.getValue().categoryId(),
                            party(organization), party(customer), feature.getValue() == null ? null : feature.getValue().featureId()),
                    quantityMin.isEmpty() && quantityMax.isEmpty() ? null : new QuantityBreak(decimal(quantityMin), decimal(quantityMax)),
                    orderMin.isEmpty() && orderMax.isEmpty() ? null : new OrderValue(decimal(orderMin), decimal(orderMax)), required(sale)));
        }, changed);
        form.open();
    }

    private void cost(UUID product, ProductCost value, List<ProductFeature> features, Runnable changed) {
        ProductForm form = new ProductForm("Cost");
        ComboBox<Currency> currency = currency(value == null ? null : value.estimated().currency());
        TextField amount = text("Estimated amount", 80, value == null ? "0" : money.numberExact(value.estimated().amount()));
        ComboBox<ProductCostType> type = enumeration("Cost type", ProductCostType.values(),
                value == null ? ProductCostType.ESTIMATED_PURCHASE_COST : value.type());
        form.fields(Ui.div("form-row", amount, currency), type);
        PeriodFields period = period(form, value == null ? null : value.period());
        CostScope scope = value == null ? CostScope.unrestricted() : value.scope();
        TextField area = text("Geography ID", 120, scope.areaId() == null ? null : scope.areaId().value());
        TextField party = text("Party ID", 120, scope.partyId() == null ? null : scope.partyId().value());
        ComboBox<ProductFeature> feature = choose("Feature restriction", features, ProductFeature::value,
                features.stream().filter(item -> item.featureId().equals(scope.featureId())).findFirst().orElse(null));
        form.fields(Ui.text("form-heading", "Scope restrictions"),
                Ui.text("dialog-intro", "Blank scope fields are unrestricted."),
                Ui.text("dialog-intro", "Party and geography IDs are external references, not verified accounts."),
                Ui.div("form-row", area, party), feature);
        form.save(() -> service.put(product, new ProductCost(value == null ? UUID.randomUUID() : value.id(),
                parseMoney(amount, required(currency)), required(type), period.value(),
                new CostScope(area(area), feature.getValue() == null ? null : feature.getValue().featureId(), party(party)))), changed);
        form.open();
    }

    private void supplier(UUID product, ProductSupplier value, Runnable changed) {
        ProductForm form = new ProductForm("Supplier");
        TextField supplier = text("Supplier ID", 120, value == null ? null : value.supplierId().value());
        TextField note = text("Note (optional)", 500, value == null ? null : value.note());
        form.fields(Ui.text("dialog-intro", "Party and geography IDs are external references, not verified accounts."), supplier);
        PeriodFields period = period(form, value == null ? null : value.period());
        form.fields(note);
        form.save(() -> service.put(product, new ProductSupplier(value == null ? UUID.randomUUID() : value.id(),
                new PartyId(supplier.getValue()), period.value(), note.getValue())), changed);
        form.open();
    }

    TabSheet catalogContent(Runnable changed, int selected) {
        boolean editable = user.may(Permission.PRODUCT_MANAGE_CATALOGS);
        List<UnitOfMeasure> units = service.units();
        List<ProductCategory> categories = service.categories();
        List<ProductFeature> features = service.features();
        TabSheet tabs = new TabSheet();
        tabs.setWidthFull();
        tabs.addClassName("product-tabs");
        Div unitSection = section("Add unit", units, UnitOfMeasure::name, value -> ProductParts.label(value.type()) + note(value.note()),
                value -> unit(value, changed), value -> service.removeUnit(value.unitId()), editable, changed,
                grid -> grid.addComponentColumn(value -> new Button(Ui.translate("Conversions"),
                        event -> UI.getCurrent().navigate(ProductUnitView.class,
                                new RouteParameters("unitId", value.unitId().value().toString())))));
        tab(tabs, "Units of measure", units.size(), unitSection);
        tab(tabs, "Categories", categories.size(), section("Add category", categories, ProductCategory::name,
                value -> (value.parentId() == null ? Ui.translate("Root category") : ProductParts.categoryName(value.parentId(), categories)) + note(value.note()),
                value -> category(value, categories, changed), value -> service.removeCategory(value.categoryId()), editable, changed));
        tab(tabs, "Feature definitions", features.size(), section("Add feature definition", features, ProductFeature::value,
                value -> ProductParts.label(value.type()) + note(value.note()),
                value -> featureDefinition(value, changed), value -> service.removeFeature(value.featureId()), editable, changed));
        tabs.setSelectedIndex(selected);
        return tabs;
    }

    public void newUnit(Runnable changed) { unit(null, changed); }

    public void editUnit(UnitOfMeasure value, Runnable changed) { unit(value, changed); }

    private void unit(UnitOfMeasure value, Runnable changed) {
        ProductForm form = new ProductForm("Unit of measure");
        TextField name = text("Name", 120, value == null ? null : value.name());
        TextField note = text("Note (optional)", 500, value == null ? null : value.note());
        ComboBox<UOMType> type = enumeration("Dimension", UOMType.values(), value == null ? UOMType.COUNT : value.type());
        form.fields(name, type, note);
        form.save(() -> {
            if (value == null) service.createUnit(name.getValue(), note.getValue(), required(type));
            else service.reviseUnit(value.unitId(), name.getValue(), note.getValue(), required(type));
        }, changed);
        form.open();
    }

    private void category(ProductCategory value, List<ProductCategory> categories, Runnable changed) {
        ProductForm form = new ProductForm("Category");
        TextField name = text("Name", 120, value == null ? null : value.name());
        TextField note = text("Note (optional)", 500, value == null ? null : value.note());
        ComboBox<ProductCategory> parent = choose("Parent category", categories.stream()
                .filter(item -> value == null || !item.categoryId().equals(value.categoryId())).toList(), ProductCategory::name,
                value == null ? null : categories.stream().filter(item -> item.categoryId().equals(value.parentId())).findFirst().orElse(null));
        form.fields(name, parent, note);
        form.save(() -> service.saveCategory(new ProductCategory(value == null ? new ProductCategoryId(UUID.randomUUID()) : value.categoryId(),
                name.getValue(), note.getValue(), parent.getValue() == null ? null : parent.getValue().categoryId())), changed);
        form.open();
    }

    private void featureDefinition(ProductFeature value, Runnable changed) {
        ProductForm form = new ProductForm("Feature definition");
        TextField feature = text("Feature value", 120, value == null ? null : value.value());
        TextField note = text("Note (optional)", 500, value == null ? null : value.note());
        ComboBox<ProductFeatureType> type = enumeration("Feature type", ProductFeatureType.values(), value == null ? ProductFeatureType.OTHER : value.type());
        form.fields(feature, type, note);
        form.save(() -> service.saveFeature(new ProductFeature(value == null ? new ProductFeatureId(UUID.randomUUID()) : value.featureId(),
                feature.getValue(), note.getValue(), required(type))), changed);
        form.open();
    }

    Div conversionContent(UnitOfMeasure unit, Runnable changed) {
        UnitOfMeasureId id = unit.unitId();
        List<UnitOfMeasure> units = service.units();
        List<UnitOfMeasure> available = conversionTargets(unit, units, true);
        return Ui.div("product-conversions", Ui.infoBar("Conversions",
                "Direct conversion multiplies by the factor. Reverse and chained conversions are not automatic.", null),
                section("Add conversion", unit.factors().stream().sorted(Comparator.comparing(value -> value.targetId().value())).toList(),
                        value -> ProductParts.unitName(value.targetId(), units), value -> money.numberExact(value.factor()),
                        value -> {
                            ProductForm form = new ProductForm("Conversion");
                            List<UnitOfMeasure> targets = value == null ? available : conversionTargets(unit, units, false);
                            ComboBox<UnitOfMeasure> target = choose("Target unit", targets, UnitOfMeasure::name,
                                    value == null ? null : targets.stream().filter(item -> item.unitId().equals(value.targetId())).findFirst().orElse(null));
                            target.setReadOnly(value != null);
                            TextField factor = number("Conversion factor", value == null ? BigDecimal.ONE : value.factor());
                            form.fields(target, factor);
                            form.save(() -> {
                                if (value == null) service.addFactor(id, required(target).unitId(), decimal(factor));
                                else service.putFactor(id, required(target).unitId(), decimal(factor));
                            }, changed);
                            form.open();
                        }, value -> service.removeFactor(id, value.targetId()),
                        user.may(Permission.PRODUCT_MANAGE_CATALOGS), changed,
                        available.isEmpty() ? "Create another unit of this dimension before adding a conversion." : null));
    }

    private static List<UnitOfMeasure> conversionTargets(UnitOfMeasure unit, List<UnitOfMeasure> units, boolean newOnly) {
        return units.stream().filter(target -> target.type() == unit.type() && !target.unitId().equals(unit.unitId()))
                .filter(target -> !newOnly || unit.factors().stream().noneMatch(existing -> existing.targetId().equals(target.unitId()))).toList();
    }

    private <T> Div section(String addLabel, List<T> entries, Function<T, String> name, Function<T, String> description,
                            Consumer<T> edit, Consumer<T> remove, boolean editable, Runnable changed) {
        return section(addLabel, entries, name, description, edit, remove, editable, changed, grid -> {});
    }

    private <T> Div section(String addLabel, List<T> entries, Function<T, String> name, Function<T, String> description,
                            Consumer<T> edit, Consumer<T> remove, boolean editable, Runnable changed, String prerequisite) {
        return section(addLabel, entries, name, description, edit, remove, editable, changed, grid -> {}, prerequisite);
    }

    private <T> Div section(String addLabel, List<T> entries, Function<T, String> name, Function<T, String> description,
                            Consumer<T> edit, Consumer<T> remove, boolean editable, Runnable changed,
                            Consumer<Grid<T>> extraColumns) {
        return section(addLabel, entries, name, description, edit, remove, editable, changed, extraColumns, null);
    }

    private <T> Div section(String addLabel, List<T> entries, Function<T, String> name, Function<T, String> description,
                            Consumer<T> edit, Consumer<T> remove, boolean editable, Runnable changed,
                            Consumer<Grid<T>> extraColumns, String prerequisite) {
        Grid<T> grid = new Grid<>();
        grid.addThemeVariants(GridVariant.LUMO_WRAP_CELL_CONTENT);
        grid.addColumn(name::apply).setHeader(Ui.translate("Name")).setAutoWidth(true);
        grid.addColumn(description::apply).setHeader(Ui.translate("Details")).setFlexGrow(2);
        grid.setItems(entries);
        grid.setHeight("clamp(280px, 55vh, 640px)");
        grid.setWidthFull();
        extraColumns.accept(grid);
        if (editable) {
            grid.addComponentColumn(value -> {
                Button editButton = new Button(Ui.translate("Edit"), event -> edit.accept(value));
                editButton.setAriaLabel(Ui.translate("Edit {0}", name.apply(value)));
                Button removeButton = new Button(Ui.translate("Remove"),
                        event -> confirm(name.apply(value), () -> remove.accept(value), changed));
                removeButton.setAriaLabel(Ui.translate("Remove {0}", name.apply(value)));
                return Ui.div("product-row-actions", editButton, removeButton);
            })
                    .setHeader(Ui.translate("Actions")).setAutoWidth(true).setFlexGrow(0);
        }
        Button add = new Button(Ui.translate(addLabel), event -> edit.accept(null));
        add.addClassName("accent-button");
        add.setVisible(editable);
        add.setEnabled(prerequisite == null);
        if (prerequisite != null) add.setTooltipText(Ui.translate(prerequisite));
        Div section = Ui.div("product-section", Ui.div("product-section-tools",
                Ui.text("product-record-count", Ui.translate(entries.size() == 1 ? "{0} record" : "{0} records", entries.size())), add), grid);
        if (entries.isEmpty()) {
            grid.setVisible(false);
            section.add(Ui.emptyFolder("No records yet.",
                    editable ? "Use the add action above to create a record." : "No saved records in this section.", null));
        }
        if (prerequisite != null && editable) {
            section.addComponentAsFirst(Ui.infoBar("Setup needed", prerequisite, null));
        }
        return section;
    }

    private static void confirm(String name, Runnable operation, Runnable changed) {
        ProductForm form = new ProductForm("Remove");
        form.fields(Ui.text("dialog-intro", Ui.translate("Remove {0}?", name)),
                Ui.text("dialog-intro", "This cannot be undone. Referenced records cannot be removed."));
        form.save("Remove", operation, changed);
        form.open();
    }

    private static void tab(TabSheet tabs, String label, int count, Component content) {
        tabs.add(Ui.translate("{0} ({1})", Ui.translate(label), count), content);
    }

    private static TextField text(String label, int max, String value) {
        TextField field = new TextField(Ui.translate(label));
        field.setMaxLength(max);
        if (value != null) field.setValue(value);
        return field;
    }

    private TextField number(String label, BigDecimal value) {
        return text(label, 80, value == null ? null : money.numberExact(value));
    }

    private BigDecimal decimal(TextField field) {
        return money.parseExact(field.getValue(), money.defaultCurrency()).getNumber().numberValueExact(BigDecimal.class);
    }

    private Money parseMoney(TextField field, Currency currency) {
        return new Money(money.parseExact(field.getValue(), Monetary.getCurrency(currency.getCurrencyCode()))
                .getNumber().numberValueExact(BigDecimal.class), currency);
    }

    private ComboBox<Currency> currency(Currency value) {
        return choose("Currency", Currency.getAvailableCurrencies().stream()
                .filter(currency -> currency.getDefaultFractionDigits() >= 0)
                .sorted(Comparator.comparing(Currency::getCurrencyCode)).toList(), Currency::getCurrencyCode,
                value == null ? Currency.getInstance(money.defaultCurrency().getCurrencyCode()) : value);
    }

    private static <T> ComboBox<T> choose(String label, List<T> items, Function<T, String> describe, T value) {
        ComboBox<T> field = new ComboBox<>(Ui.translate(label));
        field.setItems(items);
        field.setItemLabelGenerator(describe::apply);
        field.setClearButtonVisible(true);
        if (value != null) field.setValue(value);
        return field;
    }

    private static <T extends Enum<T>> ComboBox<T> enumeration(String label, T[] values, T value) {
        ComboBox<T> field = choose(label, List.of(values), ProductParts::label, value);
        field.setRequiredIndicatorVisible(true);
        return field;
    }

    private static <T> T required(ComboBox<T> field) {
        if (field.getValue() == null) throw new IllegalArgumentException("Complete all required fields.");
        return field.getValue();
    }

    private static DatePicker date(String label, java.time.LocalDate value) {
        DatePicker field = new DatePicker(Ui.translate(label));
        if (value != null) field.setValue(value);
        return field;
    }

    private static PeriodFields period(ProductForm form, EffectivePeriod period) {
        DatePicker start = date("Effective from", period == null ? null : period.start());
        DatePicker end = date("Effective through", period == null ? null : period.end());
        form.fields(Ui.div("form-row", start, end), Ui.text("dialog-intro", "Blank dates are unbounded; end dates are inclusive."));
        return new PeriodFields(start, end);
    }

    private record PeriodFields(DatePicker start, DatePicker end) {
        EffectivePeriod value() { return new EffectivePeriod(start.getValue(), end.getValue()); }
    }

    private static String note(String note) { return note == null ? "" : " - " + note; }

    private String priceDescription(PriceComponent price, List<ProductCategory> categories, List<ProductFeature> features) {
        PriceScope scope = price.scope();
        return ProductParts.label(price.type()) + " - " + ProductParts.label(price.saleType())
                + " - " + ProductParts.period(price.period(), money)
                + restriction("Geography ID", scope.areaId() == null ? null : scope.areaId().value())
                + restriction("Category", scope.categoryId() == null ? null : ProductParts.categoryName(scope.categoryId(), categories))
                + restriction("Organization ID", scope.organizationId() == null ? null : scope.organizationId().value())
                + restriction("Customer ID", scope.customerId() == null ? null : scope.customerId().value())
                + restriction("Feature", scope.featureId() == null ? null : ProductParts.featureName(scope.featureId(), features))
                + (price.quantityBreak() == null ? "" : restriction("Quantity", money.numberExact(price.quantityBreak().min())
                        + " - " + money.numberExact(price.quantityBreak().max())))
                + (price.orderValue() == null ? "" : restriction("Order value", money.numberExact(price.orderValue().min())
                        + " - " + money.numberExact(price.orderValue().max())));
    }

    private static String restriction(String label, String value) {
        return value == null ? "" : " - " + Ui.translate(label) + ": " + value;
    }
    private static PartyId party(TextField field) { return field.isEmpty() ? null : new PartyId(field.getValue()); }
    private static GeographicAreaId area(TextField field) { return field.isEmpty() ? null : new GeographicAreaId(field.getValue()); }
}
