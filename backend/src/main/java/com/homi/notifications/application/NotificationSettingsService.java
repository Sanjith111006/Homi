package com.homi.notifications.application;

import com.homi.accounts.application.NotificationPreferences;
import com.homi.common.error.ValidationException;
import com.homi.common.security.HouseholdContext;
import com.homi.notifications.persistence.PushSubscriptionRepository;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Per-type notification toggles (US-74, API.md §8.2 {@code /me/notification-settings}). */
@Service
public class NotificationSettingsService {

    private final NotificationPreferences preferences;
    private final PushSubscriptionRepository subscriptions;

    NotificationSettingsService(NotificationPreferences preferences, PushSubscriptionRepository subscriptions) {
        this.preferences = preferences;
        this.subscriptions = subscriptions;
    }

    @Transactional(readOnly = true)
    public NotificationSettings get(HouseholdContext context) {
        Set<String> disabled = preferences.findDisabledTypes(context.userId());
        List<NotificationSettings.TypeSetting> types = Arrays.stream(NotificationType.values())
                .map(type -> new NotificationSettings.TypeSetting(type, !disabled.contains(type.name())))
                .toList();
        return new NotificationSettings(subscriptions.existsByUserId(context.userId()), types);
    }

    /** Replaces all toggles; every one of the 8 types must appear exactly once (API.md §8.2). */
    @Transactional
    public NotificationSettings replace(HouseholdContext context, Map<NotificationType, Boolean> enabledByType,
                                        int entries) {
        if (entries != NotificationType.values().length
                || !enabledByType.keySet().equals(EnumSet.allOf(NotificationType.class))) {
            throw ValidationException.ofField("types", "INVALID_VALUE", "Send each of the 8 notification types once.");
        }
        Set<String> disabled = enabledByType.entrySet().stream()
                .filter(entry -> !entry.getValue())
                .map(entry -> entry.getKey().name())
                .collect(Collectors.toSet());
        preferences.replaceDisabledTypes(context.userId(), disabled);
        return get(context);
    }
}
