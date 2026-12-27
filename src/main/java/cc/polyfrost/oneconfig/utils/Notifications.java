package cc.polyfrost.oneconfig.utils;

import org.polyfrost.oneconfig.api.notifications.v1.NotificationType;

import java.util.List;

public final class Notifications {
    public static final Notifications INSTANCE = new Notifications();
    private static final float DEFAULT_DURATION = 4000f;

    private Notifications() {
    }

    public void send(String title, String message, float duration, Runnable action) {
        org.polyfrost.oneconfig.api.notifications.v1.Notifications.send(title, message, NotificationType.INFO, null, null, (long) duration, false, null, List.of(), action);
    }

    public void send(String title, String message, Runnable action) {
        send(title, message, DEFAULT_DURATION, action);
    }

    public void send(String title, String message, float duration) {
        send(title, message, duration, null);
    }

    public void send(String title, String message) {
        send(title, message, DEFAULT_DURATION, null);
    }
}
