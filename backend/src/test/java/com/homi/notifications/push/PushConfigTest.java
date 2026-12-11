package com.homi.notifications.push;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class PushConfigTest {

    private final PushConfig config = new PushConfig();

    @Test
    void logsInsteadOfSendingWhenFcmIsNotConfigured() {
        assertThat(config.pushSender("", new MockEnvironment())).isInstanceOf(LoggingPushSender.class);
        assertThat(config.pushSender(null, environment("dev"))).isInstanceOf(LoggingPushSender.class);
    }

    @Test
    void demoAndProdRefuseToStartWithoutFcm_ARCH_13_2() {
        assertThatThrownBy(() -> config.pushSender("", environment("prod")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("FIREBASE_CREDENTIALS_JSON");
        assertThatThrownBy(() -> config.pushSender(" ", environment("demo")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void invalidCredentialsFailWithoutEchoingThem() {
        String notAServiceAccount = "{\"type\":\"example-not-a-real-key\"}";

        assertThatThrownBy(() -> config.pushSender(notAServiceAccount, environment("dev")))
                .hasMessageNotContaining("example-not-a-real-key")
                .rootCause()
                .hasMessage("FIREBASE_CREDENTIALS_JSON is not a valid service account");
    }

    private static MockEnvironment environment(String profile) {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles(profile);
        return environment;
    }
}
