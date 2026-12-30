package com.adp.bizora.config;

import com.adp.bizora.investment.application.CurrentAccount;
import com.adp.bizora.security.domain.Permission;
import com.adp.bizora.ui.signin.SignedInUser;
import com.vaadin.flow.spring.security.AuthenticationContext;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
class SpringSignedInUser implements SignedInUser, CurrentAccount {
    private final AuthenticationContext context;

    SpringSignedInUser(AuthenticationContext context) {
        this.context = context;
    }

    @Override
    public Optional<String> accountName() {
        return context.getPrincipalName();
    }

    @Override
    public String name() {
        return context.getPrincipalName().orElse("");
    }

    @Override
    public boolean may(Permission permission) {
        return hasAuthority("ROLE_" + permission.name());
    }

    @Override
    public boolean isInvestor() {
        return hasAuthority("ROLE_INVESTOR");
    }

    private boolean hasAuthority(String authority) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(granted -> authority.equals(granted.getAuthority()));
    }

    @Override
    public void signOut() {
        context.logout();
    }
}
