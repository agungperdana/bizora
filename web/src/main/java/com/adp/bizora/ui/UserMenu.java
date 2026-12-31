package com.adp.bizora.ui;

import com.adp.bizora.ui.component.Company;
import com.adp.bizora.ui.component.FluentIcon;
import com.adp.bizora.ui.component.ItemBrowser;
import com.adp.bizora.ui.component.ItemBrowser.Mode;
import com.adp.bizora.ui.component.MoneyFormat;
import com.adp.bizora.ui.component.Ui;
import com.adp.bizora.ui.component.Workspace;
import com.adp.bizora.ui.signin.SignedInUser;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.contextmenu.ContextMenu;
import com.vaadin.flow.component.contextmenu.MenuItem;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;

import java.math.BigDecimal;
import java.util.Locale;

/**
 * The current user's icon and name, with a menu of settings: the default view, the details pane,
 * keyboard shortcuts, and information about Bizora.
 */
class UserMenu extends Button {

    private final ContextMenu menu;
    private final String databaseUrl;
    private final MoneyFormat money;
    private final Company company;
    private final SignedInUser user;

    UserMenu(String databaseUrl, MoneyFormat money, Company company, SignedInUser user) {
        this.databaseUrl = databaseUrl;
        this.money = money;
        this.company = company;
        this.user = user;
        addClassName("user-button");
        setAriaLabel(user.name() + ", " + Ui.translate("Settings"));
        setTooltipText(Ui.translate("Settings"));
        Div chevron = Ui.div("user-chevron", FluentIcon.CHEVRON_DOWN.create());
        getElement().appendChild(avatar().getElement(), Ui.text("user-name", user.name()).getElement(),
                chevron.getElement());

        menu = new ContextMenu(this);
        menu.setOpenOnClick(true);
        menu.addClassName("app-menu");
        build();
    }

    private void build() {
        menu.removeAll();
        Div copy = Ui.div("menu-header-copy", Ui.text("menu-header-name", user.name()));
        company.name().ifPresent(name -> copy.add(Ui.text("menu-header-company", name)));
        copy.add(Ui.text("menu-header-detail", "Signed in"));
        menu.addComponent(Ui.div("menu-header", avatar(), copy));
        menu.addSeparator();

        MenuItem view = menu.addItem(item(FluentIcon.SETTINGS, "Default view", false));
        for (Mode mode : Mode.values()) {
            view.getSubMenu().addItem(item(mode.icon(), mode.label(),
                    ItemBrowser.preferredMode() == mode), event -> {
                ItemBrowser.setPreferredMode(mode);
                applied();
            });
        }
        menu.addItem(item(FluentIcon.DETAILS_PANE, "Show details pane", Workspace.detailsPaneShown()), event -> {
            Workspace.setDetailsPaneShown(!Workspace.detailsPaneShown());
            applied();
        });
        menu.addSeparator();
        menu.addItem(item(FluentIcon.KEYBOARD, "Keyboard shortcuts", false), event -> shortcuts());
        menu.addItem(item(FluentIcon.INFO, "About Bizora", false), event -> about());
        menu.addSeparator();
        MenuItem language = menu.addItem(item(FluentIcon.SETTINGS, "Language", false));
        language.getSubMenu().addItem(item(FluentIcon.INFO, LocaleSupport.label(LocaleSupport.ENGLISH),
                LocaleSupport.current().equals(LocaleSupport.ENGLISH)), event -> LocaleSupport.select(LocaleSupport.ENGLISH));
        language.getSubMenu().addItem(item(FluentIcon.INFO, LocaleSupport.label(LocaleSupport.INDONESIAN),
                LocaleSupport.current().equals(LocaleSupport.INDONESIAN)), event -> LocaleSupport.select(LocaleSupport.INDONESIAN));
        menu.addSeparator();
        menu.addItem(item(FluentIcon.SIGN_OUT, "Sign out", false), event -> user.signOut());
    }

    /** Shows the current page again with the new setting, and updates the menu's checkmarks. */
    private void applied() {
        UI.getCurrent().refreshCurrentRoute(false);
        build();
    }

    private static Component avatar() {
        Div avatar = Ui.div("user-avatar", FluentIcon.USER.create());
        avatar.getElement().setAttribute("aria-hidden", "true");
        return avatar;
    }

    private static Div item(FluentIcon icon, String label, boolean checked) {
        Div check = Ui.div("menu-check", FluentIcon.CHECK.create());
        check.setVisible(checked);
        Div item = Ui.div("menu-item", Ui.div("menu-icon", icon.create()), Ui.text("menu-label", label), check);
        item.getElement().setAttribute("aria-checked", String.valueOf(checked));
        return item;
    }

    private void shortcuts() {
        Div list = Ui.div("shortcuts",
                shortcut("Open the selected item", "Enter", "Double-click"),
                shortcut("Select an item", "Space", "Click"),
                shortcut("Clear the selection", "Esc"),
                shortcut("Commands for an item", "Right-click"),
                shortcut("Back", "Alt", "←"),
                shortcut("Forward", "Alt", "→"),
                shortcut("Up one level", "Alt", "↑"));
        open("Keyboard shortcuts", list);
    }

    private static Div shortcut(String action, String... keys) {
        Div keyList = Ui.div("shortcut-keys");
        for (String key : keys) {
            keyList.add(Ui.text("key", key));
        }
        return Ui.div("shortcut", Ui.text("shortcut-action", action), keyList);
    }

    private void about() {
        Image logo = new Image("branding/bizora-app-icon.svg", "");
        logo.addClassName("about-logo");
        Div installation = Ui.properties("This installation");
        company.name().ifPresent(name -> installation.add(Ui.property("Company", name)));
        installation.add(
                Ui.property("User", user.name()),
                Ui.property("Database", databaseUrl),
                Ui.property("Money format", money.format(MoneyFormat.of(new BigDecimal("1250000"),
                        money.defaultCurrency()))),
                Ui.property("Java", System.getProperty("java.version")));
        open("About Bizora", Ui.div("about",
                Ui.div("about-head", logo, Ui.div("about-copy", Ui.text("about-name", "Bizora"),
                        Ui.text("about-text", "Manage your investments, products, and sales in one place."))),
                installation));
    }

    private static void open(String title, Component content) {
        Dialog dialog = new Dialog();
        dialog.addClassName("app-dialog");
        dialog.setHeaderTitle(Ui.translate(title));
        dialog.add(content);
        Button close = new Button(Ui.translate("Close"), event -> dialog.close());
        close.addClassName("accent-button");
        dialog.getFooter().add(close);
        dialog.addClassName("single-action");
        dialog.open();
    }
}
