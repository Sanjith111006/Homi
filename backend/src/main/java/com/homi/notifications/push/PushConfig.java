package com.homi.notifications.push;

import com.homi.notifications.application.PushSender;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

/**
 * Chooses the {@link PushSender} adapter (ARCHITECTURE.md §11.1): FCM when
 * {@code FIREBASE_CREDENTIALS_JSON} is set, otherwise the logging adapter. The {@code demo} and
 * {@code prod} profiles refuse to start without it (ARCHITECTURE.md §13.2, API.md §13.1).
 */
@Configuration
class PushConfig {

    private static final Set<String> PROFILES_REQUIRING_FCM = Set.of("demo", "prod");
    private static final Logger log = LoggerFactory.getLogger(PushConfig.class);

    @Bean
    PushSender pushSender(@Value("${homi.push.firebase-credentials-json:}") String credentialsJson,
                          Environment environment) {
        if (credentialsJson != null && !credentialsJson.isBlank()) {
            log.info("Push notifications are sent through FCM");
            return new FcmPushSender(credentialsJson);
        }
        if (environment.acceptsProfiles(Profiles.of(PROFILES_REQUIRING_FCM.toArray(String[]::new)))) {
            throw new IllegalStateException("FIREBASE_CREDENTIALS_JSON must be set in demo and prod (API.md §13.1)");
        }
        log.info("FIREBASE_CREDENTIALS_JSON is not set: push notifications are logged, not sent");
        return new LoggingPushSender();
    }
}
