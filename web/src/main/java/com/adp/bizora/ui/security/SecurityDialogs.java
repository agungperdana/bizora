package com.adp.bizora.ui.security;

import com.adp.bizora.security.application.RoleService;
import com.adp.bizora.security.application.UserService;
import com.adp.bizora.security.domain.Permission;
import com.adp.bizora.security.domain.Role;
import com.adp.bizora.security.domain.RoleId;
import com.adp.bizora.security.domain.User;
import com.adp.bizora.ui.component.Notifications;
import com.adp.bizora.ui.component.Ui;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.CheckboxGroup;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class SecurityDialogs {
    private final UserService users;
    private final RoleService roles;

    public SecurityDialogs(UserService users, RoleService roles) {
        this.users = users;
        this.roles = roles;
    }

    void newUser(Runnable onSaved) {
        newUserDialog(onSaved).open();
    }

    Dialog newUserDialog(Runnable onSaved) {
        Dialog dialog = dialog("New user");
        TextField name = new TextField(Ui.translate("User name"));
        name.setMaxLength(120);
        PasswordField password = new PasswordField(Ui.translate("Password"));
        password.setHelperText(Ui.translate("At least 8 characters."));
        PasswordField confirmation = new PasswordField(Ui.translate("Confirm password"));
        CheckboxGroup<UUID> assigned = roleBoxes();
        save(dialog, "Save user", "User saved.", onSaved, () -> {
            confirm(password, confirmation);
            users.create(name.getValue(), password.getValue(), assigned.getValue());
        }, name, password, confirmation, assigned);
        return dialog;
    }

    void userRoles(User user, Runnable onSaved) {
        userRolesDialog(user, onSaved).open();
    }

    Dialog userRolesDialog(User user, Runnable onSaved) {
        Dialog dialog = dialog("Roles of " + user.userName().value());
        CheckboxGroup<UUID> assigned = roleBoxes();
        assigned.setValue(user.roles().stream().map(RoleId::value).collect(Collectors.toSet()));
        save(dialog, "Save roles", "Roles saved.", onSaved,
                () -> users.setRoles(user.userId().value(), assigned.getValue()), assigned);
        return dialog;
    }

    void changePassword(User user, Runnable onSaved) {
        changePasswordDialog(user, onSaved).open();
    }

    Dialog changePasswordDialog(User user, Runnable onSaved) {
        Dialog dialog = dialog("Change password of " + user.userName().value());
        PasswordField current = new PasswordField(Ui.translate("Current password"));
        PasswordField password = new PasswordField(Ui.translate("New password"));
        password.setHelperText(Ui.translate("At least 8 characters."));
        PasswordField confirmation = new PasswordField(Ui.translate("Confirm new password"));
        save(dialog, "Change password", "Password changed.", onSaved, () -> {
            confirm(password, confirmation);
            users.changePassword(user.userId().value(), current.getValue(), password.getValue());
        }, current, password, confirmation);
        return dialog;
    }

    void newRole(Runnable onSaved) {
        newRoleDialog(onSaved).open();
    }

    Dialog newRoleDialog(Runnable onSaved) {
        Dialog dialog = dialog("New role");
        TextField name = new TextField(Ui.translate("Role name"));
        name.setMaxLength(50);
        PermissionGrid granted = new PermissionGrid();
        save(dialog, "Save role", "Role saved.", onSaved,
                () -> roles.create(name.getValue(), granted.value()), name, granted);
        return dialog;
    }

    void permissions(Role role, Runnable onSaved) {
        permissionsDialog(role, onSaved).open();
    }

    Dialog permissionsDialog(Role role, Runnable onSaved) {
        Dialog dialog = dialog("Permissions of " + role.name().value());
        PermissionGrid granted = new PermissionGrid();
        granted.setValue(role.permissions());
        save(dialog, "Save permissions", "Permissions saved.", onSaved,
                () -> roles.setPermissions(role.roleId().value(), granted.value()), granted);
        return dialog;
    }

    static String label(Permission permission) {
        String words = permission.name().replace('_', ' ').toLowerCase(java.util.Locale.ROOT);
        return Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }

    private CheckboxGroup<UUID> roleBoxes() {
        Map<UUID, String> names = roles.roles().stream().collect(Collectors.toMap(
                role -> role.roleId().value(), role -> role.name().value(), (a, b) -> a, LinkedHashMap::new));
        CheckboxGroup<UUID> group = new CheckboxGroup<>(Ui.translate("Roles"));
        group.setItems(names.keySet());
        group.setItemLabelGenerator(names::get);
        return group;
    }

    private static void confirm(PasswordField password, PasswordField confirmation) {
        if (!password.getValue().equals(confirmation.getValue())) {
            throw new IllegalArgumentException("The passwords do not match.");
        }
    }

    private static Dialog dialog(String title) {
        Dialog dialog = new Dialog();
        dialog.addClassName("app-dialog");
        dialog.setHeaderTitle(Ui.translate(title));
        return dialog;
    }

    private static void save(Dialog dialog, String label, String success, Runnable onSaved, Runnable action,
                             com.vaadin.flow.component.Component... fields) {
        Span error = Ui.text("dialog-error", "");
        error.getElement().setAttribute("role", "alert");
        var form = Ui.div("form-stack", fields);
        form.add(error);
        dialog.add(form);
        Button save = new Button(Ui.translate(label), event -> {
            try {
                action.run();
            } catch (IllegalArgumentException | IllegalStateException e) {
                error.setText(Ui.translate(e.getMessage()));
                return;
            }
            dialog.close();
            Notifications.success(success);
            onSaved.run();
        });
        save.addClassName("accent-button");
        dialog.getFooter().add(save, new Button(Ui.translate("Cancel"), event -> dialog.close()));
    }
}
