package com.homi.common.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.homi.common.error.ValidationException;
import com.homi.common.security.HouseholdContext;
import com.homi.support.IntegrationTest;
import com.homi.support.TestApi.Session;
import jakarta.servlet.http.HttpServletRequest;
import java.sql.Timestamp;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API.md §2.5 {@code Idempotency-Key}, through a test-only endpoint whose action counts how often
 * it really runs.
 */
@Import(IdempotencyIntegrationTest.CountingController.class)
class IdempotencyIntegrationTest extends IntegrationTest {

    @Autowired
    private CountingController controller;

    @Autowired
    private JdbcTemplate jdbc;

    private Session owner;

    @BeforeEach
    void setUp() throws Exception {
        owner = api.ownerWithHousehold("Asha", "Rao family").owner();
        controller.runs.set(0);
        controller.failNext.set(false);
    }

    @Test
    void aRetryWithTheSameKeyReturnsTheStoredResponseWithoutRepeatingTheAction_API_2_5() throws Exception {
        String key = UUID.randomUUID().toString();

        call("/api/v1/test-idempotency/1", key).andExpect(status().isCreated()).andExpect(jsonPath("$.run").value(1));
        call("/api/v1/test-idempotency/1", key).andExpect(status().isCreated()).andExpect(jsonPath("$.run").value(1));
        call("/api/v1/test-idempotency/1", UUID.randomUUID().toString()).andExpect(jsonPath("$.run").value(2));

        assertThat(controller.runs.get()).isEqualTo(2);
        assertThat(jdbc.queryForObject(
                "SELECT endpoint FROM idempotency_keys WHERE idempotency_key = ?::uuid", String.class, key))
                .isEqualTo("POST /api/v1/test-idempotency/{id}");
    }

    @Test
    void keysBelongToOneUser() throws Exception {
        String key = UUID.randomUUID().toString();
        Session other = api.ownerWithHousehold("Ravi", "Iyer family").owner();

        call("/api/v1/test-idempotency/1", key).andExpect(jsonPath("$.run").value(1));
        mvc.perform(post("/api/v1/test-idempotency/1").with(other.auth()).header(IdempotentRequests.HEADER, key))
                .andExpect(jsonPath("$.run").value(2));
    }

    @Test
    void aKeyCannotBeReusedOnAnotherEndpoint_API_2_5() throws Exception {
        String key = UUID.randomUUID().toString();
        call("/api/v1/test-idempotency/1", key).andExpect(status().isCreated());

        call("/api/v1/test-idempotency-other", key)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));
    }

    @Test
    void theKeyHeaderIsRequiredAndMustBeAUuid_API_2_5() throws Exception {
        mvc.perform(post("/api/v1/test-idempotency/1").with(owner.auth()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REQUIRED"));
        call("/api/v1/test-idempotency/1", "not-a-uuid")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("Idempotency-Key"));
    }

    @Test
    void aRequestStillRunningGets409UntilItsClaimGoesStale_API_2_5() throws Exception {
        UUID key = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO idempotency_keys (user_id, idempotency_key, endpoint, response_status, created_at)
                VALUES (?, ?, 'POST /api/v1/test-idempotency/{id}', 102, ?)""",
                owner.userId(), key, Timestamp.from(clock.instant()));

        call("/api/v1/test-idempotency/1", key.toString())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("REQUEST_IN_PROGRESS"));

        clock.advance(Duration.ofSeconds(60));
        call("/api/v1/test-idempotency/1", key.toString()).andExpect(status().isCreated());
    }

    @Test
    void aFailedRequestReleasesTheKeySoARetryRunsAgain() throws Exception {
        String key = UUID.randomUUID().toString();
        controller.failNext.set(true);

        call("/api/v1/test-idempotency/1", key).andExpect(status().isBadRequest());
        call("/api/v1/test-idempotency/1", key).andExpect(status().isCreated()).andExpect(jsonPath("$.run").value(1));
    }

    @Test
    void aKeyCanBeUsedAgainAfter24Hours_DATABASE_4_12() throws Exception {
        String key = UUID.randomUUID().toString();
        call("/api/v1/test-idempotency/1", key).andExpect(jsonPath("$.run").value(1));

        clock.advance(Duration.ofHours(24));
        owner = api.refreshed(owner);

        call("/api/v1/test-idempotency/1", key).andExpect(jsonPath("$.run").value(2));
    }

    private ResultActions call(String path, String key) throws Exception {
        return mvc.perform(post(path).with(owner.auth()).header(IdempotentRequests.HEADER, key));
    }

    /** A test-only IK endpoint; not part of the API. */
    @RestController
    static class CountingController {

        final AtomicInteger runs = new AtomicInteger();
        final AtomicBoolean failNext = new AtomicBoolean();

        private final IdempotentRequests idempotentRequests;

        CountingController(IdempotentRequests idempotentRequests) {
            this.idempotentRequests = idempotentRequests;
        }

        @PostMapping("/api/v1/test-idempotency/{id}")
        ResponseEntity<?> count(HouseholdContext context, HttpServletRequest request, @PathVariable String id) {
            return idempotentRequests.execute(context, request, this::run);
        }

        @PostMapping("/api/v1/test-idempotency-other")
        ResponseEntity<?> other(HouseholdContext context, HttpServletRequest request) {
            return idempotentRequests.execute(context, request, this::run);
        }

        private ResponseEntity<?> run() {
            if (failNext.getAndSet(false)) {
                throw ValidationException.ofField("quantity", "OUT_OF_RANGE", "Too much.");
            }
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("run", runs.incrementAndGet()));
        }
    }
}
