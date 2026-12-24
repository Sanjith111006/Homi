package com.homi.accounts.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class EmailConfigTest {

    private final EmailConfig config = new EmailConfig();

    @Test
    void usesSmtpOnlyWhenEnabledAndFullyConfigured_ADR_0012() {
        assertThat(config.emailSender(new MailProperties(false, "", 587, "", "", "")))
                .isInstanceOf(LoggingEmailSender.class);
        assertThat(config.emailSender(new MailProperties(true, "smtp.example.com", 587, "homi", "fake", "homi@example.com")))
                .isInstanceOf(SmtpEmailSender.class);
        assertThatThrownBy(() -> config.emailSender(new MailProperties(true, "smtp.example.com", 587, "homi", "", "")))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("MAIL_PASSWORD");
    }

    @Test
    void theLoggingSenderNeverLogsTheAddressOrTheLink_ARCH_14_3(CapturedOutput output) {
        new LoggingEmailSender().send("asha@example.com", "Reset", "https://homi.example/reset-password#token=abc123");

        assertThat(output).contains("Email not sent").doesNotContain("asha", "abc123");
    }
}
