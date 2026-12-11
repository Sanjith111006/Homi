package com.homi.notifications.application;

import java.util.List;

/** API.md §7.7 {@code NotificationSettings}. */
public record NotificationSettings(boolean pushPermissionRegistered, List<TypeSetting> types) {

    public record TypeSetting(NotificationType type, boolean enabled) {
    }
}
