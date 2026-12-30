package com.adp.bizora.security.application;

import com.adp.bizora.security.domain.PasswordHasher;
import com.adp.bizora.security.domain.Role;
import com.adp.bizora.security.domain.RoleId;
import com.adp.bizora.security.domain.RoleName;
import com.adp.bizora.security.domain.RoleRepository;
import com.adp.bizora.security.domain.User;
import com.adp.bizora.security.domain.UserId;
import com.adp.bizora.security.domain.UserName;
import com.adp.bizora.security.domain.UserRepository;
import com.adp.bizora.security.domain.UserStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/** Accounts created by the system rather than by a signed-in administrator. */
@Service
public class UserRegistrationService {
    static final RoleName INVESTOR = new RoleName("INVESTOR");

    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordHasher hasher;

    public UserRegistrationService(UserRepository users, RoleRepository roles, PasswordHasher hasher) {
        this.users = users;
        this.roles = roles;
        this.hasher = hasher;
    }

    /**
     * Creates a user with the INVESTOR role whose initial password is the user name; an existing user
     * is left alone.
     */
    @Transactional
    public void registerIfMissing(String userName) {
        UserName name = new UserName(userName);
        if (users.findByUserName(name).isEmpty()) {
            User user = User.create(new UserId(UUID.randomUUID()), name, name.value(), hasher);
            user.assignRole(roles.findByName(INVESTOR)
                    .orElseThrow(() -> new IllegalStateException("The INVESTOR role is missing")).roleId());
            users.add(user);
        }
    }

    @Transactional
    public void disableInvestors(Set<String> userNames) {
        forInvestors(userNames, user -> {
            user.disable();
            users.save(user);
        });
    }

    @Transactional
    public void enableInvestors(Set<String> userNames) {
        forInvestors(userNames, user -> {
            if (user.status() == UserStatus.DISABLED) {
                user.enable();
                users.save(user);
            }
        });
    }

    @Transactional
    public void removeInvestors(Set<String> userNames) {
        forInvestors(userNames, user -> users.remove(user.userId()));
    }

    /** Skips unknown names and users with any other role, such as staff linked to an investment. */
    private void forInvestors(Set<String> userNames, Consumer<User> change) {
        Optional<RoleId> investor = roles.findByName(INVESTOR).map(Role::roleId);
        userNames.forEach(userName -> users.findByUserName(new UserName(userName))
                .filter(user -> user.roles().stream().allMatch(role -> investor.filter(role::equals).isPresent()))
                .ifPresent(change));
    }
}
