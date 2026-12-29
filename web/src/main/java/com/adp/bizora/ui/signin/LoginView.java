package com.adp.bizora.ui.signin;

import com.adp.bizora.ui.component.ColorIcon;
import com.adp.bizora.ui.component.Company;
import com.adp.bizora.ui.component.FluentIcon;
import com.adp.bizora.ui.component.Ui;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.textfield.Autocomplete;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * The sign-in page: a user name and password, or a Google account. Sign-ins aren't checked yet, so
 * every attempt opens Bizora.
 */
@Route(LoginView.ROUTE)
@PageTitle("Sign in \u00B7 Bizora")
public class LoginView extends Main {

    public static final String ROUTE = "login";
    static final String GOOGLE_NAME = "Google user";

    final TextField userName = new TextField("User name");
    final PasswordField password = new PasswordField("Password");
    final Button signIn = new Button("Sign in", event -> signIn(userName.getValue(), CurrentUser.Method.PASSWORD));
    final Button google = new Button("Continue with Google", event -> signIn(GOOGLE_NAME, CurrentUser.Method.GOOGLE));

    public LoginView(Company company) {
        addClassName("login");

        Image logo = new Image("branding/bizora-app-icon.svg", "");
        logo.addClassName("login-logo");
        H1 title = new H1("Sign in to " + company.displayName());
        title.addClassName("login-title");

        userName.setAutocomplete(Autocomplete.USERNAME);
        userName.setAutofocus(true);
        password.setAutocomplete(Autocomplete.CURRENT_PASSWORD);
        userName.addClassName("login-field");
        password.addClassName("login-field");

        signIn.addClassNames("accent-button", "login-button");
        signIn.addClickShortcut(Key.ENTER);
        google.addClassNames("login-button", "google-button");
        google.setPrefixComponent(ColorIcon.GOOGLE.create());

        Div card = Ui.div("login-card",
                Ui.div("login-head", logo, title, Ui.text("login-subtitle", company.name().isPresent()
                        ? "Investments, products, and sales, managed with Bizora."
                        : "Your investments, products, and sales in one place.")),
                google,
                Ui.div("login-divider", Ui.text("", "or use your Bizora account")),
                userName, password, signIn,
                Ui.div("login-note", Ui.div("login-note-icon", FluentIcon.INFO.create()),
                        Ui.text("", "Sign-in isn't checked yet. Any user name and password will open Bizora.")));

        add(card);
    }

    private void signIn(String name, CurrentUser.Method method) {
        CurrentUser.signIn(name, method);
        UI.getCurrent().navigate(CurrentUser.takeDestination());
    }
}
