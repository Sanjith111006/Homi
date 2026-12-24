package com.homi.accounts.application;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Chooses the {@link EmailSender}: SMTP when {@code MAIL_ENABLED=true}, otherwise logging only. */
@Configuration
@EnableConfigurationProperties(MailProperties.class)
class EmailConfig {

    @Bean
    EmailSender emailSender(MailProperties properties) {
        if (!properties.enabled()) {
            return new LoggingEmailSender();
        }
        if (!properties.isComplete()) {
            throw new IllegalStateException("MAIL_ENABLED=true needs MAIL_HOST, MAIL_USERNAME, MAIL_PASSWORD "
                    + "and MAIL_FROM (API.md §13.1)");
        }
        return new SmtpEmailSender(properties);
    }
}
