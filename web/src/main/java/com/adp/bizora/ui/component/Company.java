package com.adp.bizora.ui.component;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.router.AfterNavigationEvent;
import com.vaadin.flow.router.HasDynamicTitle;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Optional;

/**
 * The name of the company using Bizora, set with {@code bizora.company-name}. When it is set, it is shown
 * beside the logo, on the sign-in page, in the user menu, and in the browser tab title instead of
 * "Bizora". When it is empty, Bizora shows its own name.
 */
@org.springframework.stereotype.Component
public class Company implements VaadinServiceInitListener {

    static final String TITLE_SUFFIX = " \u00B7 Bizora";

    private final String name;

    @Autowired
    public Company(BizoraProperties properties) {
        this(properties.companyName());
    }

    public Company(String name) {
        this.name = name == null ? "" : name.strip().replaceAll("\\s+", " ");
    }

    public Optional<String> name() {
        return name.isEmpty() ? Optional.empty() : Optional.of(name);
    }

    /** The company name, or "Bizora" when none is set. */
    public String displayName() {
        return name().orElse("Bizora");
    }

    /** A page title such as "Home · Bizora", with the company name in place of "Bizora". */
    String title(String pageTitle) {
        if (name.isEmpty() || pageTitle == null || !pageTitle.endsWith(TITLE_SUFFIX)) {
            return pageTitle;
        }
        return pageTitle.substring(0, pageTitle.length() - TITLE_SUFFIX.length()) + " \u00B7 " + name;
    }

    @Override
    public void serviceInit(ServiceInitEvent event) {
        if (!name.isEmpty()) {
            event.getSource().addUIInitListener(init -> init.getUI().addAfterNavigationListener(this::retitle));
        }
    }

    private void retitle(AfterNavigationEvent event) {
        if (event.getActiveChain().isEmpty() || !(event.getActiveChain().getFirst() instanceof Component view)) {
            return;
        }
        String pageTitle = view instanceof HasDynamicTitle dynamic ? dynamic.getPageTitle()
                : Optional.ofNullable(view.getClass().getAnnotation(PageTitle.class)).map(PageTitle::value).orElse(null);
        String title = title(pageTitle);
        if (title != null && !title.equals(pageTitle)) {
            // The router sets the page's own title after navigation listeners run, so replace it just
            // before the response goes to the browser.
            UI ui = UI.getCurrent();
            ui.beforeClientResponse(ui, context -> ui.getPage().setTitle(title));
        }
    }
}
