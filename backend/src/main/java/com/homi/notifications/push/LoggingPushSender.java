package com.homi.notifications.push;

import com.homi.notifications.application.PushSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Dev/test adapter for {@link PushSender} (ARCHITECTURE.md §11.1): logs instead of sending. Logs
 * only the notification ID and type, never the token or the text (AGENTS.md §7.3). Chosen by
 * {@link PushConfig} when FCM credentials are not configured.
 */
class LoggingPushSender implements PushSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingPushSender.class);

    @Override
    public Result send(String fcmToken, PushMessage message) {
        log.info("Push (logged, not sent) for notification {} of type {}", message.notificationId(), message.type());
        return Result.SKIPPED;
    }
}
