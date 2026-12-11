package com.homi.notifications.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class NotificationRulesTest {

    @Test
    void linksMustStayInsideTheApp_AGENTS_8_3() {
        assertThat(NotificationRules.isInternalPath("/day/task/1")).isTrue();
        assertThat(NotificationRules.isInternalPath(null)).isTrue();
        assertThat(NotificationRules.isInternalPath("//evil.example.com")).isFalse();
        assertThat(NotificationRules.isInternalPath("https://evil.example.com")).isFalse();
        assertThat(NotificationRules.problem("Title", "https://x")).isPresent();
        assertThat(NotificationRules.problem(" ", "/home")).isPresent();
        assertThat(NotificationRules.problem("Title", "/home")).isEmpty();
    }

    @Test
    void longTextIsShortenedToTheColumnLimitWithAnEllipsis() {
        String fitted = NotificationRules.fit("x".repeat(150), NotificationRules.MAX_TITLE_LENGTH);

        assertThat(fitted).hasSize(100).endsWith("…");
        assertThat(NotificationRules.fit("short", 100)).isEqualTo("short");
        assertThat(NotificationRules.fit(null, 100)).isNull();
    }
}
