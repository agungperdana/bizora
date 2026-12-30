package com.adp.bizora.security.domain;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/** A named group of permissions, created and changed while the application runs. */
public final class Role {

    private static final RoleName ADMINISTRATOR = new RoleName("ADMIN");

    private final RoleId roleId;
    private final RoleName name;
    private final Set<Permission> permissions = EnumSet.noneOf(Permission.class);

    private Role(RoleId roleId, RoleName name) {
        this.roleId = Objects.requireNonNull(roleId, "Role id is required");
        this.name = Objects.requireNonNull(name, "Role name is required");
    }

    public static Role create(RoleId roleId, RoleName name) {
        if (ADMINISTRATOR.equals(name)) {
            throw new IllegalArgumentException("The ADMIN role is built in");
        }
        return new Role(roleId, name);
    }

    /** The built-in role with every permission. It cannot be changed, so it cannot be locked out. */
    public static Role administrator(RoleId roleId) {
        Role role = new Role(roleId, ADMINISTRATOR);
        role.permissions.addAll(EnumSet.allOf(Permission.class));
        return role;
    }

    /** Rebuilds a stored role. The built-in role always has every permission. */
    public static Role restore(RoleId roleId, RoleName name, Set<Permission> permissions) {
        if (ADMINISTRATOR.equals(name)) {
            return administrator(roleId);
        }
        Role role = new Role(roleId, name);
        role.permissions.addAll(permissions);
        return role;
    }

    public void grant(Permission permission) {
        requireChangeable();
        permissions.add(Objects.requireNonNull(permission, "Permission is required"));
    }

    public void revoke(Permission permission) {
        requireChangeable();
        permissions.remove(Objects.requireNonNull(permission, "Permission is required"));
    }

    public RoleId roleId() {
        return roleId;
    }

    public RoleName name() {
        return name;
    }

    public Set<Permission> permissions() {
        return Set.copyOf(permissions);
    }

    public boolean isBuiltIn() {
        return ADMINISTRATOR.equals(name);
    }

    private void requireChangeable() {
        if (isBuiltIn()) {
            throw new IllegalStateException("The ADMIN role cannot be changed");
        }
    }
}
