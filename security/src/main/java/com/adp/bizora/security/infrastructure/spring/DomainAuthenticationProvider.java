package com.adp.bizora.security.infrastructure.spring;

import com.adp.bizora.security.application.AuthenticationService;
import com.adp.bizora.security.application.AuthenticationService.AuthenticatedUser;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** Lets Spring Security check passwords with Bizora's own users. */
@Component
class DomainAuthenticationProvider implements AuthenticationProvider {
    private final AuthenticationService service;

    DomainAuthenticationProvider(AuthenticationService service) {
        this.service = service;
    }

    @Override
    public Authentication authenticate(Authentication authentication) {
        Object password = authentication.getCredentials();
        AuthenticatedUser user = service.login(authentication.getName(), password == null ? null : password.toString())
                .orElseThrow(() -> new BadCredentialsException("Wrong user name or password"));
        List<SimpleGrantedAuthority> authorities = new ArrayList<>(user.permissions().stream()
                .map(permission -> new SimpleGrantedAuthority("ROLE_" + permission.name())).toList());
        // The only role that is itself an authority: it opens the investor's own page.
        if (user.investor()) {
            authorities.add(new SimpleGrantedAuthority("ROLE_INVESTOR"));
        }
        return UsernamePasswordAuthenticationToken.authenticated(user.userName(), null, authorities);
    }

    @Override
    public boolean supports(Class<?> type) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(type);
    }
}
