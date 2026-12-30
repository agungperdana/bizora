package com.adp.bizora.security.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserTest {
    private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

    private final PasswordHasher hasher = new PasswordHasher() {
        @Override
        public String hash(String plainPassword) {
            return "hashed:" + plainPassword;
        }

        @Override
        public boolean matches(String plainPassword, String hash) {
            return hash(plainPassword).equals(hash);
        }
    };
    private final User user = User.create(new UserId(UUID.randomUUID()), new UserName("sari"), "first-secret", hasher);

    @Test
    void locksAfterFiveWrongPasswordsUntilUnlocked() {
        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> user.login("wrong-secret", hasher, NOW)).isInstanceOf(IllegalArgumentException.class);
        }
        assertThat(user.status()).isEqualTo(UserStatus.LOCKED);
        assertThatThrownBy(() -> user.login("first-secret", hasher, NOW)).hasMessage("Wrong user name or password");

        user.unlock();
        user.login("first-secret", hasher, NOW);
        assertThat(user.isLoggedIn()).isTrue();
    }

    @Test
    void getsPermissionsOnlyFromAssignedRolesWhileActive() {
        Role cashier = Role.create(new RoleId(UUID.randomUUID()), new RoleName("cashier"));
        cashier.grant(Permission.INVESTMENT_ADD_MONEY);
        Role other = Role.create(new RoleId(UUID.randomUUID()), new RoleName("other"));
        other.grant(Permission.INVESTMENT_CLOSE);
        user.assignRole(cashier.roleId());

        assertThat(user.permissions(List.of(cashier, other))).containsExactly(Permission.INVESTMENT_ADD_MONEY);
        user.disable();
        assertThat(user.permissions(List.of(cashier, other))).isEmpty();
        assertThatThrownBy(() -> user.login("first-secret", hasher, NOW)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void logsInOnlyWithTheRightPasswordAndLogsOut() {
        assertThatThrownBy(() -> user.login("wrong-secret", hasher, NOW)).isInstanceOf(IllegalArgumentException.class);
        assertThat(user.isLoggedIn()).isFalse();
        assertThatThrownBy(() -> user.logout(NOW)).isInstanceOf(IllegalStateException.class);

        user.login("first-secret", hasher, NOW);
        assertThat(user.isLoggedIn()).isTrue();
        user.logout(NOW.plusSeconds(60));
        assertThat(user.isLoggedIn()).isFalse();
        assertThat(user.lastLogoutAt()).isEqualTo(NOW.plusSeconds(60));
    }

    @Test
    void changesPasswordOnlyWithTheCurrentOneAndAValidNewOne() {
        assertThatThrownBy(() -> user.changePassword("wrong-secret", "second-secret", hasher))
                .hasMessage("Current password is wrong");
        assertThatThrownBy(() -> user.changePassword("first-secret", "first-secret", hasher))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> user.changePassword("first-secret", "short", hasher))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> user.changePassword("first-secret", "x".repeat(73), hasher))
                .isInstanceOf(IllegalArgumentException.class);

        user.changePassword("first-secret", "second-secret", hasher);
        user.login("second-secret", hasher, NOW);
        assertThat(user.password().toString()).doesNotContain("second-secret");
    }
}
