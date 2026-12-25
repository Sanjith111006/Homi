package com.homi.notifications.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.homi.notifications.application.NewNotification;
import com.homi.notifications.application.NotificationService;
import com.homi.notifications.application.NotificationType;
import com.homi.notifications.application.PushSender;
import com.homi.support.IntegrationTest;
import com.homi.support.TestApi.Household;
import com.homi.support.TestApi.Session;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Push delivery after commit (ARCHITECTURE.md §6.4, API.md §10.2, US-73, US-74, INT-01), with a
 * recording {@link PushSender} in place of FCM. Tests never call a real external service.
 */
@Import(PushDeliveryIntegrationTest.RecordingPushConfig.class)
class PushDeliveryIntegrationTest extends IntegrationTest {

    /** Tokens starting with this prefix are reported by the fake as invalid (FCM UNREGISTERED). */
    private static final String INVALID_PREFIX = "invalid-";

    @Autowired
    private NotificationService notifications;

    @Autowired
    private RecordingPushSender pushSender;

    @Autowired
    private JdbcTemplate jdbc;

    private Household household;
    private Session owner;

    @BeforeEach
    void createHousehold() throws Exception {
        household = api.ownerWithHousehold("Asha", "Rao family");
        owner = household.owner();
        pushSender.sent.clear();
    }

    @Test
    void sendsToEveryRegisteredBrowserAndRecordsIt_US_73() throws Exception {
        register(owner, "phone-" + UUID.randomUUID());
        register(owner, "laptop-" + UUID.randomUUID());

        UUID id = notify(NotificationType.TASK_REMINDER);

        assertThat(pushSender.sent).hasSize(2)
                .allSatisfy(message -> assertThat(message.title()).isEqualTo("Reminder: Pay rent"));
        assertThat(pushSentAt(id)).isNotNull();
    }

    @Test
    void respectsTheUsersTypeSettings_US_74() throws Exception {
        register(owner, "phone-" + UUID.randomUUID());
        List<Map<String, Object>> types = Arrays.stream(NotificationType.values())
                .map(type -> Map.<String, Object>of("type", type.name(),
                        "enabled", type != NotificationType.TASK_REMINDER))
                .toList();
        mvc.perform(api.asJson(put("/api/v1/me/notification-settings"), owner, Map.of("types", types)))
                .andExpect(status().isOk());

        UUID id = notify(NotificationType.TASK_REMINDER);

        assertThat(pushSender.sent).isEmpty();
        assertThat(pushSentAt(id)).isNull();
    }

    @Test
    void deletesTokensThatFcmReportsInvalidAndKeepsTheInAppNotification_INT_01() throws Exception {
        register(owner, INVALID_PREFIX + UUID.randomUUID());

        UUID id = notify(NotificationType.TASK_REMINDER);

        assertThat(pushSentAt(id)).isNull();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM push_subscriptions WHERE user_id = ?", Integer.class,
                owner.userId())).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM notifications WHERE id = ?", Integer.class, id)).isOne();
    }

    private UUID notify(NotificationType type) {
        return notifications.notify(new NewNotification(household.id(), owner.userId(), type, "Reminder: Pay rent",
                "Due at 2:00 PM", "/day", type + ":test:" + UUID.randomUUID())).orElseThrow();
    }

    private void register(Session session, String token) throws Exception {
        mvc.perform(api.asJson(post("/api/v1/push-subscriptions"), session, Map.of("fcmToken", token)))
                .andExpect(status().isCreated());
    }

    private Object pushSentAt(UUID notificationId) {
        return jdbc.queryForObject("SELECT push_sent_at FROM notifications WHERE id = ?", Object.class,
                notificationId);
    }

    static class RecordingPushSender implements PushSender {

        final List<PushMessage> sent = new CopyOnWriteArrayList<>();

        @Override
        public Result send(String fcmToken, PushMessage message) {
            if (fcmToken.startsWith(INVALID_PREFIX)) {
                return Result.INVALID_TOKEN;
            }
            sent.add(message);
            return Result.SENT;
        }
    }

    @TestConfiguration
    static class RecordingPushConfig {

        @Bean
        @Primary
        RecordingPushSender recordingPushSender() {
            return new RecordingPushSender();
        }
    }
}
