package com.homi.notifications.api;

import com.homi.common.error.ValidationException;
import com.homi.common.security.HouseholdContext;
import com.homi.common.web.PageResponse;
import com.homi.notifications.application.NotificationCentre;
import com.homi.notifications.application.NotificationSettings;
import com.homi.notifications.application.NotificationSettingsService;
import com.homi.notifications.application.NotificationType;
import com.homi.notifications.application.NotificationView;
import com.homi.notifications.application.PushSubscriptionService;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.annotation.Nullable;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** API.md §8.12 Notifications and push, and §8.2 {@code /me/notification-settings}. All USER-level. */
@RestController
@RequestMapping("/api/v1")
class NotificationController {

    /** API.md §6.1: page size default 50, maximum 100. */
    private static final int MAX_PAGE_SIZE = 100;

    private final NotificationCentre centre;
    private final NotificationSettingsService settings;
    private final PushSubscriptionService subscriptions;

    NotificationController(NotificationCentre centre, NotificationSettingsService settings,
                           PushSubscriptionService subscriptions) {
        this.centre = centre;
        this.settings = settings;
        this.subscriptions = subscriptions;
    }

    @GetMapping("/notifications")
    PageResponse<NotificationResponse> list(HouseholdContext context,
                                            @RequestParam(defaultValue = "false") boolean unreadOnly,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "50") int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw ValidationException.ofField(page < 0 ? "page" : "size", "OUT_OF_RANGE", "This value is out of range.");
        }
        PageResponse<NotificationView> found = centre.list(context, unreadOnly, page, size);
        return new PageResponse<>(found.items().stream().map(NotificationResponse::from).toList(), found.page(),
                found.size(), found.totalItems(), found.totalPages());
    }

    @GetMapping("/notifications/unread-count")
    UnreadCount unreadCount(HouseholdContext context) {
        return new UnreadCount(centre.unreadCount(context));
    }

    @PostMapping("/notifications/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void markRead(HouseholdContext context, @PathVariable UUID id) {
        centre.markRead(context, id);
    }

    @PostMapping("/notifications/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void markAllRead(HouseholdContext context) {
        centre.markAllRead(context);
    }

    @GetMapping("/me/notification-settings")
    NotificationSettings getSettings(HouseholdContext context) {
        return settings.get(context);
    }

    @PutMapping("/me/notification-settings")
    NotificationSettings replaceSettings(HouseholdContext context, @Valid @RequestBody SettingsRequest request) {
        Map<NotificationType, Boolean> byType = new EnumMap<>(NotificationType.class);
        request.types().forEach(entry -> byType.put(entry.type(), entry.enabled()));
        return settings.replace(context, byType, request.types().size());
    }

    @PostMapping("/push-subscriptions")
    @ApiResponse(responseCode = "201", description = "This browser is now registered",
            content = @Content(schema = @Schema(implementation = SubscriptionId.class)))
    @ApiResponse(responseCode = "200", description = "Already registered (or moved from another user)",
            content = @Content(schema = @Schema(implementation = SubscriptionId.class)))
    ResponseEntity<SubscriptionId> register(HouseholdContext context, @Valid @RequestBody RegisterRequest request) {
        PushSubscriptionService.Registration registration =
                subscriptions.register(context, request.fcmToken(), request.userAgent());
        return ResponseEntity.status(registration.created() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(new SubscriptionId(registration.id()));
    }

    /** POST with a body so the token never appears in a URL or log (API.md §8.12). */
    @PostMapping("/push-subscriptions/unregister")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void unregister(HouseholdContext context, @Valid @RequestBody UnregisterRequest request) {
        subscriptions.unregister(context, request.fcmToken());
    }

    /** API.md §7.7 {@code Notification}. */
    @Schema(name = "Notification")
    record NotificationResponse(UUID id, NotificationType type, String title, @Nullable String body,
                                @Nullable String targetPath,
                                boolean read, Instant createdAt) {

        static NotificationResponse from(NotificationView view) {
            return new NotificationResponse(view.id(), view.type(), view.title(), view.body(), view.targetPath(),
                    view.read(), view.createdAt());
        }
    }

    record UnreadCount(long count) {
    }

    record SettingsRequest(@NotNull @Size(min = 8, max = 8) List<@Valid @NotNull TypeToggle> types) {

        @Schema(name = "NotificationTypeToggle")
        record TypeToggle(@NotNull NotificationType type, @NotNull Boolean enabled) {
        }
    }

    record RegisterRequest(@NotBlank @Size(max = 4096) String fcmToken, @Size(max = 200) String userAgent) {
    }

    record UnregisterRequest(@NotBlank @Size(max = 4096) String fcmToken) {
    }

    @Schema(name = "PushSubscriptionId")
    record SubscriptionId(UUID id) {
    }
}
