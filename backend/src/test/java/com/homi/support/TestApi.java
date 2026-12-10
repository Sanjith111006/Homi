package com.homi.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/**
 * Test data builder that goes through the real API, so every test user, session and household is
 * created exactly as in production. Emails are unique per call and use {@code @example.com}.
 */
public class TestApi {

    public static final String PASSWORD = "Password123";
    private static final AtomicInteger IP_COUNTER = new AtomicInteger();

    private final MockMvc mvc;
    private final ObjectMapper objectMapper;

    public TestApi(MockMvc mvc, ObjectMapper objectMapper) {
        this.mvc = mvc;
        this.objectMapper = objectMapper;
    }

    /** Signs up a fresh user and returns their session. */
    public Session signUp(String name) throws Exception {
        String email = name.toLowerCase().replace(' ', '.') + "." + UUID.randomUUID() + "@example.com";
        MockHttpServletResponse response = mvc.perform(post("/api/v1/auth/signup")
                        .with(uniqueClientIp())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", name, "email", email, "password", PASSWORD))))
                .andExpect(status().isCreated())
                .andReturn().getResponse();
        return Session.from(name, email, response, objectMapper);
    }

    /** Signs up a user and creates a household they own. */
    public Household ownerWithHousehold(String ownerName, String householdName) throws Exception {
        Session owner = signUp(ownerName);
        JsonNode household = read(mvc.perform(post("/api/v1/households")
                        .with(owner.auth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", householdName))))
                .andExpect(status().isCreated())
                .andReturn().getResponse());
        return new Household(UUID.fromString(household.get("id").asText()), household.get("inviteCode").asText(),
                owner);
    }

    /** Signs up a user and joins them to {@code household} as a Member. */
    public Session memberOf(Household household, String name) throws Exception {
        Session member = signUp(name);
        mvc.perform(post("/api/v1/households/join")
                        .with(member.auth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("inviteCode", household.inviteCode()))))
                .andExpect(status().isOk());
        return member;
    }

    /** A new access token for {@code session} via the refresh cookie, e.g. after moving the clock. */
    public Session refreshed(Session session) throws Exception {
        MockHttpServletResponse response = mvc.perform(post("/api/v1/auth/refresh")
                        .with(uniqueClientIp())
                        .header("X-HOMI-Refresh", "1")
                        .cookie(new Cookie("homi_rt", session.refreshToken())))
                .andExpect(status().isOk())
                .andReturn().getResponse();
        return Session.from(session.name(), session.email(), response, objectMapper);
    }

    public String json(Object body) throws Exception {
        return objectMapper.writeValueAsString(body);
    }

    public JsonNode read(MockHttpServletResponse response) throws Exception {
        return objectMapper.readTree(response.getContentAsString());
    }

    /**
     * Gives each request its own client IP so per-IP auth rate limits (API.md §12.1) do not couple
     * unrelated tests.
     */
    public static RequestPostProcessor uniqueClientIp() {
        int n = IP_COUNTER.incrementAndGet();
        String ip = "10." + ((n >> 16) & 255) + "." + ((n >> 8) & 255) + "." + (n & 255);
        return request -> {
            request.setRemoteAddr(ip);
            return request;
        };
    }

    /** A logged-in user: the access token and the refresh cookie value. */
    public record Session(UUID userId, String name, String email, String accessToken, String refreshToken) {

        static Session from(String name, String email, MockHttpServletResponse response, ObjectMapper mapper)
                throws Exception {
            JsonNode body = mapper.readTree(response.getContentAsString());
            Cookie cookie = response.getCookie("homi_rt");
            return new Session(UUID.fromString(body.at("/user/id").asText()), name, email,
                    body.get("accessToken").asText(), cookie == null ? null : cookie.getValue());
        }

        public RequestPostProcessor auth() {
            return request -> {
                request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken);
                return request;
            };
        }

        public RequestPostProcessor refreshCookie() {
            return request -> withRefreshCookie(request, refreshToken);
        }

        private static MockHttpServletRequest withRefreshCookie(MockHttpServletRequest request, String value) {
            request.setCookies(new Cookie("homi_rt", value));
            return request;
        }
    }

    public record Household(UUID id, String inviteCode, Session owner) {
    }

    /** Convenience for authenticated JSON requests. */
    public MockHttpServletRequestBuilder asJson(MockHttpServletRequestBuilder builder, Session session, Object body)
            throws Exception {
        return builder.with(session.auth()).contentType(MediaType.APPLICATION_JSON).content(json(body));
    }
}
