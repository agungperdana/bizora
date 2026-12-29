package com.adp.bizora.ui.signin;

import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.springframework.stereotype.Component;

/**
 * Sends people who haven't signed in to the sign-in page, and people who have signed in on to Home.
 */
@Component
public class SignInGuard implements VaadinServiceInitListener {

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.getSource().addUIInitListener(init -> init.getUI().addBeforeEnterListener(SignInGuard::check));
    }

    static void check(BeforeEnterEvent event) {
        boolean signedIn = CurrentUser.get().isPresent();
        boolean toSignIn = event.getNavigationTarget() == LoginView.class;
        if (!signedIn && !toSignIn) {
            CurrentUser.rememberDestination(event.getLocation().getPathWithQueryParameters());
            event.forwardTo(LoginView.class);
        } else if (signedIn && toSignIn) {
            event.forwardTo("");
        }
    }
}
