package com.homi.accounts.application;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** SMTP settings from {@code homi.mail.*} (API.md §13.1 {@code MAIL_*}). */
@ConfigurationProperties("homi.mail")
record MailProperties(boolean enabled, String host, int port, String username, String password, String from) {

    boolean isComplete() {
        return isSet(host) && isSet(username) && isSet(password) && isSet(from);
    }

    private static boolean isSet(String value) {
        return value != null && !value.isBlank();
    }
}
