package com.adp.bizora.ui.component;

import com.vaadin.flow.component.Svg;

/**
 * Full-color item icons, like the file and folder icons in Windows 11 File Explorer,
 * loaded from {@code /icons/color}. They scale to the size of their container.
 */
public enum ColorIcon {
    HOME("house"),
    FOLDER("folder"),
    PACKAGE("package"),
    RECEIPT("receipt"),
    DEPOSIT("deposit"),
    WITHDRAWAL("withdrawal"),
    WALLET("wallet"),
    GOOGLE("google");

    private final String file;

    ColorIcon(String file) {
        this.file = file;
    }

    public Svg create() {
        return FluentIcon.svg("/icons/color/" + file + ".svg", "fi-color");
    }
}
