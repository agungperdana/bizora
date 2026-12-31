package com.adp.bizora.ui;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.server.VaadinSession;

import java.util.Locale;

public final class LocaleSupport {

    private static final String SESSION_ATTRIBUTE = LocaleSupport.class.getName() + ".locale";
    public static final Locale ENGLISH = Locale.forLanguageTag("en-US");
    public static final Locale INDONESIAN = Locale.forLanguageTag("id-ID");

    private LocaleSupport() {
    }

    public static Locale current() {
        UI ui = UI.getCurrent();
        return ui == null ? ENGLISH : supported(ui.getLocale());
    }

    public static void initialize(UI ui) {
        VaadinSession session = ui.getSession();
        Object saved = session.getAttribute(SESSION_ATTRIBUTE);
        Locale locale = saved instanceof Locale selected ? supported(selected) : supported(ui.getLocale());
        ui.setLocale(locale);
        session.setAttribute(SESSION_ATTRIBUTE, locale);
    }

    public static void select(Locale locale) {
        Locale selected = supported(locale);
        VaadinSession.getCurrent().setAttribute(SESSION_ATTRIBUTE, selected);
        UI.getCurrent().setLocale(selected);
        UI.getCurrent().getPage().reload();
    }

    public static String label(Locale locale) {
        return locale.getLanguage().equals("id") ? "Bahasa Indonesia" : "English (US)";
    }

    private static Locale supported(Locale locale) {
        return locale != null && locale.getLanguage().equals("id") ? INDONESIAN : ENGLISH;
    }
}
