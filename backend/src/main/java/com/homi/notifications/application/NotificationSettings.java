package com.homi.notifications.application;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** API.md §7.7 {@code NotificationSettings}. */
public record NotificationSettings(boolean pushPermissionRegistered, List<TypeSetting> types) {

    @Schema(name = "NotificationTypeSetting")
    public record TypeSetting(NotificationType type, boolean enabled) {
    }
}
