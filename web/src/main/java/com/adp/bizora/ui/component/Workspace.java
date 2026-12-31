package com.adp.bizora.ui.component;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.KeyModifier;
import com.vaadin.flow.component.Shortcuts;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Nav;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.server.VaadinSession;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * A page in Bizora's window. It provides the address bar (back, forward, up, refresh, location, and
 * search) and a content sheet with a page header, the content, an optional details pane, and a floating
 * selection bar with commands for the selected item. The window frame places these beside the
 * navigation pane.
 */
public class Workspace extends Div implements AfterNavigationObserver {

    /** A place above this page in the address bar, such as "Investments" above an investor. */
    public record Crumb(String label, Class<? extends Component> view) {
    }

    private static final String DETAILS_ATTRIBUTE = Workspace.class.getName() + ".details";

    private final H1 heading = new H1();
    private final Div headerIcon = Ui.div("ws-header-icon");
    private final Div subtitle = Ui.div("ws-subtitle");
    private final Div actions = Ui.div("ws-actions");
    private final Div tools = Ui.div("ws-tools");
    private final Div crumbs = Ui.div("address-crumbs");
    private final Div search = Ui.div("ws-search");
    private final Div content = Ui.div("ws-content");
    private final Div details = Ui.div("ws-details");
    private final Span selectionLabel = Ui.text("selection-label", "");
    private final Div selectionActions = Ui.div("selection-actions");
    private final Div selectionBar;
    private final Button up;
    private final List<ItemBrowser<?>> bound = new ArrayList<>();
    private Supplier<Component> icon;
    private List<Crumb> ancestors = List.of();
    private Button detailsToggle;

    public Workspace(Supplier<Component> icon, String title) {
        addClassName("workspace");
        this.icon = icon;
        heading.setText(Ui.translate(title));

        Button back = navButton(FluentIcon.ARROW_LEFT, "Back (Alt+Left)",
                () -> UI.getCurrent().getPage().getHistory().back());
        Button forward = navButton(FluentIcon.ARROW_RIGHT, "Forward (Alt+Right)",
                () -> UI.getCurrent().getPage().getHistory().forward());
        up = navButton(FluentIcon.ARROW_UP, "Up one level (Alt+Up)", this::goUp);
        Button reload = navButton(FluentIcon.REFRESH, "Refresh", this::refresh);
        Shortcuts.addShortcutListener(this, this::goUp, Key.ARROW_UP, KeyModifier.ALT);
        Nav address = new Nav(crumbs);
        address.addClassName("address-bar");
        address.getElement().setAttribute("aria-label", Ui.translate("Location"));
        Div addressRow = Ui.div("ws-address", Ui.div("address-buttons", back, forward, up, reload), address);

        Div header = Ui.div("ws-header", headerIcon, Ui.div("ws-heading", heading, subtitle), actions, tools);
        subtitle.getElement().setAttribute("role", "status");
        actions.setVisible(false);

        content.getElement().setAttribute("tabindex", "-1");
        details.getElement().setAttribute("aria-label", Ui.translate("Details"));
        details.setVisible(false);

        Button dismiss = new Button(FluentIcon.DISMISS.create(), event -> bound.forEach(browser -> browser.select(null)));
        dismiss.addClassName("selection-dismiss");
        dismiss.setAriaLabel(Ui.translate("Clear selection"));
        dismiss.setTooltipText(Ui.translate("Clear selection (Esc)"));
        selectionBar = Ui.div("selection-bar", selectionLabel, selectionActions, dismiss);
        selectionBar.getElement().setAttribute("role", "toolbar");
        selectionBar.getElement().setAttribute("aria-label", Ui.translate("Selected item"));
        selectionBar.setVisible(false);

        add(addressRow, search, Ui.div("ws-sheet", header, Ui.div("ws-main", content, details), selectionBar));
        addAttachListener(event -> renderLocation());
        renderLocation();
    }

    public void setTitle(String title) {
        heading.setText(Ui.translate(title));
        renderLocation();
    }

    /** Changes the icon shown in the page header and the address bar. */
    public void setIcon(Supplier<Component> icon) {
        this.icon = icon;
        renderLocation();
    }

    /** Sets the places above this page, from the top down. The last one is where Up goes. */
    public void setPath(Crumb... ancestors) {
        this.ancestors = List.of(ancestors);
        renderLocation();
    }

    /** Adds a button to the page header, for commands about the whole page. */
    public Button addAction(String label, FluentIcon icon, String tone, Runnable onClick) {
        Button button = new Button(Ui.translate(label), Ui.div("command-icon tone-" + tone, icon.create()));
        button.addClassName("header-button");
        button.addClickListener(event -> onClick.run());
        actions.add(button);
        actions.setVisible(true);
        return button;
    }

    /** Adds a tool, such as the view switch, at the right end of the page header. */
    public void addTool(Component... components) {
        tools.add(components);
    }

    /** Puts a search box in the address bar. */
    public void setSearch(TextField field) {
        search.removeAll();
        search.add(field);
    }

    public Div content() {
        return content;
    }

    /** Sets the short line under the page title, such as "4 investors · 1 selected". */
    public void setSubtitle(Component... components) {
        subtitle.removeAll();
        subtitle.add(components);
    }

    public void setSubtitle(String text) {
        setSubtitle(Ui.text("", text));
    }

    /**
     * Shows the floating selection bar while an item in the browser is selected, with the item's name.
     * Commands for the selected item are added with {@link #addSelectionAction}.
     */
    public <T> void bindSelection(ItemBrowser<T> browser, Function<T, String> label) {
        bound.add(browser);
        browser.addSelectionListener(selection -> {
            selection.ifPresent(item -> selectionLabel.setText(label.apply(item)));
            selectionBar.setVisible(bound.stream().anyMatch(each -> each.selected().isPresent()));
        });
    }

    /** Adds a command to the floating selection bar. */
    public Button addSelectionAction(String label, FluentIcon icon, String tone, Runnable onClick) {
        Button button = new Button(Ui.translate(label), Ui.div("command-icon tone-" + tone, icon.create()));
        button.addClassName("selection-button");
        button.addClickListener(event -> onClick.run());
        selectionActions.add(button);
        return button;
    }

    /** Shows information about the page or the selected item in the details pane, which can be hidden. */
    public void setDetails(Component... components) {
        details.removeAll();
        details.add(components);
        if (detailsToggle == null) {
            detailsToggle = new Button(FluentIcon.DETAILS_PANE.create(), event -> setDetailsShown(!details.isVisible()));
            detailsToggle.addClassName("tool-button");
            detailsToggle.setAriaLabel(Ui.translate("Details pane"));
            detailsToggle.setTooltipText(Ui.translate("Show or hide details"));
            tools.add(detailsToggle);
            showDetails(detailsPaneShown());
        }
    }

    /** Whether the user wants the details pane shown, for this session. It's shown by default. */
    public static boolean detailsPaneShown() {
        Object saved = VaadinSession.getCurrent() == null ? null
                : VaadinSession.getCurrent().getAttribute(DETAILS_ATTRIBUTE);
        return !(saved instanceof Boolean shown) || shown;
    }

    /** Remembers whether the user wants the details pane shown. Pages created afterwards follow it. */
    public static void setDetailsPaneShown(boolean shown) {
        if (VaadinSession.getCurrent() != null) {
            VaadinSession.getCurrent().setAttribute(DETAILS_ATTRIBUTE, shown);
        }
    }

    private void setDetailsShown(boolean shown) {
        showDetails(shown);
        setDetailsPaneShown(shown);
    }

    private void showDetails(boolean shown) {
        details.setVisible(shown);
        detailsToggle.setClassName("active", shown);
        detailsToggle.getElement().setAttribute("aria-pressed", String.valueOf(shown));
    }

    /** Loads the page's information again. Pages that read saved data refresh it without reloading. */
    public void refresh() {
        UI.getCurrent().getPage().reload();
    }

    @Override
    public void afterNavigation(AfterNavigationEvent event) {
        PageTitle title = getClass().getAnnotation(PageTitle.class);
        if (title != null) {
            getUI().ifPresent(ui -> ui.getPage().setTitle(Ui.translate(title.value())));
        }
    }

    private void goUp() {
        if (!ancestors.isEmpty()) {
            UI.getCurrent().navigate(ancestors.getLast().view());
        }
    }

    private void renderLocation() {
        headerIcon.removeAll();
        headerIcon.add(icon.get());
        crumbs.removeAll();
        crumbs.add(Ui.div("address-icon", icon.get()));
        // Links need the router, which is only available once the page is shown.
        if (isAttached()) {
            for (Crumb crumb : ancestors) {
                RouterLink link = new RouterLink(Ui.translate(crumb.label()), crumb.view());
                link.addClassName("crumb");
                crumbs.add(separator(), link);
            }
        }
        Span current = Ui.text("crumb current", heading.getText());
        current.getElement().setAttribute("aria-current", "page");
        crumbs.add(separator(), current);
        up.setEnabled(!ancestors.isEmpty());
    }

    private static Component separator() {
        Div separator = Ui.div("crumb-separator", FluentIcon.CHEVRON_RIGHT.create());
        separator.getElement().setAttribute("aria-hidden", "true");
        return separator;
    }

    private static Button navButton(FluentIcon icon, String label, Runnable onClick) {
        Button button = new Button(icon.create(), event -> onClick.run());
        button.addClassName("nav-button");
        button.setAriaLabel(Ui.translate(label));
        button.setTooltipText(Ui.translate(label));
        return button;
    }
}
