package com.adp.bizora.security.infrastructure.persistence;

import com.adp.bizora.security.domain.Password;
import com.adp.bizora.security.domain.RoleId;
import com.adp.bizora.security.domain.User;
import com.adp.bizora.security.domain.UserId;
import com.adp.bizora.security.domain.UserName;
import com.adp.bizora.security.domain.UserStatus;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Entity
@Table(name = "bizora_security_user")
class UserRecord {
    @Id
    private UUID id;
    @Column(name = "user_name", nullable = false, unique = true, length = 120)
    private String userName;
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserStatus status;
    @Column(name = "failed_logins", nullable = false)
    private int failedLogins;
    @Column(name = "logged_in", nullable = false)
    private boolean loggedIn;
    @Column(name = "last_login_at")
    private Instant lastLoginAt;
    @Column(name = "last_logout_at")
    private Instant lastLogoutAt;
    @Version
    @Column(nullable = false)
    private long version;

    @ElementCollection
    @CollectionTable(name = "bizora_security_user_role", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "role_id", nullable = false)
    private Set<UUID> roles = new HashSet<>();

    protected UserRecord() {
    }

    UserRecord(User user) {
        id = user.userId().value();
        userName = user.userName().value();
        update(user);
    }

    User toDomain() {
        return User.restore(new UserId(id), new UserName(userName), new Password(passwordHash), status, failedLogins,
                roles.stream().map(RoleId::new).collect(Collectors.toSet()), lastLoginAt, lastLogoutAt, loggedIn);
    }

    void update(User user) {
        passwordHash = user.password().hash();
        status = user.status();
        failedLogins = user.failedLogins();
        loggedIn = user.isLoggedIn();
        lastLoginAt = user.lastLoginAt();
        lastLogoutAt = user.lastLogoutAt();
        Set<UUID> desired = user.roles().stream().map(RoleId::value).collect(Collectors.toSet());
        roles.retainAll(desired);
        roles.addAll(desired);
    }
}
