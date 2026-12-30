package com.adp.bizora.security.application;

import com.adp.bizora.security.domain.PasswordHasher;
import com.adp.bizora.security.domain.Role;
import com.adp.bizora.security.domain.RoleRepository;
import com.adp.bizora.security.domain.User;
import com.adp.bizora.security.domain.UserId;
import com.adp.bizora.security.domain.UserName;
import com.adp.bizora.security.domain.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** Creates the first administrator, before anyone is able to sign in. Not for use by the UI. */
@Service
@Transactional
public class FirstAdministratorService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordHasher hasher;

    public FirstAdministratorService(UserRepository users, RoleRepository roles, PasswordHasher hasher) {
        this.users = users;
        this.roles = roles;
        this.hasher = hasher;
    }

    @Transactional(readOnly = true)
    public boolean administratorExists() {
        Role admin = adminRole();
        return users.findAll().stream().anyMatch(user -> user.roles().contains(admin.roleId()));
    }

    public void create(String userName, String password) {
        if (administratorExists()) {
            throw new IllegalStateException("An administrator already exists");
        }
        UserName name = new UserName(userName);
        if (users.findByUserName(name).isPresent()) {
            throw new IllegalArgumentException("User name " + name.value() + " is already taken");
        }
        User user = User.create(new UserId(UUID.randomUUID()), name, password, hasher);
        user.assignRole(adminRole().roleId());
        users.add(user);
    }

    private Role adminRole() {
        return roles.findAll().stream().filter(Role::isBuiltIn).findFirst()
                .orElseThrow(() -> new IllegalStateException("The ADMIN role is missing"));
    }
}
