package com.adp.bizora.ui.security;

import com.adp.bizora.security.domain.Permission;
import com.adp.bizora.ui.component.Ui;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.Div;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Permissions as a grid: one row per group, with view, create, update and remove as columns. */
class PermissionGrid extends Div {
    private static final List<String> ACTIONS = List.of("View", "Create", "Update", "Remove");

    private final Map<Permission, Checkbox> boxes = new EnumMap<>(Permission.class);

    PermissionGrid() {
        addClassName("permission-grid");
        getElement().setAttribute("role", "group");
        getElement().setAttribute("aria-label", "Permissions");
        add(Ui.text("permission-head", "Permissions"));
        ACTIONS.forEach(action -> add(Ui.text("permission-head permission-cell", action)));

        addGroup("Investment", Permission.INVESTMENT_VIEW_ALL, Permission.INVESTMENT_CREATE,
                Permission.INVESTMENT_UPDATE, Permission.INVESTMENT_REMOVE);
        add(Ui.div("permission-extras",
                extra("View own", Permission.INVESTMENT_VIEW_OWN),
                extra("Add money", Permission.INVESTMENT_ADD_MONEY),
                extra("Withdraw", Permission.INVESTMENT_WITHDRAW),
                extra("Close", Permission.INVESTMENT_CLOSE),
                extra("Manage accounts", Permission.INVESTMENT_MANAGE_ACCOUNTS),
                extra("Record profit", Permission.INVESTMENT_RECORD_PROFIT),
                extra("Manage requests", Permission.INVESTMENT_REQUEST_MANAGE)));
        addGroup("User", Permission.USER_VIEW, Permission.USER_CREATE,
                Permission.USER_UPDATE, Permission.USER_REMOVE);
        addGroup("Role", Permission.ROLE_VIEW, Permission.ROLE_CREATE,
                Permission.ROLE_UPDATE, Permission.ROLE_REMOVE);
    }

    Set<Permission> value() {
        return boxes.entrySet().stream().filter(entry -> entry.getValue().getValue())
                .map(Map.Entry::getKey).collect(Collectors.toSet());
    }

    void setValue(Set<Permission> permissions) {
        boxes.forEach((permission, box) -> box.setValue(permissions.contains(permission)));
    }

    private void addGroup(String group, Permission... permissions) {
        add(Ui.text("permission-group", group));
        for (int i = 0; i < permissions.length; i++) {
            Checkbox box = new Checkbox();
            box.setAriaLabel(group + " " + ACTIONS.get(i).toLowerCase(java.util.Locale.ROOT));
            boxes.put(permissions[i], box);
            add(Ui.div("permission-cell", box));
        }
    }

    private Checkbox extra(String label, Permission permission) {
        Checkbox box = new Checkbox(label);
        boxes.put(permission, box);
        return box;
    }
}
