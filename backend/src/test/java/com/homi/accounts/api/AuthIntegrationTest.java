package com.homi.accounts.api;

import static com.homi.support.TestApi.uniqueClientIp;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.homi.support.IntegrationTest;
import com.homi.support.TestApi;
import com.homi.support.TestApi.Session;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.ResultActions;

/** API.md §8.1 and §3 (US-01, US-02, FR-ACC-01 to FR-ACC-05). */
class AuthIntegrationTest extends IntegrationTest {

    @Test
    void signUpReturnsTokensAndSetsTheRefreshCookieOnly_US_01() throws Exception {
        String email = "Asha." + UUID.randomUUID() + "@Example.com";

        MockHttpServletResponse response = postJson("/api/v1/auth/signup",
                Map.of("name", "Asha", "email", email, "password", TestApi.PASSWORD))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isString())
                .andExpect(jsonPath("$.accessTokenExpiresAt").value("2026-12-10T08:15:00Z"))
                .andExpect(jsonPath("$.user.email").value(email.toLowerCase()))
                .andExpect(jsonPath("$.user.household").value(nullValue()))
                .andExpect(jsonPath("$.user.briefingTime").value("07:30"))
                .andExpect(jsonPath("$.refreshToken").doesNotExist())
                .andReturn().getResponse();

        String setCookie = response.getHeader("Set-Cookie");
        assertThat(setCookie).contains("homi_rt=", "HttpOnly", "Secure", "SameSite=Strict",
                "Path=/api/v1/auth", "Max-Age=604800");
    }

    @Test
    void rejectsADuplicateEmailRegardlessOfCase_FR_ACC_01() throws Exception {
        Session existing = api.signUp("Ravi");

        postJson("/api/v1/auth/signup", Map.of("name", "Ravi", "email", existing.email().toUpperCase(),
                "password", TestApi.PASSWORD))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
    }

    @Test
    void rejectsAWeakPasswordWithAFieldError_US_01() throws Exception {
        postJson("/api/v1/auth/signup", Map.of("name", "Ravi", "email", unique(), "password", "short1"))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("Content-Type", containsString("application/problem+json")))
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("password"))
                .andExpect(jsonPath("$.fieldErrors[0].code").value("TOO_SHORT"))
                .andExpect(jsonPath("$.requestId").isString());
    }

    @Test
    void rejectsUnknownFieldsAndInvalidEmails_API_2_2() throws Exception {
        postJson("/api/v1/auth/signup", Map.of("name", "Ravi", "email", unique(), "password", TestApi.PASSWORD,
                "role", "OWNER"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("role"))
                .andExpect(jsonPath("$.fieldErrors[0].code").value("UNKNOWN_FIELD"));

        postJson("/api/v1/auth/signup", Map.of("name", "Ravi", "email", "not-an-email", "password", TestApi.PASSWORD))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("email"))
                .andExpect(jsonPath("$.fieldErrors[0].code").value("INVALID_FORMAT"));
    }

    @Test
    void logsInWithTheRightPasswordAndGivesOneMessageForAnyWrongCredentials_US_02() throws Exception {
        Session user = api.signUp("Meera");

        postJson("/api/v1/auth/login", Map.of("email", user.email().toUpperCase(), "password", TestApi.PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.id").value(user.userId().toString()));
        postJson("/api/v1/auth/login", Map.of("email", user.email(), "password", "Wrong12345"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
        postJson("/api/v1/auth/login", Map.of("email", unique(), "password", "Wrong12345"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void locksTheAccountAfterFiveFailuresIn15Minutes_FR_ACC_05() throws Exception {
        Session user = api.signUp("Kiran");
        for (int i = 0; i < 5; i++) {
            postJson("/api/v1/auth/login", Map.of("email", user.email(), "password", "Wrong12345"))
                    .andExpect(status().isUnauthorized());
        }

        postJson("/api/v1/auth/login", Map.of("email", user.email(), "password", TestApi.PASSWORD))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"))
                .andExpect(jsonPath("$.retryAfterSeconds").value(900))
                .andExpect(header().string("Retry-After", "900"));

        clock.advance(Duration.ofMinutes(15));
        postJson("/api/v1/auth/login", Map.of("email", user.email(), "password", TestApi.PASSWORD))
                .andExpect(status().isOk());
    }

    @Test
    void locksUnknownEmailsTooSoAccountsCannotBeDiscovered_API_12_2() throws Exception {
        String email = unique();
        for (int i = 0; i < 5; i++) {
            postJson("/api/v1/auth/login", Map.of("email", email, "password", "Wrong12345"))
                    .andExpect(status().isUnauthorized());
        }

        postJson("/api/v1/auth/login", Map.of("email", email, "password", "Wrong12345"))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"));
    }

    @Test
    void refreshRotatesTheCookieAndReuseRevokesTheWholeSession_ARCH_9_1() throws Exception {
        Session user = api.signUp("Dev");

        MockHttpServletResponse first = refresh(user.refreshToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isString())
                .andReturn().getResponse();
        String rotated = first.getCookie("homi_rt").getValue();
        assertThat(rotated).isNotEqualTo(user.refreshToken());

        clock.advance(Duration.ofSeconds(10)); // the grace window (API6) is over
        refresh(user.refreshToken())
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("REFRESH_INVALID"))
                .andExpect(header().string("Set-Cookie", containsString("Max-Age=0")));
        refresh(rotated).andExpect(status().isUnauthorized());
    }

    @Test
    void tabsRefreshingTogetherGetTheSameNewToken_API6() throws Exception {
        Session user = api.signUp("Dev");
        String rotated = cookieFrom(refresh(user.refreshToken()).andReturn().getResponse());

        clock.advance(Duration.ofSeconds(9));
        String secondTab = cookieFrom(refresh(user.refreshToken()).andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isString()).andReturn().getResponse());
        assertThat(secondTab).isEqualTo(rotated);

        // A third tab that is still behind catches up with the newest token of the session
        String newest = cookieFrom(refresh(rotated).andExpect(status().isOk()).andReturn().getResponse());
        assertThat(cookieFrom(refresh(user.refreshToken()).andExpect(status().isOk()).andReturn().getResponse()))
                .isEqualTo(newest);
    }

    @Test
    void theGraceWindowDoesNotReviveALoggedOutSession_API6() throws Exception {
        Session user = api.signUp("Dev");
        String rotated = cookieFrom(refresh(user.refreshToken()).andReturn().getResponse());
        mvc.perform(post("/api/v1/auth/logout").header("X-HOMI-Refresh", "1").cookie(new Cookie("homi_rt", rotated)))
                .andExpect(status().isNoContent());

        refresh(user.refreshToken()).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshNeedsTheCsrfHeader_API_3_4() throws Exception {
        Session user = api.signUp("Dev");

        mvc.perform(post("/api/v1/auth/refresh").with(uniqueClientIp())
                        .cookie(new Cookie("homi_rt", user.refreshToken())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("REFRESH_INVALID"));
    }

    @Test
    void refreshFailsAfterTheRefreshTokenExpires_US_02() throws Exception {
        Session user = api.signUp("Dev");

        clock.advance(Duration.ofDays(7));

        refresh(user.refreshToken()).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevokesTheSessionAndAlwaysReturns204() throws Exception {
        Session user = api.signUp("Lata");

        mvc.perform(post("/api/v1/auth/logout").header("X-HOMI-Refresh", "1")
                        .cookie(new Cookie("homi_rt", user.refreshToken())))
                .andExpect(status().isNoContent())
                .andExpect(header().string("Set-Cookie", containsString("Max-Age=0")));
        mvc.perform(post("/api/v1/auth/logout").header("X-HOMI-Refresh", "1"))
                .andExpect(status().isNoContent());

        refresh(user.refreshToken()).andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointsNeedAValidUnexpiredAccessToken_API_3_3() throws Exception {
        Session user = api.signUp("Omar");

        mvc.perform(get("/api/v1/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        mvc.perform(get("/api/v1/me").header("Authorization", "Bearer garbage"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        mvc.perform(get("/api/v1/me").with(user.auth())).andExpect(status().isOk());

        clock.advance(Duration.ofMinutes(15));
        mvc.perform(get("/api/v1/me").with(user.auth()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("TOKEN_EXPIRED"));
    }

    @Test
    void changingThePasswordKeepsThisSessionAndRevokesOthers_ARCH_9_2() throws Exception {
        Session user = api.signUp("Neha");
        String otherSession = cookieFrom(postJson("/api/v1/auth/login",
                Map.of("email", user.email(), "password", TestApi.PASSWORD)).andReturn().getResponse());

        mvc.perform(api.asJson(post("/api/v1/auth/password"), user,
                        Map.of("currentPassword", "Wrong12345", "newPassword", "NewPassword9")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("currentPassword"));
        mvc.perform(api.asJson(post("/api/v1/auth/password"), user,
                                Map.of("currentPassword", TestApi.PASSWORD, "newPassword", "NewPassword9"))
                        .cookie(new Cookie("homi_rt", user.refreshToken())))
                .andExpect(status().isNoContent());

        refresh(otherSession).andExpect(status().isUnauthorized());
        refresh(user.refreshToken()).andExpect(status().isOk());
        postJson("/api/v1/auth/login", Map.of("email", user.email(), "password", "NewPassword9"))
                .andExpect(status().isOk());
    }

    @Test
    void echoesAValidRequestIdAndReplacesAnInvalidOne_API_2_4() throws Exception {
        mvc.perform(get("/api/v1/me").header("X-Request-Id", "client-abc-123"))
                .andExpect(header().string("X-Request-Id", "client-abc-123"))
                .andExpect(jsonPath("$.requestId").value("client-abc-123"));
        mvc.perform(get("/api/v1/me").header("X-Request-Id", "bad id!"))
                .andExpect(header().string("X-Request-Id", org.hamcrest.Matchers.not("bad id!")));
    }

    @Test
    void rateLimitsAuthenticationPerClientIp_API_12_1() throws Exception {
        var sameIp = uniqueClientIp();
        for (int i = 0; i < 10; i++) {
            mvc.perform(post("/api/v1/auth/login").with(sameIp).contentType(MediaType.APPLICATION_JSON)
                            .content(api.json(Map.of("email", unique(), "password", "Wrong12345"))))
                    .andExpect(status().isUnauthorized());
        }

        mvc.perform(post("/api/v1/auth/login").with(sameIp).contentType(MediaType.APPLICATION_JSON)
                        .content(api.json(Map.of("email", unique(), "password", "Wrong12345"))))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.code").value("RATE_LIMITED"))
                .andExpect(header().exists("Retry-After"));
    }

    private ResultActions postJson(String path, Map<String, String> body) throws Exception {
        return mvc.perform(post(path).with(uniqueClientIp()).contentType(MediaType.APPLICATION_JSON)
                .content(api.json(body)));
    }

    private ResultActions refresh(String token) throws Exception {
        return mvc.perform(post("/api/v1/auth/refresh").with(uniqueClientIp()).header("X-HOMI-Refresh", "1")
                .cookie(new Cookie("homi_rt", token)));
    }

    private static String cookieFrom(MockHttpServletResponse response) {
        return response.getCookie("homi_rt").getValue();
    }

    private static String unique() {
        return "user." + UUID.randomUUID() + "@example.com";
    }
}
