package com.adp.bizora.ui.signin;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.server.VaadinSession;

import java.util.Optional;

/**
 * Who is signed in to this browser session. Bizora doesn't check sign-ins yet: every attempt succeeds,
 * and the name is only kept for the session.
 */
public final class CurrentUser {

    /** The name used when someone signs in without typing one. */
    public static final String DEFAULT_NAME = "Owner";

    public enum Method {
        PASSWORD("Signed in with a password"),
        GOOGLE("Signed in with Google");

        private final String description;

        Method(String description) {
            this.description = description;
        }

        public String description() {
            return description;
        }
    }

    public record SignedIn(String name, Method method) {
    }

    private static final String USER = CurrentUser.class.getName() + ".user";
    private static final String DESTINATION = CurrentUser.class.getName() + ".destination";

    private CurrentUser() {
    }

    public static Optional<SignedIn> get() {
        VaadinSession session = VaadinSession.getCurrent();
        return session != null && session.getAttribute(USER) instanceof SignedIn user
                ? Optional.of(user) : Optional.empty();
    }

    /** The signed-in name, or {@link #DEFAULT_NAME} when nobody is signed in. */
    public static String name() {
        return get().map(SignedIn::name).orElse(DEFAULT_NAME);
    }

    static void signIn(String name, Method method) {
        String trimmed = name == null ? "" : name.strip();
        VaadinSession.getCurrent().setAttribute(USER, new SignedIn(trimmed.isEmpty() ? DEFAULT_NAME : trimmed, method));
    }

    /** Ends the session, which also forgets the session's settings, and shows the sign-in page. */
    public static void signOut() {
        UI.getCurrent().getPage().setLocation(LoginView.ROUTE);
        VaadinSession.getCurrent().getSession().invalidate();
    }

    /** Remembers the page someone asked for before signing in, so they can continue there. */
    static void rememberDestination(String location) {
        VaadinSession.getCurrent().setAttribute(DESTINATION, location);
    }

    /** The page to show after signing in, or an empty string for Home. */
    static String takeDestination() {
        VaadinSession session = VaadinSession.getCurrent();
        Object destination = session.getAttribute(DESTINATION);
        session.setAttribute(DESTINATION, null);
        return destination instanceof String location ? location : "";
    }
}
