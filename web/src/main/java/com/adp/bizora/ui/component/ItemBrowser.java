package com.adp.bizora.ui.component;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.contextmenu.ContextMenu;
import com.vaadin.flow.component.contextmenu.MenuItem;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.server.VaadinSession;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Shows items the way Windows File Explorer does: as small or large icons, or a details list with columns.
 * Click an item to select it; double-click it, or press Enter, to open it. Right-click it for its commands.
 *
 * @param <T> the type of item shown
 */
public class ItemBrowser<T> extends Div {

    public enum Mode {
        SMALL_ICONS("Small icons", FluentIcon.SMALL_GRID),
        GRID("Large icons", FluentIcon.GRID),
        LIST("Details", FluentIcon.LIST);

        private final String label;
        private final FluentIcon icon;

        Mode(String label, FluentIcon icon) {
            this.label = label;
            this.icon = icon;
        }

        public String label() {
            return label;
        }

        public FluentIcon icon() {
            return icon;
        }
    }

    /**
     * A column in the details list. Numeric columns are aligned to the right; signed columns also color
     * values that start with "+" or "−" as money in or out.
     */
    public record Column(String header, boolean numeric, boolean signed) {
        public static Column text(String header) {
            return new Column(header, false, false);
        }

        public static Column number(String header) {
            return new Column(header, true, false);
        }

        public static Column signed(String header) {
            return new Column(header, true, true);
        }
    }

    /**
     * How an item looks.
     *
     * @param icon    creates the item's icon
     * @param title   the item's name
     * @param caption a short line under the name in the grid, such as an amount
     * @param badge   an optional highlight, such as "Low stock", or {@code null}
     * @param cells   the item's values in the list view, one per column; the first is shown next to the icon
     */
    public record Entry(Supplier<Component> icon, String title, String caption, String badge, List<String> cells) {
        boolean matches(String query) {
            if (query.isEmpty()) {
                return true;
            }
            List<String> words = new ArrayList<>(cells);
            words.add(title);
            words.add(caption);
            if (badge != null) {
                words.add(badge);
            }
            return words.stream().filter(Objects::nonNull)
                    .anyMatch(word -> word.toLowerCase(Locale.ROOT).contains(query));
        }
    }

    private static final String MODE_ATTRIBUTE = ItemBrowser.class.getName() + ".mode";

    private final String singular;
    private final String plural;
    private final List<Column> columns;
    private final Function<T, Object> key;
    private final Function<T, Entry> describe;
    private final Div items = new Div();
    private final Span status = new Span();
    private final Map<Object, Div> nodes = new LinkedHashMap<>();
    private final List<Consumer<Optional<T>>> selectionListeners = new ArrayList<>();
    private final Map<Mode, Button> modeButtons = new EnumMap<>(Mode.class);
    private ContextMenu itemMenu;
    private List<T> all = List.of();
    private List<T> visible = List.of();
    private String filter = "";
    private Mode mode;
    private boolean modeFixed;
    private T selected;
    private Consumer<T> openHandler;
    private Component emptyState;
    private List<String> groups = List.of();
    private Function<T, String> groupOf;

    public ItemBrowser(String singular, String plural, List<Column> columns,
                       Function<T, Object> key, Function<T, Entry> describe) {
        this.singular = singular;
        this.plural = plural;
        this.columns = columns;
        this.key = key;
        this.describe = describe;
        addClassName("browser");
        items.getElement().setAttribute("role", "listbox");
        items.getElement().setAttribute("aria-label", Ui.translate(capitalize(plural)));
        items.getElement().addEventListener("click", event -> select(null))
                .setFilter("event.target === element");
        items.getElement().addEventListener("contextmenu", event -> select(null))
                .setFilter("event.target === element");
        items.getElement().addEventListener("keydown", event -> select(null))
                .setFilter("event.key === 'Escape'");
        mode = preferredMode();
        add(items);
    }

    /** The view the user prefers for lists that can be switched, for this session. */
    public static Mode preferredMode() {
        Object saved = VaadinSession.getCurrent() == null ? null
                : VaadinSession.getCurrent().getAttribute(MODE_ATTRIBUTE);
        return saved instanceof Mode mode ? mode : Mode.SMALL_ICONS;
    }

    /** Remembers the view the user prefers for this session. Lists created afterwards use it. */
    public static void setPreferredMode(Mode mode) {
        if (VaadinSession.getCurrent() != null) {
            VaadinSession.getCurrent().setAttribute(MODE_ATTRIBUTE, mode);
        }
    }

    public void setItems(List<T> items) {
        all = List.copyOf(items);
        if (selected != null) {
            Object selectedKey = key.apply(selected);
            selected = all.stream().filter(item -> key.apply(item).equals(selectedKey)).findFirst().orElse(null);
        }
        render();
        fireSelection();
    }

    /** Shown instead of the items when there are none at all. */
    public void setEmptyState(Component emptyState) {
        this.emptyState = emptyState;
        render();
    }

    /** Called when an item is opened by double-clicking it or pressing Enter. */
    public void setOpenHandler(Consumer<T> openHandler) {
        this.openHandler = openHandler;
        render();
    }

    /**
     * Shows icons under a heading for each group, in the order given. Groups without items are
     * left out, and so are items whose group isn't listed.
     */
    public void groupBy(List<String> groups, Function<T, String> groupOf) {
        this.groups = List.copyOf(groups);
        this.groupOf = groupOf;
        render();
    }

    public void addSelectionListener(Consumer<Optional<T>> listener) {
        selectionListeners.add(listener);
    }

    public Optional<T> selected() {
        return Optional.ofNullable(selected);
    }

    public List<T> visibleItems() {
        return visible;
    }

    public Mode mode() {
        return mode;
    }

    public void setMode(Mode mode) {
        this.mode = mode;
        if (!modeFixed) {
            setPreferredMode(mode);
        }
        render();
    }

    /** Always shows the items in this mode, ignoring the view the user chose for other pages. */
    public void useOnly(Mode mode) {
        modeFixed = true;
        setMode(mode);
    }

    /**
     * Adds a command to the menu that opens when an item is right-clicked. The item is selected first,
     * so the command can act on the selection.
     */
    public MenuItem addContextAction(String label, FluentIcon icon, Runnable action) {
        if (itemMenu == null) {
            itemMenu = new ContextMenu(items);
            itemMenu.addClassName("app-menu");
        }
        return itemMenu.addItem(menuLabel(icon.create(), label), event -> action.run());
    }

    public void setFilter(String filter) {
        this.filter = filter == null ? "" : filter.strip().toLowerCase(Locale.ROOT);
        render();
        if (selected != null && !visible.contains(selected)) {
            select(null);
        }
    }

    public void select(T item) {
        if (Objects.equals(item, selected)) {
            return;
        }
        selected = item;
        Object selectedKey = item == null ? null : key.apply(item);
        nodes.forEach((nodeKey, node) -> {
            boolean isSelected = nodeKey.equals(selectedKey);
            node.setClassName("selected", isSelected);
            node.getElement().setAttribute("aria-selected", String.valueOf(isSelected));
        });
        updateStatus();
        fireSelection();
    }

    public void open(T item) {
        select(item);
        if (openHandler != null) {
            openHandler.accept(item);
        }
    }

    /** A switch between small icons, large icons, and the details list, for the page header. */
    public Component createViewSwitch() {
        Div group = Ui.div("segmented");
        for (Mode target : Mode.values()) {
            Button button = new Button(target.icon.create(), event -> setMode(target));
            button.addClassName("segment");
            button.setAriaLabel(Ui.translate(target.label));
            button.setTooltipText(Ui.translate(target.label));
            modeButtons.put(target, button);
            group.add(button);
        }
        group.getElement().setAttribute("role", "group");
        group.getElement().setAttribute("aria-label", Ui.translate("View options"));
        updateModeButtons();
        return group;
    }

    /** A search box, for the address bar, that filters the items as you type. */
    public TextField createSearchField(String placeholder) {
        TextField search = new TextField();
        search.setPlaceholder(Ui.translate(placeholder));
        search.setAriaLabel(Ui.translate(placeholder));
        search.setSuffixComponent(FluentIcon.SEARCH.create());
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.EAGER);
        search.addClassName("search-box");
        search.addValueChangeListener(event -> setFilter(event.getValue()));
        return search;
    }

    /** A status bar text such as "3 investors · 1 selected", kept up to date. */
    public Span statusLabel() {
        return status;
    }

    private void render() {
        nodes.clear();
        items.removeAll();
        visible = all.stream().filter(item -> describe.apply(item).matches(filter)).toList();
        items.setClassName(mode == Mode.LIST ? "item-list" : iconGridClass());
        updateModeButtons();
        updateStatus();
        if (all.isEmpty()) {
            items.add(emptyState != null ? emptyState : Ui.emptyFolder("This folder is empty.", "", null));
            return;
        }
        if (visible.isEmpty()) {
            items.add(Ui.emptyFolder(Ui.translate("No {0} match \"{1}\".", Ui.translate(plural), filter),
                    "Check the spelling, or search for something else.", null));
            return;
        }
        if (mode != Mode.LIST && groupOf != null) {
            renderGroups();
            return;
        }
        if (mode == Mode.LIST) {
            Div header = Ui.div("item-row item-head");
            header.getElement().setAttribute("aria-hidden", "true");
            header.getStyle().set("grid-template-columns", gridTemplate());
            columns.forEach(column -> header.add(Ui.text(column.numeric() ? "cell numeric" : "cell", column.header())));
            items.add(header);
        }
        visible.forEach(item -> items.add(node(item)));
    }

    private void renderGroups() {
        items.setClassName("icon-groups");
        for (String group : groups) {
            List<T> members = visible.stream().filter(item -> group.equals(groupOf.apply(item))).toList();
            if (members.isEmpty()) {
                continue;
            }
            Div grid = Ui.div(iconGridClass());
            members.forEach(item -> grid.add(node(item)));
            Div section = Ui.div("icon-group group-" + group.toLowerCase(Locale.ROOT),
                    Ui.text("group-title", Ui.translate("{0} ({1})", Ui.translate(group), members.size())), grid);
            section.getElement().setAttribute("role", "group");
            section.getElement().setAttribute("aria-label", Ui.translate(group));
            items.add(section);
        }
    }

    private Div node(T item) {
        Entry entry = describe.apply(item);
        Div node;
        if (mode != Mode.LIST) {
            node = Ui.div("tile", Ui.div("tile-icon", entry.icon().get()),
                    Ui.text("tile-title", entry.title()), Ui.text("tile-caption", entry.caption()));
            if (entry.badge() != null) {
                node.add(Ui.text("tile-badge", entry.badge()));
            }
        } else {
            node = Ui.div("item-row");
            node.getStyle().set("grid-template-columns", gridTemplate());
            for (int i = 0; i < columns.size(); i++) {
                String value = i < entry.cells().size() ? entry.cells().get(i) : "";
                Span cell = Ui.text(cellClass(columns.get(i), value), value == null ? "" : value);
                if (i == 0) {
                    Div first = Ui.div("cell cell-main", Ui.div("row-icon", entry.icon().get()), cell);
                    if (entry.badge() != null) {
                        first.add(Ui.text("tile-badge", entry.badge()));
                    }
                    node.add(first);
                } else {
                    node.add(cell);
                }
            }
        }
        boolean isSelected = selected != null && key.apply(selected).equals(key.apply(item));
        node.setClassName("selected", isSelected);
        node.getElement().setAttribute("role", "option");
        node.getElement().setAttribute("aria-selected", String.valueOf(isSelected));
        node.getElement().setAttribute("aria-label", Ui.translate("{0}, {1}", Ui.translate(entry.title()),
                Ui.translate(entry.caption())));
        node.getElement().setAttribute("tabindex", "0");
        if (openHandler != null) {
            node.getElement().setAttribute("title", Ui.translate("Double-click to open"));
        }
        node.addClickListener(event -> select(item));
        node.getElement().addEventListener("contextmenu", event -> select(item));
        node.getElement().addEventListener("dblclick", event -> open(item));
        node.getElement().addEventListener("keydown", event -> open(item))
                .setFilter("event.key === 'Enter'");
        node.getElement().addEventListener("keydown", event -> select(item))
                .setFilter("event.key === ' '").preventDefault();
        nodes.put(key.apply(item), node);
        return node;
    }

    private String gridTemplate() {
        StringBuilder template = new StringBuilder("minmax(220px, 2fr)");
        for (int i = 1; i < columns.size(); i++) {
            template.append(" minmax(110px, 1fr)");
        }
        return template.toString();
    }

    private String iconGridClass() {
        return mode == Mode.SMALL_ICONS ? "icon-grid small-icon-grid" : "icon-grid";
    }

    private void updateStatus() {
        String count = filter.isEmpty() || all.isEmpty()
                ? Ui.translate("{0} {1}", all.size(), Ui.translate(all.size() == 1 ? singular : plural))
                : Ui.translate("{0} of {1} {2}", visible.size(), all.size(), Ui.translate(plural));
        status.setText(selected == null ? count : Ui.translate("{0} · 1 selected", count));
    }

    private void updateModeButtons() {
        modeButtons.forEach((target, button) -> {
            button.setClassName("active", mode == target);
            button.getElement().setAttribute("aria-pressed", String.valueOf(mode == target));
        });
    }

    private void fireSelection() {
        selectionListeners.forEach(listener -> listener.accept(Optional.ofNullable(selected)));
    }

    private static String cellClass(Column column, String value) {
        if (!column.numeric()) {
            return "cell";
        }
        if (column.signed() && value != null && value.startsWith("+")) {
            return "cell numeric positive";
        }
        if (column.signed() && value != null && (value.startsWith("−") || value.startsWith("-"))) {
            return "cell numeric negative";
        }
        return "cell numeric";
    }

    private static Div menuLabel(Component icon, String label) {
        return Ui.div("menu-item", Ui.div("menu-icon", icon), Ui.text("", label));
    }

    private static String capitalize(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
