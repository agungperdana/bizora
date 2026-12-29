package com.adp.bizora.ui.signin;

import com.adp.bizora.ui.investment.InvestmentsView;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.Location;
import com.vaadin.flow.server.VaadinSession;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SignInTest {

    private final Map<String, Object> attributes = new HashMap<>();
    // Vaadin holds the current session weakly, so the test keeps it reachable.
    private final VaadinSession session = mock(VaadinSession.class);

    @BeforeEach
    void session() {
        when(session.getAttribute(anyString())).thenAnswer(call -> attributes.get(call.<String>getArgument(0)));
        doAnswer(call -> attributes.put(call.getArgument(0), call.getArgument(1)))
                .when(session).setAttribute(anyString(), any());
        VaadinSession.setCurrent(session);
    }

    @AfterEach
    void clear() {
        VaadinSession.setCurrent(null);
    }

    private static BeforeEnterEvent navigation(Class<?> target, String path) {
        BeforeEnterEvent event = mock(BeforeEnterEvent.class);
        when(event.getNavigationTarget()).thenAnswer(call -> target);
        when(event.getLocation()).thenReturn(new Location(path));
        return event;
    }

    @Test
    void pagesNeedSigningInAndContinueWhereTheUserWasGoing() {
        BeforeEnterEvent event = navigation(InvestmentsView.class, "investments");
        SignInGuard.check(event);

        verify(event).forwardTo(LoginView.class);
        assertThat(CurrentUser.takeDestination()).isEqualTo("investments");
        assertThat(CurrentUser.takeDestination()).isEmpty();
    }

    @Test
    void anyUserNameSignsIn() {
        CurrentUser.signIn("  Sari  ", CurrentUser.Method.PASSWORD);
        assertThat(CurrentUser.name()).isEqualTo("Sari");

        CurrentUser.signIn(" ", CurrentUser.Method.PASSWORD);
        assertThat(CurrentUser.get()).hasValue(
                new CurrentUser.SignedIn(CurrentUser.DEFAULT_NAME, CurrentUser.Method.PASSWORD));

        BeforeEnterEvent page = navigation(InvestmentsView.class, "investments");
        SignInGuard.check(page);
        verify(page, never()).forwardTo(LoginView.class);

        BeforeEnterEvent signInPage = navigation(LoginView.class, "login");
        SignInGuard.check(signInPage);
        verify(signInPage).forwardTo("");
    }
}
