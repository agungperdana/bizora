package com.adp.bizora.security.domain;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * A user who signs in with a user name and password, and may do what their roles permit. It records
 * when the user last logged in and out; web sessions are managed outside the domain.
 */
public final class User {

    private static final int MIN_PASSWORD_LENGTH = 8;
    /** bcrypt ignores anything longer. */
    private static final int MAX_PASSWORD_BYTES = 72;
    private static final int MAX_FAILED_LOGINS = 5;

    private final UserId userId;
    private final UserName userName;
    private final Set<RoleId> roles = new HashSet<>();
    private Password password;
    private UserStatus status = UserStatus.ACTIVE;
    private int failedLogins;
    private Instant lastLoginAt;
    private Instant lastLogoutAt;
    private boolean loggedIn;

    private User(UserId userId, UserName userName, Password password) {
        this.userId = userId;
        this.userName = userName;
        this.password = password;
    }

    public static User create(UserId userId, UserName userName, String plainPassword, PasswordHasher hasher) {
        Objects.requireNonNull(userId, "User id is required");
        Objects.requireNonNull(userName, "User name is required");
        return new User(userId, userName, newPassword(plainPassword, hasher));
    }

    /** Rebuilds a stored user. */
    public static User restore(UserId userId, UserName userName, Password password, UserStatus status,
                               int failedLogins, Set<RoleId> roles, Instant lastLoginAt, Instant lastLogoutAt,
                               boolean loggedIn) {
        User user = new User(Objects.requireNonNull(userId), Objects.requireNonNull(userName),
                Objects.requireNonNull(password));
        user.status = Objects.requireNonNull(status);
        user.failedLogins = failedLogins;
        user.roles.addAll(roles);
        user.lastLoginAt = lastLoginAt;
        user.lastLogoutAt = lastLogoutAt;
        user.loggedIn = loggedIn;
        return user;
    }

    public int failedLogins() {
        return failedLogins;
    }

    /**
     * Fails the same way for a wrong password and an inactive user, so as not to reveal which it was.
     * The user must be saved after a failure too, to keep the count of wrong passwords.
     */
    public void login(String plainPassword, PasswordHasher hasher, Instant occurredAt) {
        Objects.requireNonNull(occurredAt, "Login time is required");
        boolean correct = matches(plainPassword, hasher);
        if (status == UserStatus.ACTIVE && !correct && ++failedLogins >= MAX_FAILED_LOGINS) {
            status = UserStatus.LOCKED;
        }
        if (status != UserStatus.ACTIVE || !correct) {
            throw new IllegalArgumentException("Wrong user name or password");
        }
        failedLogins = 0;
        loggedIn = true;
        lastLoginAt = occurredAt;
    }

    public void logout(Instant occurredAt) {
        Objects.requireNonNull(occurredAt, "Logout time is required");
        if (!loggedIn) {
            throw new IllegalStateException("User is not logged in");
        }
        loggedIn = false;
        lastLogoutAt = occurredAt;
    }

    public void changePassword(String currentPassword, String newPassword, PasswordHasher hasher) {
        if (!matches(currentPassword, hasher)) {
            throw new IllegalArgumentException("Current password is wrong");
        }
        if (currentPassword.equals(newPassword)) {
            throw new IllegalArgumentException("New password must differ from the current one");
        }
        password = newPassword(newPassword, hasher);
    }

    public void unlock() {
        if (status != UserStatus.LOCKED) {
            throw new IllegalStateException("User is not locked");
        }
        status = UserStatus.ACTIVE;
        failedLogins = 0;
    }

    public void disable() {
        status = UserStatus.DISABLED;
        loggedIn = false;
    }

    public void enable() {
        if (status != UserStatus.DISABLED) {
            throw new IllegalStateException("User is not disabled");
        }
        status = UserStatus.ACTIVE;
        failedLogins = 0;
    }

    public void assignRole(RoleId roleId) {
        roles.add(Objects.requireNonNull(roleId, "Role id is required"));
    }

    public void removeRole(RoleId roleId) {
        roles.remove(Objects.requireNonNull(roleId, "Role id is required"));
    }

    /** The permissions of this user's roles among {@code allRoles}; none unless the user is active. */
    public Set<Permission> permissions(Collection<Role> allRoles) {
        Set<Permission> permissions = EnumSet.noneOf(Permission.class);
        if (status == UserStatus.ACTIVE) {
            allRoles.stream().filter(role -> roles.contains(role.roleId()))
                    .forEach(role -> permissions.addAll(role.permissions()));
        }
        return Set.copyOf(permissions);
    }

    public UserId userId() {
        return userId;
    }

    public UserStatus status() {
        return status;
    }

    public Set<RoleId> roles() {
        return Set.copyOf(roles);
    }

    public UserName userName() {
        return userName;
    }

    public Password password() {
        return password;
    }

    public boolean isLoggedIn() {
        return loggedIn;
    }

    /** Null until the first login. */
    public Instant lastLoginAt() {
        return lastLoginAt;
    }

    /** Null until the first logout. */
    public Instant lastLogoutAt() {
        return lastLogoutAt;
    }

    private boolean matches(String plainPassword, PasswordHasher hasher) {
        return plainPassword != null && hasher.matches(plainPassword, password.hash());
    }

    private static Password newPassword(String plainPassword, PasswordHasher hasher) {
        if (plainPassword == null || plainPassword.isBlank() || plainPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters");
        }
        if (plainPassword.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new IllegalArgumentException("Password is too long");
        }
        return new Password(hasher.hash(plainPassword));
    }
}
