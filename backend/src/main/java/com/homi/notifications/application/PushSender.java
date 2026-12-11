package com.homi.notifications.application;

/**
 * Port for web push (ARCHITECTURE.md §11.1). The FCM adapter sends through Firebase Cloud Messaging;
 * the logging adapter is used until it is configured. Never called inside a database transaction.
 */
public interface PushSender {

    /** Sends one message to one browser token, with the API.md §10.2 timeout. */
    Result send(String fcmToken, PushMessage message);

    /** API.md §10.2 payload: no email, tokens or other personal data beyond the notification text. */
    record PushMessage(String notificationId, String type, String title, String body, String targetPath) {
    }

    enum Result {
        SENT,
        /** FCM reports the token as unregistered or invalid: delete the subscription. */
        INVALID_TOKEN,
        FAILED,
        /** No real push provider is configured (dev/test): nothing was sent, which is not a failure. */
        SKIPPED
    }
}
