package com.adp.bizora.security.application;

import com.adp.bizora.security.domain.Permission;
import com.adp.bizora.security.domain.PasswordHasher;
import com.adp.bizora.security.domain.RoleRepository;
import com.adp.bizora.security.domain.User;
import com.adp.bizora.security.domain.UserName;
import com.adp.bizora.security.domain.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

/** Signs users in and out, independently of how the application handles web sessions. */
@Service
@Transactional
public class AuthenticationService {

    public record AuthenticatedUser(String userName, Set<Permission> permissions, boolean investor) {
    }

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordHasher hasher;

    public AuthenticationService(UserRepository users, RoleRepository roles, PasswordHasher hasher) {
        this.users = users;
        this.roles = roles;
        this.hasher = hasher;
    }

    /** Empty when the sign-in is refused. A failure returns normally so that it is counted. */
    public Optional<AuthenticatedUser> login(String userName, String password) {
        Optional<User> found = find(userName);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        User user = found.get();
        try {
            user.login(password, hasher, Instant.now());
        } catch (IllegalArgumentException e) {
            users.save(user);
            return Optional.empty();
        }
        users.save(user);
        boolean investor = roles.findByName(UserRegistrationService.INVESTOR)
                .filter(role -> user.roles().contains(role.roleId())).isPresent();
        return Optional.of(new AuthenticatedUser(user.userName().value(), user.permissions(roles.findAll()),
                investor));
    }

    public void logout(String userName) {
        find(userName).filter(User::isLoggedIn).ifPresent(user -> {
            user.logout(Instant.now());
            users.save(user);
        });
    }

    private Optional<User> find(String userName) {
        try {
            return users.findByUserName(new UserName(userName));
        } catch (IllegalArgumentException | NullPointerException e) {
            return Optional.empty();
        }
    }
}
