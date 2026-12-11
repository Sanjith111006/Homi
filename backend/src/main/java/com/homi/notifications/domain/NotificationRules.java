package com.homi.notifications.domain;

import java.util.Optional;

/** Content rules of a notification (DATABASE.md §4.11, AGENTS.md §8.3). Pure checks. */
public final class NotificationRules {

    public static final int MAX_TITLE_LENGTH = 100;
    public static final int MAX_BODY_LENGTH = 300;
    /** FR-NOT-02: notifications are kept for 30 days. */
    public static final int RETENTION_DAYS = 30;
    /** DATABASE.md §12: push subscriptions unused for 90 days are deleted. */
    public static final int SUBSCRIPTION_RETENTION_DAYS = 90;

    private NotificationRules() {
    }

    /** Links stay inside the app: they start with {@code /} but not {@code //}. */
    public static boolean isInternalPath(String path) {
        return path == null || (path.startsWith("/") && !path.startsWith("//"));
    }

    /** Shortens text to {@code max} characters, ending with an ellipsis when cut. */
    public static String fit(String text, int max) {
        if (text == null || text.length() <= max) {
            return text;
        }
        return text.substring(0, max - 1) + "…";
    }

    /** Why a notification would be rejected, if it would be. */
    public static Optional<String> problem(String title, String linkPath) {
        if (title == null || title.isBlank()) {
            return Optional.of("A notification needs a title");
        }
        if (!isInternalPath(linkPath)) {
            return Optional.of("Notification links must be internal paths starting with /");
        }
        return Optional.empty();
    }
}
