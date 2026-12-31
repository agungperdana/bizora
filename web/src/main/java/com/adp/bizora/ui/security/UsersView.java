package com.adp.bizora.ui.security;

import com.adp.bizora.security.application.RoleService;
import com.adp.bizora.security.application.UserService;
import com.adp.bizora.security.domain.Permission;
import com.adp.bizora.ui.signin.SignedInUser;
import jakarta.annotation.security.RolesAllowed;
import com.adp.bizora.security.domain.Role;
import com.adp.bizora.security.domain.RoleId;
import com.adp.bizora.security.domain.User;
import com.adp.bizora.security.domain.UserStatus;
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
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@Route(value = "users", layout = MainLayout.class)
@PageTitle("Users · Bizora")
@RolesAllowed("USER_VIEW")
public class UsersView extends Workspace {
    private final UserService users;
    private final RoleService roles;
    private final ItemBrowser<User> browser;
    private Map<RoleId, String> roleNames = Map.of();

    public UsersView(UserService users, RoleService roles, SecurityDialogs dialogs, SignedInUser signedIn) {
        super(() -> Ui.folder(FluentIcon.USER), "Users");
        this.users = users;
        this.roles = roles;
        boolean mayUpdate = signedIn.may(Permission.USER_UPDATE);
        setPath(new Crumb("Home", HomeView.class));
        browser = new ItemBrowser<>("user", "users",
                List.of(Column.text("User name"), Column.text("Roles"), Column.text("Status")),
                user -> user.userId().value(),
                user -> new ItemBrowser.Entry(() -> FluentIcon.USER.create(), user.userName().value(),
                        roleList(user), user.status() == UserStatus.ACTIVE ? null : status(user),
                        List.of(user.userName().value(), roleList(user), status(user))));
        browser.setOpenHandler(user -> {
            if (mayUpdate) {
                dialogs.userRoles(user, this::refresh);
            }
        });
        Button create = addAction("New user", FluentIcon.USER_PLUS, "honey", () -> dialogs.newUser(this::refresh));
        create.addClassName("accent-button");
        create.setVisible(signedIn.may(Permission.USER_CREATE));
        addTool(browser.createViewSwitch());
        setSearch(browser.createSearchField("Search Users"));
        bindSelection(browser, user -> user.userName().value());
        Button editRoles = addSelectionAction("Roles", FluentIcon.SETTINGS, "plum",
                () -> browser.selected().ifPresent(user -> dialogs.userRoles(user, this::refresh)));
        Button password = addSelectionAction("Change password", FluentIcon.SETTINGS, "sage",
                () -> browser.selected().ifPresent(user -> dialogs.changePassword(user, this::refresh)));
        Button disable = addSelectionAction("Disable", FluentIcon.USER, "peach",
                () -> apply(users::disable, "User disabled."));
        Button enable = addSelectionAction("Enable", FluentIcon.USER, "sage",
                () -> apply(users::enable, "User enabled."));
        Button unlock = addSelectionAction("Unlock", FluentIcon.USER, "honey",
                () -> apply(users::unlock, "User unlocked."));
        List.of(editRoles, password, disable, enable, unlock).forEach(button -> button.setVisible(mayUpdate));
        browser.addSelectionListener(selection -> {
            UserStatus status = selection.map(User::status).orElse(null);
            disable.setEnabled(status != null && status != UserStatus.DISABLED);
            enable.setEnabled(status == UserStatus.DISABLED);
            unlock.setEnabled(status == UserStatus.LOCKED);
        });
        content().add(browser);
        setSubtitle(browser.statusLabel());
        refresh();
    }

    @Override
    public void refresh() {
        roleNames = roles.roles().stream().collect(Collectors.toMap(Role::roleId, role -> role.name().value()));
        browser.setItems(users.users());
    }

    private void apply(Consumer<UUID> action, String success) {
        browser.selected().ifPresent(user -> {
            try {
                action.accept(user.userId().value());
                Notifications.success(success);
            } catch (IllegalArgumentException | IllegalStateException e) {
                Notifications.info(e.getMessage());
            }
            refresh();
        });
    }

    private String roleList(User user) {
        return user.roles().stream().map(id -> roleNames.getOrDefault(id, "")).sorted()
                .collect(Collectors.joining(", "));
    }

    private static String status(User user) {
        return switch (user.status()) {
            case ACTIVE -> com.adp.bizora.ui.component.Ui.translate("Active");
            case LOCKED -> com.adp.bizora.ui.component.Ui.translate("Locked");
            case DISABLED -> com.adp.bizora.ui.component.Ui.translate("Disabled");
        };
    }
}
