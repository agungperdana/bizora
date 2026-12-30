package com.adp.bizora.security.domain;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RoleTest {

    @Test
    void grantsAndRevokesPermissions() {
        Role role = Role.create(new RoleId(UUID.randomUUID()), new RoleName(" staff "));
        role.grant(Permission.INVESTMENT_CREATE);
        assertThat(role.name().value()).isEqualTo("STAFF");
        assertThat(role.permissions()).containsExactly(Permission.INVESTMENT_CREATE);

        role.revoke(Permission.INVESTMENT_CREATE);
        assertThat(role.permissions()).isEmpty();
    }

    @Test
    void protectsTheAdministratorRole() {
        Role admin = Role.administrator(new RoleId(UUID.randomUUID()));

        assertThat(admin.permissions()).containsExactlyInAnyOrder(Permission.values());
        assertThatThrownBy(() -> admin.revoke(Permission.USER_UPDATE)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> Role.create(new RoleId(UUID.randomUUID()), new RoleName("admin")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
