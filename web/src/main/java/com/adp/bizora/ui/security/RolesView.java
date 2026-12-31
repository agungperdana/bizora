package com.adp.bizora.ui.security;

import com.adp.bizora.security.application.RoleService;
import com.adp.bizora.security.domain.Permission;
import com.adp.bizora.ui.signin.SignedInUser;
import jakarta.annotation.security.RolesAllowed;
import com.adp.bizora.security.domain.Role;
import com.adp.bizora.ui.HomeView;
import com.adp.bizora.ui.MainLayout;
import com.adp.bizora.ui.component.FluentIcon;
import com.adp.bizora.ui.component.ItemBrowser;
import com.adp.bizora.ui.component.ItemBrowser.Column;
import com.adp.bizora.ui.component.Notifications;
import com.adp.bizora.ui.component.Ui;
import com.adp.bizora.ui.component.Workspace;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.util.List;
import java.util.stream.Collectors;

@Route(value = "roles", layout = MainLayout.class)
@PageTitle("Roles · Bizora")
// The permission is itself called ROLE_VIEW, so the authority prefix must be spelled out:
// a name already starting with ROLE_ is not prefixed again when the view is checked.
@RolesAllowed("ROLE_ROLE_VIEW")
public class RolesView extends Workspace {
    private final RoleService roles;
    private final SecurityDialogs dialogs;
    private final ItemBrowser<Role> browser;

    private final boolean mayUpdate;

    public RolesView(RoleService roles, SecurityDialogs dialogs, SignedInUser user) {
        super(() -> Ui.folder(FluentIcon.SETTINGS), "Roles");
        this.roles = roles;
        this.dialogs = dialogs;
        this.mayUpdate = user.may(Permission.ROLE_UPDATE);
        setPath(new Crumb("Home", HomeView.class));
        browser = new ItemBrowser<>("role", "roles",
                List.of(Column.text("Role"), Column.text("Permissions")),
                role -> role.roleId().value(),
                role -> new ItemBrowser.Entry(() -> FluentIcon.SETTINGS.create(), role.name().value(),
                        Ui.translate("{0} permissions", role.permissions().size()),
                        role.isBuiltIn() ? "Built-in" : null,
                        List.of(role.name().value(), permissionList(role))));
        browser.setOpenHandler(this::editPermissions);
        Button create = addAction("New role", FluentIcon.SETTINGS, "honey", () -> dialogs.newRole(this::refresh));
        create.addClassName("accent-button");
        create.setVisible(user.may(Permission.ROLE_CREATE));
        addTool(browser.createViewSwitch());
        setSearch(browser.createSearchField("Search Roles"));
        bindSelection(browser, role -> role.name().value());
        Button edit = addSelectionAction("Permissions", FluentIcon.SETTINGS, "plum",
                () -> browser.selected().ifPresent(this::editPermissions));
        edit.setVisible(mayUpdate);
        browser.addSelectionListener(selection -> edit.setEnabled(selection.map(role -> !role.isBuiltIn()).orElse(false)));
        content().add(browser);
        setSubtitle(browser.statusLabel());
        refresh();
    }

    @Override
    public void refresh() {
        browser.setItems(roles.roles());
    }

    private void editPermissions(Role role) {
        if (!mayUpdate) {
            return;
        }
        if (role.isBuiltIn()) {
            Notifications.info(Ui.translate("The {0} role always has every permission.", role.name().value()));
            return;
        }
        dialogs.permissions(role, this::refresh);
    }

    private static String permissionList(Role role) {
        return role.permissions().stream().sorted().map(SecurityDialogs::label).collect(Collectors.joining(", "));
    }
}
