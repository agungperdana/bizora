package com.adp.bizora.ui.component;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.notification.Notification;

/**
 * Toast messages in the corner of the screen, styled like Windows 11 notifications.
 */
public final class Notifications {

    private Notifications() {
    }

    public static void success(String message) {
        show(message, "success");
    }

    public static void info(String message) {
        show(message, "info");
    }

    private static void show(String message, String kind) {
        if (UI.getCurrent() == null) {
            return;
        }
        Image mark = new Image("branding/bizora-favicon.svg", "");
        mark.addClassName("toast-mark");
        Notification notification = new Notification(
                Ui.div("toast toast-" + kind, Ui.div("toast-app", mark, Ui.text("", "Bizora")),
                        Ui.text("toast-message", message)));
        notification.setDuration(4000);
        notification.setPosition(Notification.Position.BOTTOM_END);
        notification.addClassName("app-toast");
        notification.open();
    }
}
