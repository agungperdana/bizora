package com.adp.bizora.ui;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.server.AppShellSettings;
import com.vaadin.flow.theme.aura.Aura;

@StyleSheet(Aura.STYLESHEET)
@StyleSheet("styles/bizora.css")
public class AppShell implements AppShellConfigurator {

    @Override
    public void configurePage(AppShellSettings settings) {
        settings.addFavIcon("icon", "branding/bizora-favicon.svg", "any");
        settings.addLink("apple-touch-icon", "branding/bizora-app-icon.png");
        settings.addMetaTag("theme-color", "#EEEAF3");
    }
}
