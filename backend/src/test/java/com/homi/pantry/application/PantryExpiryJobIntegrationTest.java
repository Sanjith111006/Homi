package com.homi.pantry.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.homi.support.IntegrationTest;
import com.homi.support.TestApi;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;

/** The daily expiring-soon check that feeds rule R6 (US-32, FR-PAN-05). */
@RecordApplicationEvents
class PantryExpiryJobIntegrationTest extends IntegrationTest {

    /** {@link IntegrationTest#START} is 13:30 on 10 December 2026 in Kolkata. */
    private static final ZoneId KOLKATA = ZoneId.of("Asia/Kolkata");

    @Autowired private PantryExpiryJob job;
    @Autowired private JdbcClient jdbc;
    @Autowired private ApplicationEvents events;

    private TestApi.Household home;

    @BeforeEach
    void createHousehold() throws Exception {
        home = api.ownerWithHousehold("Asha", "Expiry home");
    }

    @Test
    void publishesBatchesExpiringWithinTwoDaysOncePerLocalDay() throws Exception {
        UUID tomorrow = addStock("rice", "2026-12-11");
        UUID inTwoDays = addStock("eggs", "2026-12-12");
        addStock("milk", "2026-12-20");

        assertThat(job.runFor(home.id(), KOLKATA)).isEqualTo(2);
        assertThat(published()).extracting(PantryItemExpiringSoon::batchId)
                .containsExactlyInAnyOrder(tomorrow, inTwoDays);
        assertThat(published()).allSatisfy(event -> assertThat(event.householdId()).isEqualTo(home.id()));

        assertThat(job.runFor(home.id(), KOLKATA)).as("second run on the same day").isZero();
        assertThat(published()).hasSize(2);
    }

    @Test
    void waitsForTheLocalRunTimeThenChecksTheNewDay() throws Exception {
        addStock("rice", "2026-12-12");
        assertThat(job.runFor(home.id(), KOLKATA)).isEqualTo(1);

        clock.set(START.plus(Duration.ofHours(10).plusMinutes(32))); // 00:02 on 11 December in Kolkata
        assertThat(job.runFor(home.id(), KOLKATA)).as("before 00:05 local time").isZero();

        clock.set(START.plus(Duration.ofHours(10).plusMinutes(36))); // 00:06
        assertThat(job.runFor(home.id(), KOLKATA)).isEqualTo(1);
        assertThat(published()).hasSize(2);
    }

    @Test
    void leavesAlreadyExpiredBatchesToTheDiscardOrKeepPrompt() throws Exception {
        addStock("rice", "2026-12-09");
        UUID today = addStock("eggs", "2026-12-10");

        assertThat(job.runFor(home.id(), KOLKATA)).isEqualTo(1);
        assertThat(published()).extracting(PantryItemExpiringSoon::batchId).containsExactly(today);
    }

    @Test
    void ignoresOtherHouseholdsBatches() throws Exception {
        addStock("rice", "2026-12-11");
        TestApi.Household neighbours = api.ownerWithHousehold("Meera", "Next door");

        assertThat(job.runFor(neighbours.id(), KOLKATA)).isZero();
        assertThat(published()).isEmpty();
    }

    /** @return the new batch's ID */
    private UUID addStock(String seedKey, String expiryDate) throws Exception {
        UUID ingredientId = jdbc.sql("SELECT id FROM ingredients WHERE seed_key = ?").param(seedKey)
                .query(UUID.class).single();
        JsonNode item = api.read(mvc.perform(api.asJson(post("/api/v1/pantry-items"), home.owner(),
                        Map.of("ingredientId", ingredientId,
                                "quantity", Map.of("amount", BigDecimal.ONE, "unit", unitOf(ingredientId)),
                                "expiryDate", expiryDate)))
                .andExpect(status().isCreated()).andReturn().getResponse());
        return UUID.fromString(item.get("batches").get(0).get("id").asText());
    }

    private String unitOf(UUID ingredientId) {
        return jdbc.sql("SELECT canonical_unit FROM ingredients WHERE id = ?").param(ingredientId)
                .query(String.class).single();
    }

    private List<PantryItemExpiringSoon> published() {
        return events.stream(PantryItemExpiringSoon.class).toList();
    }
}
