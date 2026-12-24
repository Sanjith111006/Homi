package com.homi.accounts.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Used while email is switched off ({@code MAIL_ENABLED=false}). Says only that an email was not
 * sent: reset links, addresses and email bodies are never logged (ARCHITECTURE.md §14.3).
 */
class LoggingEmailSender implements EmailSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingEmailSender.class);

    @Override
    public void send(String recipient, String subject, String text) {
        log.info("Email not sent because MAIL_ENABLED is false");
    }
}
