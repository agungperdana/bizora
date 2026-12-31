package com.adp.bizora.ui.component;

import com.vaadin.flow.component.Svg;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bizora's line icons in the Windows 11 Fluent style, loaded from {@code /icons/ui}. They are drawn with
 * {@code currentColor}, so they take on the color of the surrounding text.
 */
public enum FluentIcon {
    INVESTMENTS("investments"),
    PRODUCTS("products"),
    SALES("sales"),
    USER("user"),
    USER_PLUS("user-plus"),
    MONEY_IN("money-in"),
    MONEY_OUT("money-out"),
    SEARCH("search"),
    ARROW_LEFT("arrow-left"),
    ARROW_RIGHT("arrow-right"),
    ARROW_UP("arrow-up"),
    REFRESH("refresh"),
    CHEVRON_RIGHT("chevron-right"),
    CHEVRON_DOWN("chevron-down"),
    GRID("grid"),
    SMALL_GRID("small-grid"),
    LIST("list"),
    OPEN("open"),
    DETAILS_PANE("details-pane"),
    INFO("info"),
    CHECK("check"),
    KEYBOARD("keyboard"),
    SETTINGS("settings"),
    SIGN_OUT("sign-out"),
    DISMISS("dismiss");

    private static final Map<String, String> CACHE = new ConcurrentHashMap<>();

    private final String file;

    FluentIcon(String file) {
        this.file = file;
    }

    public Svg create() {
        return svg("/icons/ui/" + file + ".svg", "fi");
    }

    static Svg svg(String path, String className) {
        Svg svg = new Svg(CACHE.computeIfAbsent(path, FluentIcon::load));
        svg.addClassName(className);
        svg.getElement().setAttribute("aria-hidden", "true");
        return svg;
    }

    private static String load(String path) {
        try (InputStream stream = FluentIcon.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IllegalStateException("Missing icon resource " + path);
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
