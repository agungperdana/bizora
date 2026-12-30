package com.adp.bizora.security.application;

import com.adp.bizora.security.domain.PasswordHasher;
import com.adp.bizora.security.domain.Role;
import com.adp.bizora.security.domain.RoleId;
import com.adp.bizora.security.domain.RoleRepository;
import com.adp.bizora.security.domain.User;
import com.adp.bizora.security.domain.UserId;
import com.adp.bizora.security.domain.UserName;
import com.adp.bizora.security.domain.UserRepository;
import com.adp.bizora.security.domain.UserStatus;
import jakarta.annotation.security.RolesAllowed;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

@Service
@Transactional(readOnly = true)
public class UserService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordHasher hasher;

    public UserService(UserRepository users, RoleRepository roles, PasswordHasher hasher) {
        this.users = users;
        this.roles = roles;
        this.hasher = hasher;
    }

    @RolesAllowed("USER_VIEW")
    public List<User> users() {
        return users.findAll();
    }

    @Transactional
    @RolesAllowed("USER_CREATE")
    public User create(String userName, String password, Set<UUID> roleIds) {
        UserName name = new UserName(userName);
        if (users.findByUserName(name).isPresent()) {
            throw new IllegalArgumentException("User name " + name.value() + " is already taken");
        }
        User user = User.create(new UserId(UUID.randomUUID()), name, password, hasher);
        roleIds.forEach(id -> user.assignRole(existingRole(id)));
        users.add(user);
        return user;
    }

    @Transactional
    @RolesAllowed("USER_UPDATE")
    public void setRoles(UUID id, Set<UUID> roleIds) {
        update(id, user -> {
            user.roles().stream().filter(role -> !roleIds.contains(role.value())).forEach(user::removeRole);
            roleIds.forEach(role -> user.assignRole(existingRole(role)));
        });
    }

    @Transactional
    @RolesAllowed("USER_UPDATE")
    public void changePassword(UUID id, String currentPassword, String newPassword) {
        update(id, user -> user.changePassword(currentPassword, newPassword, hasher));
    }

    @Transactional
    @RolesAllowed("USER_UPDATE")
    public void disable(UUID id) {
        update(id, User::disable);
    }

    @Transactional
    @RolesAllowed("USER_UPDATE")
    public void enable(UUID id) {
        update(id, User::enable);
    }

    @Transactional
    @RolesAllowed("USER_UPDATE")
    public void unlock(UUID id) {
        update(id, User::unlock);
    }

    private void update(UUID id, Consumer<User> change) {
        User user = users.findById(new UserId(id))
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        boolean wasAdministrator = isActiveAdministrator(user);
        change.accept(user);
        if (wasAdministrator && !isActiveAdministrator(user)
                && users.findAll().stream().filter(other -> !other.userId().equals(user.userId()))
                .noneMatch(this::isActiveAdministrator)) {
            throw new IllegalStateException("At least one active administrator is required");
        }
        users.save(user);
    }

    private boolean isActiveAdministrator(User user) {
        return user.status() == UserStatus.ACTIVE && roles.findAll().stream()
                .filter(Role::isBuiltIn).anyMatch(role -> user.roles().contains(role.roleId()));
    }

    private RoleId existingRole(UUID id) {
        return roles.findById(new RoleId(id))
                .orElseThrow(() -> new IllegalArgumentException("Role not found")).roleId();
    }
}
