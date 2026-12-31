package com.adp.bizora.ui.signin;

import com.adp.bizora.ui.component.Company;
import com.adp.bizora.ui.component.Ui;
import com.adp.bizora.ui.LocaleSupport;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.login.LoginForm;
import com.vaadin.flow.component.login.LoginI18n;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.AfterNavigationObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

import java.util.Locale;

/** The sign-in page. The form posts to "login", where the server checks the user name and password. */
@Route(LoginView.ROUTE)
@PageTitle("Sign in \u00B7 Bizora")
@AnonymousAllowed
public class LoginView extends Main implements BeforeEnterObserver, AfterNavigationObserver {

    public static final String ROUTE = "login";

    private final SignedInUser user;
    final LoginForm form = new LoginForm();

    public LoginView(Company company, SignedInUser user) {
        this.user = user;
        addClassName("login");

        Image logo = new Image("branding/bizora-app-icon.svg", "");
        logo.addClassName("login-logo");
        H1 title = new H1(Ui.translate("Sign in to {0}", company.displayName()));
        title.addClassName("login-title");

        LoginI18n i18n = LoginI18n.createDefault();
        i18n.getForm().setTitle("");
        i18n.getForm().setUsername(Ui.translate("User name"));
        i18n.getForm().setPassword(Ui.translate("Password"));
        i18n.getForm().setSubmit(Ui.translate("Sign in"));
        i18n.getForm().setForgotPassword(Ui.translate("Forgot password"));
        i18n.getErrorMessage().setTitle(Ui.translate("Couldn't sign in"));
        i18n.getErrorMessage().setMessage(Ui.translate("Check the user name and password. After several wrong "
                + "passwords, an administrator has to unlock the account."));
        form.setI18n(i18n);
        form.setAction(ROUTE);
        form.setForgotPasswordButtonVisible(false);

        Select<Locale> language = new Select<>();
        language.setLabel(Ui.translate("Language"));
        language.setItems(LocaleSupport.ENGLISH, LocaleSupport.INDONESIAN);
        language.setItemLabelGenerator(locale -> Ui.translate(LocaleSupport.label(locale)));
        language.setValue(LocaleSupport.current());
        language.addValueChangeListener(event -> {
            if (event.isFromClient() && event.getValue() != null) {
                LocaleSupport.select(event.getValue());
            }
        });
        language.addClassName("language-select");

        Div card = Ui.div("login-card",
                Ui.div("login-head", logo, title, Ui.text("login-subtitle", company.name().isPresent()
                        ? "Investments, products, and sales, managed with Bizora."
                        : "Your investments, products, and sales in one place.")),
                form, language);

        add(card);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!user.name().isEmpty()) {
            event.forwardTo("");
            return;
        }
        form.setError(event.getLocation().getQueryParameters().getParameters().containsKey("error"));
    }

    @Override
    public void afterNavigation(AfterNavigationEvent event) {
        getUI().ifPresent(ui -> ui.getPage().setTitle(Ui.translate("Sign in \u00B7 Bizora")));
    }
}
