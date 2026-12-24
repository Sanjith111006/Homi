package com.homi.accounts.application;

/**
 * Port for email (ARCHITECTURE.md §11.1, API.md §10.5); password reset is its only use. Never
 * called inside a database transaction.
 */
public interface EmailSender {

    /** @throws RuntimeException when the email could not be handed to the provider */
    void send(String recipient, String subject, String text);
}
