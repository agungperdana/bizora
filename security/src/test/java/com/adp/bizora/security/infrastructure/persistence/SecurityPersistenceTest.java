package com.adp.bizora.security.infrastructure.persistence;

import com.adp.bizora.security.application.RoleService;
import com.adp.bizora.security.application.UserService;
import com.adp.bizora.security.domain.Permission;
import com.adp.bizora.security.domain.Role;
import com.adp.bizora.security.domain.User;
import com.adp.bizora.security.domain.UserStatus;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=validate",
        includeFilters = @ComponentScan.Filter(Component.class))
class SecurityPersistenceTest {
    @Autowired
    UserService users;
    @Autowired
    RoleService roles;
    @Autowired
    EntityManager entityManager;

    @Test
    void storesRolesAndUsersWithHashedPasswords() {
        Role staff = roles.create("staff", Set.of(Permission.INVESTMENT_CREATE, Permission.INVESTMENT_CLOSE));
        roles.setPermissions(staff.roleId().value(), Set.of(Permission.INVESTMENT_CREATE));
        users.create("sari", "first-secret", Set.of(staff.roleId().value()));
        entityManager.flush();
        entityManager.clear();

        User sari = users.users().getFirst();
        assertThat(sari.password().hash()).startsWith("$2");
        assertThat(sari.permissions(roles.roles())).containsExactly(Permission.INVESTMENT_CREATE);
        assertThat(roles.roles()).extracting(role -> role.name().value()).containsExactly("ADMIN", "INVESTOR", "STAFF");

        users.changePassword(sari.userId().value(), "first-secret", "second-secret");
        users.disable(sari.userId().value());
        entityManager.flush();
        entityManager.clear();
        assertThat(users.users().getFirst().status()).isEqualTo(UserStatus.DISABLED);
        assertThatThrownBy(() -> users.create("sari", "first-secret", Set.of())).hasMessageContaining("taken");
    }

    @Test
    void keepsOneActiveAdministrator() {
        UUID admin = roles.roles().getFirst().roleId().value();
        UUID first = users.create("first", "first-secret", Set.of(admin)).userId().value();

        assertThatThrownBy(() -> users.disable(first)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> users.setRoles(first, Set.of())).isInstanceOf(IllegalStateException.class);

        users.create("second", "first-secret", Set.of(admin));
        users.disable(first);
    }
}
