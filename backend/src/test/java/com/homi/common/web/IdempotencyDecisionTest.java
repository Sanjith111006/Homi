package com.homi.common.web;

import static com.homi.common.web.IdempotencyDecision.Outcome.IN_PROGRESS;
import static com.homi.common.web.IdempotencyDecision.Outcome.REPLAY;
import static com.homi.common.web.IdempotencyDecision.Outcome.REUSED;
import static com.homi.common.web.IdempotencyDecision.Outcome.TAKE_OVER;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class IdempotencyDecisionTest {

    private static final Instant NOW = Instant.parse("2026-12-10T08:00:00Z");
    private static final String COOK = "POST /api/v1/recipes/{id}/cook";

    @Test
    void replaysAFinishedRequestOnTheSameEndpoint_API_2_5() {
        assertThat(IdempotencyDecision.decide(COOK, 201, NOW.minusSeconds(5), COOK, NOW)).isEqualTo(REPLAY);
    }

    @Test
    void rejectsTheSameKeyOnAnotherEndpoint_API_2_5() {
        assertThat(IdempotencyDecision.decide(COOK, 201, NOW.minusSeconds(5), "POST /api/v1/shopping/complete", NOW))
                .isEqualTo(REUSED);
    }

    @Test
    void reportsARunningRequestUntilItsClaimGoesStale() {
        assertThat(IdempotencyDecision.decide(COOK, 102, NOW.minusSeconds(59), COOK, NOW)).isEqualTo(IN_PROGRESS);
        assertThat(IdempotencyDecision.decide(COOK, 102, NOW.minusSeconds(60), COOK, NOW)).isEqualTo(TAKE_OVER);
    }

    @Test
    void aKeyOlderThan24HoursIsFreeAgainEvenOnAnotherEndpoint() {
        Instant dayOld = NOW.minus(Duration.ofHours(24));

        assertThat(IdempotencyDecision.decide(COOK, 201, dayOld, COOK, NOW)).isEqualTo(TAKE_OVER);
        assertThat(IdempotencyDecision.decide(COOK, 201, dayOld, "POST /api/v1/shopping/complete", NOW))
                .isEqualTo(TAKE_OVER);
        assertThat(IdempotencyDecision.decide(COOK, 201, dayOld.plusSeconds(1), COOK, NOW)).isEqualTo(REPLAY);
    }
}
