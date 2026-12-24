package com.homi.accounts.application;

import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Emails reset links on its own thread. The request therefore answers equally fast whether or not
 * the account exists, so response times do not reveal accounts, and a slow mail server cannot hold
 * up requests. One retry; failures are only logged (API.md §10.5).
 */
@Component
class PasswordResetMailer implements DisposableBean {

    static final String SUBJECT = "Reset your HOMI password";
    private static final int MAX_WAITING_EMAILS = 100;
    private static final int ATTEMPTS = 2;
    private static final Logger log = LoggerFactory.getLogger(PasswordResetMailer.class);

    private final EmailSender emailSender;
    private final String baseUrl;
    private final ExecutorService executor = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(MAX_WAITING_EMAILS), task -> new Thread(task, "password-reset-mail"));

    PasswordResetMailer(EmailSender emailSender, @Value("${homi.base-url}") String baseUrl) {
        this.emailSender = emailSender;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    void sendLink(UUID userId, String recipient, String rawToken) {
        try {
            executor.execute(() -> sendWithRetry(userId, recipient, text(rawToken)));
        } catch (RejectedExecutionException full) {
            log.warn("Password reset email for user {} dropped: too many are waiting", userId);
        }
    }

    private void sendWithRetry(UUID userId, String recipient, String text) {
        for (int attempt = 1; attempt <= ATTEMPTS; attempt++) {
            try {
                emailSender.send(recipient, SUBJECT, text);
                return;
            } catch (RuntimeException failure) {
                // Class name only: mail exceptions can quote the address or the message
                log.warn("Password reset email for user {} failed (attempt {} of {}): {}", userId, attempt, ATTEMPTS,
                        failure.getClass().getSimpleName());
            }
        }
    }

    /** The token is in the fragment, which browsers never send to servers or Referer headers (API.md §8.1). */
    private String text(String rawToken) {
        return """
                Hello,

                Use this link to choose a new HOMI password. It works once, for 30 minutes:

                %s/reset-password#token=%s

                If you didn't ask for this, you can ignore this email. Your password stays the same.
                """.formatted(baseUrl, rawToken);
    }

    @Override
    public void destroy() {
        executor.shutdown();
    }
}
