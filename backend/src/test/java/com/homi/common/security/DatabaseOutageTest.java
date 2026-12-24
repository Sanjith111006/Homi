package com.homi.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.homi.common.error.ProblemResponses;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.transaction.CannotCreateTransactionException;

class DatabaseOutageTest {

    @Test
    void authenticationAnswers503WhenTheDatabaseIsDown_API_14_2() throws Exception {
        String secret = Base64.getEncoder().encodeToString("x".repeat(32).getBytes());
        JwtService jwt = new JwtService(
                new SecurityProperties(secret, Duration.ofMinutes(15), Duration.ofDays(7), true, ""), Clock.systemUTC());
        JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwt, userId -> {
            throw new CannotCreateTransactionException("connection refused");
        }, userId -> Optional.empty(), new ProblemResponses(new ObjectMapper()));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/me");
        request.addHeader("Authorization", "Bearer " + jwt.issue(UUID.randomUUID()).value());
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> {
            throw new AssertionError("must not continue");
        });

        assertThat(response.getStatus()).isEqualTo(503);
        assertThat(response.getContentAsString()).contains("SERVICE_UNAVAILABLE").doesNotContain("connection refused");
    }
}
