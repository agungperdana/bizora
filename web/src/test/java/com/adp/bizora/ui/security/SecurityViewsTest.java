package com.adp.bizora.ui.security;

import com.adp.bizora.security.application.RoleService;
import com.adp.bizora.security.application.UserService;
import com.adp.bizora.security.domain.Permission;
import com.adp.bizora.security.domain.User;
import com.adp.bizora.ui.signin.SignedInUser;
import com.adp.bizora.ui.investment.InvestmentView;
import com.adp.bizora.ui.investment.InvestmentsView;
import com.vaadin.flow.server.auth.AccessAnnotationChecker;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.servletapi.SecurityContextHolderAwareRequestWrapper;
import org.springframework.security.test.context.support.WithMockUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:security_web;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=validate",
        "vaadin.launch-browser=false"
})
class SecurityViewsTest {
    @Autowired
    UserService users;
    @Autowired
    RoleService roles;
    @Autowired
    SecurityDialogs dialogs;

    @Test
    void theAdministratorMayOpenEveryProtectedView() {
        var authorities = java.util.Arrays.stream(Permission.values())
                .map(permission -> new SimpleGrantedAuthority("ROLE_" + permission.name())).toList();
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken("admin", "n/a", java.util.List.copyOf(authorities)));
        try {
            var request = new SecurityContextHolderAwareRequestWrapper(new MockHttpServletRequest(), "ROLE_");
            var checker = new AccessAnnotationChecker();
            for (Class<?> view : java.util.List.of(RolesView.class, UsersView.class,
                    InvestmentView.class, InvestmentsView.class)) {
                assertThat(checker.hasAccess(view, request)).as(view.getSimpleName()).isTrue();
            }
            // Every permission is still not the INVESTOR role.
            assertThat(checker.hasAccess(com.adp.bizora.ui.investment.InvestorView.class, request)).isFalse();
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    void permissionGridShowsAndReturnsEveryPermission() {
        PermissionGrid grid = new PermissionGrid();
        grid.setValue(java.util.EnumSet.allOf(Permission.class));
        assertThat(grid.value()).containsExactlyInAnyOrder(Permission.values());
        grid.setValue(Set.of(Permission.USER_VIEW));
        assertThat(grid.value()).containsExactly(Permission.USER_VIEW);
    }

    @Test
    @WithMockUser(authorities = {"ROLE_USER_VIEW", "ROLE_USER_CREATE", "ROLE_ROLE_VIEW", "ROLE_ROLE_CREATE"})
    void viewsAndDialogsBuildFromStoredData() {
        var staff = roles.create("staff", Set.of(Permission.INVESTMENT_CREATE));
        User user = users.create("sari", "first-secret", Set.of(staff.roleId().value()));

        SignedInUser signedIn = org.mockito.Mockito.mock(SignedInUser.class);
        new UsersView(users, roles, dialogs, signedIn);
        new RolesView(roles, dialogs, signedIn);
        assertThat(dialogs.userRolesDialog(user, () -> {
        }).getHeaderTitle()).isEqualTo("Roles of sari");
        assertThat(dialogs.permissionsDialog(staff, () -> {
        }).getHeaderTitle()).isEqualTo("Permissions of STAFF");
    }
}
