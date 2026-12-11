package com.homi.notifications.push;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.homi.notifications.application.PushSender;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * {@link PushSender} over Firebase Cloud Messaging HTTP v1 (API.md §10.2): 5 s timeouts, one retry
 * on network errors, 5xx and 429. Messages are data-only, because the service worker builds the
 * notification itself (a {@code notification} block would make the browser show it twice). Tokens
 * and message text are never logged.
 */
class FcmPushSender implements PushSender {

    /** API.md §10.2: 5-second timeout. */
    static final int TIMEOUT_MILLIS = 5_000;
    private static final String APP_NAME = "homi";
    private static final Logger log = LoggerFactory.getLogger(FcmPushSender.class);

    private final FirebaseMessaging messaging;

    FcmPushSender(String credentialsJson) {
        this.messaging = FirebaseMessaging.getInstance(initialise(credentialsJson));
    }

    @Override
    public Result send(String fcmToken, PushMessage message) {
        Message fcmMessage = toFcmMessage(fcmToken, message);
        for (int attempt = 1; attempt <= 2; attempt++) {
            try {
                messaging.send(fcmMessage);
                return Result.SENT;
            } catch (FirebaseMessagingException failure) {
                FcmErrors.Outcome outcome = FcmErrors.classify(failure.getMessagingErrorCode(), failure.getErrorCode());
                if (outcome == FcmErrors.Outcome.INVALID_TOKEN) {
                    return Result.INVALID_TOKEN;
                }
                if (outcome == FcmErrors.Outcome.FAIL || attempt == 2) {
                    log.warn("FCM send failed for notification {}: {} / {}", message.notificationId(),
                            failure.getErrorCode(), failure.getMessagingErrorCode());
                    return Result.FAILED;
                }
            }
        }
        return Result.FAILED;
    }

    /** The data payload of API.md §10.2; null values are left out because FCM rejects them. */
    static Message toFcmMessage(String fcmToken, PushMessage message) {
        Message.Builder builder = Message.builder()
                .setToken(fcmToken)
                .putData("notificationId", message.notificationId())
                .putData("type", message.type())
                .putData("title", message.title());
        if (message.body() != null) {
            builder.putData("body", message.body());
        }
        if (message.targetPath() != null) {
            builder.putData("targetPath", message.targetPath());
        }
        return builder.build();
    }

    private static FirebaseApp initialise(String credentialsJson) {
        try {
            GoogleCredentials credentials = GoogleCredentials.fromStream(
                    new ByteArrayInputStream(credentialsJson.getBytes(StandardCharsets.UTF_8)));
            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(credentials)
                    .setConnectTimeout(TIMEOUT_MILLIS)
                    .setReadTimeout(TIMEOUT_MILLIS)
                    .build();
            return FirebaseApp.getApps().stream()
                    .filter(app -> APP_NAME.equals(app.getName()))
                    .findFirst()
                    .orElseGet(() -> FirebaseApp.initializeApp(options, APP_NAME));
        } catch (IOException invalid) {
            // Message only: the exception text could quote the credentials
            throw new UncheckedIOException(new IOException("FIREBASE_CREDENTIALS_JSON is not a valid service account"));
        }
    }
}
