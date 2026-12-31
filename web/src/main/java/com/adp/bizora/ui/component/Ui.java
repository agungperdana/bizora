package com.adp.bizora.ui.component;

import com.adp.bizora.ui.LocaleProvider;
import com.adp.bizora.ui.LocaleSupport;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Span;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Small helpers for building Bizora's Windows 11 style interface.
 */
public final class Ui {

    private static final String[] AVATAR_TONES = {"honey", "peach", "sage", "plum", "sky"};

    private Ui() {
    }

    public static Div div(String className, Component... children) {
        Div div = new Div(children);
        div.setClassName(className);
        return div;
    }

    public static Span text(String className, String value) {
        Span span = new Span(translate(value));
        if (className != null && !className.isEmpty()) {
            span.setClassName(className);
        }
        return span;
    }

    public static String translate(String key, Object... params) {
        return LocaleProvider.translateMessage(key, LocaleSupport.current(), params);
    }

    /** A round badge with a person's initials, in a color that stays the same for each id. */
    public static Div avatar(String name, long id) {
        Div avatar = div("avatar tone-" + AVATAR_TONES[(int) Math.floorMod(id, AVATAR_TONES.length)]);
        avatar.add(text("avatar-initials", initials(name)));
        avatar.getElement().setAttribute("aria-hidden", "true");
        return avatar;
    }

    static String initials(String name) {
        String letters = Arrays.stream(name.strip().split("\\s+"))
                .filter(part -> !part.isEmpty())
                .limit(2)
                .map(part -> part.substring(0, part.offsetByCodePoints(0, 1)))
                .collect(Collectors.joining());
        return letters.toUpperCase(Locale.ROOT);
    }

    /** A folder icon with a small emblem on its front, like the special folders in File Explorer. */
    public static Div folder(FluentIcon emblem) {
        Div folder = div("folder", ColorIcon.FOLDER.create(), div("folder-emblem", emblem.create()));
        folder.getElement().setAttribute("aria-hidden", "true");
        return folder;
    }

    /** The top of the details pane: a large icon, a name, and a short description. */
    public static Div detailsHeader(Component icon, String title, String subtitle) {
        return div("details-header", div("details-icon", icon), text("details-title", title),
                text("details-subtitle", subtitle));
    }

    /** A titled group of properties in the details pane. */
    public static Div properties(String title, Div... properties) {
        Div group = div("properties", text("properties-title", title));
        group.add(properties);
        return group;
    }

    /** A label and value in the details pane, such as "Phone" and the investor's number. */
    public static Div property(String label, String value) {
        return div("property", text("property-label", label), text("property-value", value));
    }

    /** A collapsible section with a heading, like "Quick access" on the File Explorer home page. */
    public static Div section(String title, Component... children) {
        Div body = div("section-body", children);
        NativeButton header = new NativeButton();
        header.addClassName("section-header");
        header.add(div("section-chevron", FluentIcon.CHEVRON_DOWN.create()), text("", title));
        header.getElement().setAttribute("aria-expanded", "true");
        Div section = div("section", header, body);
        header.addClickListener(event -> {
            boolean expand = !body.isVisible();
            body.setVisible(expand);
            section.setClassName("collapsed", !expand);
            header.getElement().setAttribute("aria-expanded", String.valueOf(expand));
        });
        return section;
    }

    /**
     * A message bar across the top of the content, like the Windows InfoBar.
     *
     * @param action an optional button, or {@code null}
     */
    public static Div infoBar(String title, String message, Component action) {
        Div bar = div("info-bar", div("info-bar-icon", FluentIcon.INFO.create()),
                div("info-bar-text", text("info-bar-title", title), text("info-bar-message", message)));
        if (action != null) {
            bar.add(action);
        }
        bar.getElement().setAttribute("role", "note");
        return bar;
    }

    /**
     * The message shown in an empty list, like "This folder is empty." in File Explorer.
     *
     * @param action an optional button, or {@code null}
     */
    public static Div emptyFolder(String title, String text, Component action) {
        Div empty = div("empty-folder", text("empty-title", title), text("empty-text", text));
        if (action != null) {
            empty.add(action);
        }
        return empty;
    }

    /**
     * A tile with a usage bar, like a drive in "This PC".
     *
     * @param ratio how full the bar is, from 0 to 1, or a negative number to hide the bar
     */
    public static Div drive(Component icon, String label, String value, String detail, double ratio) {
        Div copy = div("drive-copy", text("drive-label", label), text("drive-value", value));
        if (ratio >= 0) {
            Div fill = div("drive-fill");
            fill.getStyle().set("width", Math.round(Math.min(1, ratio) * 1000) / 10.0 + "%");
            copy.add(div("drive-bar", fill));
        }
        copy.add(text("drive-detail", detail));
        return div("drive", div("drive-icon", icon), copy);
    }
}
