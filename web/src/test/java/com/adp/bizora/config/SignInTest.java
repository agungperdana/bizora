package com.adp.bizora.config;

import com.adp.bizora.investment.application.InvestmentService;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:sign_in;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "bizora.admin.username=owner",
        "bizora.admin.password=owner-secret",
        "vaadin.launch-browser=false"
})
class SignInTest {
    @Autowired
    AuthenticationProvider provider;
    @Autowired
    InvestmentService investments;
    @Autowired
    WebApplicationContext context;
    @Autowired
    @Qualifier("springSecurityFilterChain")
    Filter security;

    @Test
    void theFirstAdministratorSignsInWithEveryPermission() {
        var result = provider.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated("owner", "owner-secret"));

        assertThat(result.getAuthorities()).extracting(GrantedAuthority::getAuthority)
                .contains("ROLE_INVESTMENT_VIEW_ALL", "ROLE_USER_CREATE", "ROLE_ROLE_UPDATE");
        assertThatThrownBy(() -> provider.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated("owner", "wrong-secret")))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    @WithMockUser(roles = "INVESTMENT_CREATE")
    void useCasesRefuseUsersWithoutThePermission() {
        assertThatThrownBy(investments::investments).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void theSignInPageAndItsAssetsArePublicButViewsNeedSigningIn() throws Exception {
        for (String path : new String[]{"/login", "/styles/bizora.css", "/branding/bizora-app-icon.svg",
                "/aura/aura.css"}) {
            assertThat(passesSecurity(path)).as(path).isTrue();
        }
        assertThat(passesSecurity("/users")).isFalse();
    }

    private boolean passesSecurity(String path) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(context.getServletContext(), "GET", path);
        request.setServletPath(path);
        MockFilterChain chain = new MockFilterChain();
        security.doFilter(request, new MockHttpServletResponse(), chain);
        return chain.getRequest() != null;
    }
}
