package com.adp.bizora.ui;

import com.vaadin.flow.i18n.I18NProvider;
import org.springframework.stereotype.Component;

import java.text.MessageFormat;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

@Component
public class LocaleProvider implements I18NProvider {

    private static final String BUNDLE = "i18n.messages";
    private static final List<Locale> LOCALES = List.of(Locale.forLanguageTag("en-US"), Locale.forLanguageTag("id-ID"));

    @Override
    public List<Locale> getProvidedLocales() {
        return LOCALES;
    }

    @Override
    public String getTranslation(String key, Locale locale, Object... params) {
        return translateMessage(key, locale, params);
    }

    public static String translateMessage(String key, Locale locale, Object... params) {
        Locale supported = locale != null && locale.getLanguage().equals("id") ? LOCALES.get(1) : LOCALES.get(0);
        ResourceBundle messages = ResourceBundle.getBundle(BUNDLE, supported);
        String message = messages.containsKey(key) ? messages.getString(key) : key;
        return params.length == 0 ? message : new MessageFormat(message.replace("'", "''"), supported).format(params);
    }
}
