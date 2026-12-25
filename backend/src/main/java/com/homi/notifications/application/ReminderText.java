package com.homi.notifications.application;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Wording shared by every {@link ReminderSource}, so task and chore reminders read the same. */
public final class ReminderText {

    /** 12-hour time with AM/PM (DESIGN §14.4, ADR 0025). */
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private ReminderText() {
    }

    /** {@code "Due at 8:00 PM"}. */
    public static String dueAt(LocalTime dueTime) {
        return "Due at " + TIME.format(dueTime);
    }
}
