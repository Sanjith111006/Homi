package com.homi.notifications.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.homi.notifications.application.NewNotification;
import com.homi.common.jobs.DailyCleanupJob;
import com.homi.notifications.application.NotificationService;
import com.homi.notifications.application.NotificationType;
import com.homi.notifications.application.ReminderDispatcherJob;
import com.homi.support.IntegrationTest;
import com.homi.support.TestApi.Household;
import com.homi.support.TestApi.Session;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * API.md §8.12 and §8.2 notification settings (US-72 to US-74, FR-NOT-01 to FR-NOT-06). The clock
 * starts at 2026-12-10T08:00Z, which is 13:30 in the default Asia/Kolkata timezone.
 */
class NotificationIntegrationTest extends IntegrationTest {

    @Autowired
    private ReminderDispatcherJob dispatcher;

    @Autowired
    private DailyCleanupJob cleanupJob;

    @Autowired
    private NotificationService notifications;

    private Household household;
    private Session owner;

    @BeforeEach
    void createHousehold() throws Exception {
        household = api.ownerWithHousehold("Asha", "Rao family");
        owner = household.owner();
    }

    @Test
    void aTaskReminderIsCreatedOnceWhenItIsDue_US_15_FR_NOT_05() throws Exception {
        // 14:00 in Asia/Kolkata = 08:30Z; the default 15-minute reminder is due at 08:15Z
        String taskId = api.read(mvc.perform(api.asJson(post("/api/v1/tasks"), owner,
                        Map.of("title", "Pay rent", "dueDate", "2026-12-10", "dueTime", "14:00")))
                .andReturn().getResponse()).get("id").asText();

        dispatcher.run();
        unreadCount(owner, 0);

        clock.advance(Duration.ofMinutes(15));
        owner = api.refreshed(owner);
        dispatcher.run();
        dispatcher.run();

        unreadCount(owner, 1);
        mvc.perform(get("/api/v1/notifications").with(owner.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].type").value("TASK_REMINDER"))
                .andExpect(jsonPath("$.items[0].title").value("Reminder: Pay rent"))
                .andExpect(jsonPath("$.items[0].body").value("Due at 2:00 PM"))
                .andExpect(jsonPath("$.items[0].targetPath").value("/day/task/" + taskId))
                .andExpect(jsonPath("$.items[0].read").value(false))
                .andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test
    void reschedulingATaskRemindsAgainAtTheNewTime_J8() throws Exception {
        String taskId = api.read(mvc.perform(api.asJson(post("/api/v1/tasks"), owner,
                        Map.of("title", "Call bank", "dueDate", "2026-12-10", "dueTime", "13:40")))
                .andReturn().getResponse()).get("id").asText();
        dispatcher.run();
        unreadCount(owner, 1);

        mvc.perform(api.asJson(post("/api/v1/tasks/" + taskId + "/reschedule"), owner,
                        Map.of("dueDate", "2026-12-10", "dueTime", "15:00")))
                .andExpect(status().isOk());
        clock.set(Instant.parse("2026-12-10T09:15:00Z")); // 14:45 local
        owner = api.refreshed(owner);
        dispatcher.run();

        unreadCount(owner, 2);
    }

    @Test
    void choreRemindersGoToTheAssigneeOnly_FR_NOT_01() throws Exception {
        Session ravi = api.memberOf(household, "Ravi");
        markAllRead(owner);
        mvc.perform(api.asJson(post("/api/v1/chores"), owner, Map.of("title", "Feed cat", "dueTime", "13:45",
                        "recurrence", Map.of("type", "DAILY"), "assigneeUserId", ravi.userId().toString())))
                .andExpect(status().isCreated());
        mvc.perform(api.asJson(post("/api/v1/chores"), owner, Map.of("title", "Sweep", "dueTime", "13:45",
                        "recurrence", Map.of("type", "DAILY"))))
                .andExpect(status().isCreated());

        clock.set(Instant.parse("2026-12-10T08:15:00Z")); // 13:45 local
        owner = api.refreshed(owner);
        ravi = api.refreshed(ravi);
        dispatcher.run();

        mvc.perform(get("/api/v1/notifications").with(ravi.auth()))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].type").value("CHORE_DUE"))
                .andExpect(jsonPath("$.items[0].title").value("Chore due: Feed cat"))
                .andExpect(jsonPath("$.items[0].body").value("Due at 1:45 PM"))
                .andExpect(jsonPath("$.items[0].targetPath").value("/homecare"));
        unreadCount(owner, 0);
    }

    @Test
    void theSameDedupeKeyCreatesOneNotification_FR_NOT_06() throws Exception {
        NewNotification notification = new NewNotification(household.id(), owner.userId(),
                NotificationType.LOW_STOCK, "Milk is running low", null, "/kitchen/pantry",
                "LOW_STOCK:test:" + UUID.randomUUID());

        assertThat(notifications.notify(notification)).isPresent();
        assertThat(notifications.notify(notification)).isEmpty();
        unreadCount(owner, 1);
        assertThatThrownBy(() -> notifications.notify(new NewNotification(household.id(), owner.userId(),
                NotificationType.LOW_STOCK, "Bad link", null, "https://example.com", "LOW_STOCK:bad")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void usersSeeAndMarkOnlyTheirOwnNotifications_US_72() throws Exception {
        UUID first = notifyOwner("First");
        notifyOwner("Second");
        Session outsider = api.ownerWithHousehold("Omar", "Khan family").owner();

        mvc.perform(post("/api/v1/notifications/" + first + "/read").with(outsider.auth()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/notifications").with(outsider.auth())).andExpect(jsonPath("$.items", hasSize(0)));

        mvc.perform(post("/api/v1/notifications/" + first + "/read").with(owner.auth()))
                .andExpect(status().isNoContent());
        unreadCount(owner, 1);
        mvc.perform(get("/api/v1/notifications").param("unreadOnly", "true").with(owner.auth()))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].title").value("Second"));
        markAllRead(owner);
        unreadCount(owner, 0);
        mvc.perform(get("/api/v1/notifications").param("size", "101").with(owner.auth()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void membersAreToldWhenSomeoneJoins_API_8_3() throws Exception {
        Session ravi = api.memberOf(household, "Ravi");

        mvc.perform(get("/api/v1/notifications").with(owner.auth()))
                .andExpect(jsonPath("$.items[0].type").value("HOUSEHOLD"))
                .andExpect(jsonPath("$.items[0].title").value("Ravi joined the household"))
                .andExpect(jsonPath("$.items[0].targetPath").value("/household"));
        unreadCount(ravi, 0);
    }

    @Test
    void aRemovedMemberLosesTheirNotificationsFromThatHousehold() throws Exception {
        Session ravi = api.memberOf(household, "Ravi");
        notifications.notify(new NewNotification(household.id(), ravi.userId(), NotificationType.CHORE_MISSED,
                "Missed: Sweep", null, "/homecare", "CHORE_MISSED:test:" + UUID.randomUUID()));
        unreadCount(ravi, 1);

        mvc.perform(delete("/api/v1/household/members/" + ravi.userId()).with(owner.auth()))
                .andExpect(status().isNoContent());

        unreadCount(ravi, 0);
    }

    @Test
    void notificationEndpointsWorkWithoutAHousehold_API_8_12() throws Exception {
        Session homeless = api.signUp("Omar");

        mvc.perform(get("/api/v1/notifications/unread-count").with(homeless.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(0));
        mvc.perform(get("/api/v1/notifications")).andExpect(status().isUnauthorized());
    }

    @Test
    void settingsListAllEightTypesAndReplaceThemTogether_US_74() throws Exception {
        mvc.perform(get("/api/v1/me/notification-settings").with(owner.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pushPermissionRegistered").value(false))
                .andExpect(jsonPath("$.types", hasSize(8)))
                .andExpect(jsonPath("$.types[0].type").value("TASK_REMINDER"))
                .andExpect(jsonPath("$.types[0].enabled").value(true));

        List<Map<String, Object>> types = Arrays.stream(NotificationType.values())
                .map(type -> Map.<String, Object>of("type", type.name(),
                        "enabled", type != NotificationType.MORNING_BRIEFING))
                .toList();
        mvc.perform(api.asJson(put("/api/v1/me/notification-settings"), owner, Map.of("types", types)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.types[6].type").value("MORNING_BRIEFING"))
                .andExpect(jsonPath("$.types[6].enabled").value(false))
                .andExpect(jsonPath("$.types[0].enabled").value(true));

        mvc.perform(api.asJson(put("/api/v1/me/notification-settings"), owner, Map.of("types", types.subList(0, 7))))
                .andExpect(status().isBadRequest());
        List<Map<String, Object>> duplicated = new ArrayList<>(types.subList(0, 7));
        duplicated.add(types.get(0));
        mvc.perform(api.asJson(put("/api/v1/me/notification-settings"), owner, Map.of("types", duplicated)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("types"));
    }

    @Test
    void aBrowserTokenIsRegisteredOnceAndMovesToANewUser_US_73() throws Exception {
        Session ravi = api.memberOf(household, "Ravi");
        String token = "test-fcm-token-" + UUID.randomUUID();

        JsonNode created = api.read(mvc.perform(api.asJson(post("/api/v1/push-subscriptions"), owner,
                        Map.of("fcmToken", token, "userAgent", "Firefox on Linux")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fcmToken").doesNotExist())
                .andReturn().getResponse());
        mvc.perform(api.asJson(post("/api/v1/push-subscriptions"), owner, Map.of("fcmToken", token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(created.get("id").asText()));
        mvc.perform(get("/api/v1/me/notification-settings").with(owner.auth()))
                .andExpect(jsonPath("$.pushPermissionRegistered").value(true));

        mvc.perform(api.asJson(post("/api/v1/push-subscriptions"), ravi, Map.of("fcmToken", token)))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/me/notification-settings").with(owner.auth()))
                .andExpect(jsonPath("$.pushPermissionRegistered").value(false));

        mvc.perform(api.asJson(post("/api/v1/push-subscriptions/unregister"), owner, Map.of("fcmToken", token)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/me/notification-settings").with(ravi.auth()))
                .andExpect(jsonPath("$.pushPermissionRegistered").value(true));
        mvc.perform(api.asJson(post("/api/v1/push-subscriptions/unregister"), ravi, Map.of("fcmToken", token)))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/me/notification-settings").with(ravi.auth()))
                .andExpect(jsonPath("$.pushPermissionRegistered").value(false));
    }

    @Test
    void notificationsOlderThan30DaysAreDeleted_FR_NOT_02() throws Exception {
        clock.set(START.minus(Duration.ofDays(31)));
        notifyOwner("Old");
        clock.set(START);
        notifyOwner("Recent");

        cleanupJob.run();

        mvc.perform(get("/api/v1/notifications").with(owner.auth()))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].title").value("Recent"));
    }

    private UUID notifyOwner(String title) {
        return notifications.notify(new NewNotification(household.id(), owner.userId(), NotificationType.EXPIRY_ALERT,
                title, null, "/kitchen/pantry", "EXPIRY_ALERT:test:" + UUID.randomUUID())).orElseThrow();
    }

    private void unreadCount(Session session, int expected) throws Exception {
        mvc.perform(get("/api/v1/notifications/unread-count").with(session.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(expected));
    }

    private void markAllRead(Session session) throws Exception {
        mvc.perform(post("/api/v1/notifications/read-all").with(session.auth())).andExpect(status().isNoContent());
    }
}
