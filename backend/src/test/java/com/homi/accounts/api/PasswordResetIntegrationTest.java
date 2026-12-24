package com.homi.accounts.api;

import static com.homi.support.TestApi.uniqueClientIp;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.homi.accounts.application.EmailSender;
import com.homi.support.IntegrationTest;
import com.homi.support.TestApi;
import com.homi.support.TestApi.Session;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

/** Password reset (US-06, API.md §8.1, ADR 0012), with a recording {@link EmailSender} instead of SMTP. */
@Import(PasswordResetIntegrationTest.RecordingEmailConfig.class)
class PasswordResetIntegrationTest extends IntegrationTest {

    private static final Pattern LINK = Pattern.compile("(\\S+)/reset-password#token=(\\S+)");
    private static final String NEW_PASSWORD = "BrandNew42";

    @Autowired
    private RecordingEmailSender emails;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void clearEmails() {
        emails.sent.clear();
        emails.failuresLeft = 0;
    }

    @Test
    void theEmailedLinkSetsANewPasswordOnceAndEndsEverySession_US_06() throws Exception {
        Session user = api.signUp("Meera");

        request(user.email().toUpperCase()).andExpect(status().isAccepted());
        Email email = nextEmailTo(user);
        String token = tokenIn(email);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM password_reset_tokens WHERE token_hash = ?",
                Integer.class, token)).as("only the hash is stored").isZero();

        confirm(token, NEW_PASSWORD).andExpect(status().isNoContent());

        logIn(user, NEW_PASSWORD).andExpect(status().isOk());
        logIn(user, TestApi.PASSWORD).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/refresh").with(uniqueClientIp()).header("X-HOMI-Refresh", "1")
                .cookie(new Cookie("homi_rt", user.refreshToken()))).andExpect(status().isUnauthorized());
        confirm(token, "Another42x")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("RESET_TOKEN_INVALID"));
    }

    @Test
    void theAnswerIsTheSameForUnknownEmails_API_8_1() throws Exception {
        Session user = api.signUp("Meera");

        String known = request(user.email()).andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        String nobody = "nobody." + UUID.randomUUID() + "@example.com";
        String unknown = request(nobody).andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();

        assertThat(unknown).isEqualTo(known);
        nextEmailTo(user);
        assertThat(emails.sent).noneMatch(email -> email.recipient().equals(nobody));
    }

    @Test
    void linksExpireAfter30MinutesAndAResetUsesUpTheOthers() throws Exception {
        Session user = api.signUp("Meera");
        request(user.email());
        String expired = tokenIn(nextEmailTo(user));
        clock.advance(Duration.ofMinutes(30));
        confirm(expired, NEW_PASSWORD).andExpect(jsonPath("$.code").value("RESET_TOKEN_INVALID"));

        request(user.email());
        String first = tokenIn(nextEmailTo(user));
        request(user.email());
        String second = tokenIn(nextEmailTo(user));
        confirm(second, NEW_PASSWORD).andExpect(status().isNoContent());
        confirm(first, "Another42x").andExpect(status().isUnauthorized());
        confirm("made-up-token", NEW_PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    void aWeakPasswordDoesNotUseUpTheLink() throws Exception {
        Session user = api.signUp("Meera");
        request(user.email());
        String token = tokenIn(nextEmailTo(user));

        confirm(token, "short1")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("newPassword"));
        confirm(token, NEW_PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void aResetAlsoUnlocksALockedAccount_FR_ACC_05() throws Exception {
        Session user = api.signUp("Meera");
        for (int i = 0; i < 5; i++) {
            logIn(user, "Wrong12345");
        }
        logIn(user, TestApi.PASSWORD).andExpect(status().isLocked());
        request(user.email());

        confirm(tokenIn(nextEmailTo(user)), NEW_PASSWORD).andExpect(status().isNoContent());

        logIn(user, NEW_PASSWORD).andExpect(status().isOk());
    }

    @Test
    void sendsAtMostThreeEmailsPerAccountPerHour_API_12_1() throws Exception {
        Session user = api.signUp("Meera");
        for (int i = 0; i < 4; i++) {
            request(user.email()).andExpect(status().isAccepted());
        }

        assertThat(linksCreatedFor(user)).isEqualTo(3);
        clock.advance(Duration.ofHours(1));
        request(user.email()).andExpect(status().isAccepted());
        assertThat(linksCreatedFor(user)).isEqualTo(4);
    }

    @Test
    void aFailedEmailIsRetriedOnceAndNeverShownToTheUser_API_10_5() throws Exception {
        Session user = api.signUp("Meera");
        emails.failuresLeft = 1;

        request(user.email()).andExpect(status().isAccepted());

        nextEmailTo(user);
    }

    private int linksCreatedFor(Session user) {
        return jdbc.queryForObject("SELECT count(*) FROM password_reset_tokens WHERE user_id = ?", Integer.class,
                user.userId());
    }

    private ResultActions request(String email) throws Exception {
        return postJson("/api/v1/auth/password-reset/request", Map.of("email", email));
    }

    private ResultActions confirm(String token, String newPassword) throws Exception {
        return postJson("/api/v1/auth/password-reset/confirm", Map.of("token", token, "newPassword", newPassword));
    }

    private ResultActions logIn(Session user, String password) throws Exception {
        return postJson("/api/v1/auth/login", Map.of("email", user.email(), "password", password));
    }

    private ResultActions postJson(String path, Map<String, String> body) throws Exception {
        return mvc.perform(post(path).with(uniqueClientIp()).contentType(MediaType.APPLICATION_JSON)
                .content(api.json(body)));
    }

    /** Skips emails of earlier tests, which may still arrive from the mail thread. */
    private Email nextEmailTo(Session user) throws InterruptedException {
        Email email;
        do {
            email = emails.sent.poll(10, TimeUnit.SECONDS);
            assertThat(email).as("an email was sent").isNotNull();
        } while (!email.recipient().equals(user.email()));
        return email;
    }

    private static String tokenIn(Email email) {
        Matcher link = LINK.matcher(email.text());
        assertThat(link.find()).as("the email has a reset link").isTrue();
        assertThat(link.group(1)).isEqualTo("http://localhost:8080");
        return link.group(2);
    }

    record Email(String recipient, String text) {
    }

    /** Emails are sent on another thread, so tests take them from a queue instead of sleeping. */
    static class RecordingEmailSender implements EmailSender {

        final BlockingQueue<Email> sent = new LinkedBlockingQueue<>();
        volatile int failuresLeft;

        @Override
        public void send(String recipient, String subject, String text) {
            if (failuresLeft > 0) {
                failuresLeft--;
                throw new IllegalStateException("mail server unavailable");
            }
            sent.add(new Email(recipient, text));
        }
    }

    @TestConfiguration
    static class RecordingEmailConfig {

        @Bean
        @Primary
        RecordingEmailSender recordingEmailSender() {
            return new RecordingEmailSender();
        }
    }
}
