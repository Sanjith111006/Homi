package com.homi.intelligence.api;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.homi.support.IntegrationTest;
import com.homi.support.TestApi.Household;
import com.homi.support.TestApi.Session;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/**
 * API.md §8.11 (US-70, US-71, DESIGN §7.13) and {@code GET /household/rules}. The clock starts on
 * Thursday 10 December 2026 at 13:30 in Asia/Kolkata.
 */
class IntelligenceIntegrationTest extends IntegrationTest {

    private Household household;
    private Session owner;
    private Session member;

    @BeforeEach
    void createHousehold() throws Exception {
        household = api.ownerWithHousehold("Asha", "Rao family");
        owner = household.owner();
        member = api.memberOf(household, "Ravi");
    }

    @Test
    void whatsNextIsEmptyWhenAllCaughtUp_US_70() throws Exception {
        mvc.perform(get("/api/v1/whats-next").with(member.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/v1/whats-next")).andExpect(status().isUnauthorized());
    }

    @Test
    void briefingIsReadyOnlyAfterTheBriefingTime_US_71() throws Exception {
        // 06:30 in Kolkata: before the default 07:30 briefing time.
        clock.set(Instant.parse("2026-12-10T01:00:00Z"));
        mvc.perform(get("/api/v1/briefing/today").with(owner.auth())).andExpect(status().isNoContent());

        clock.set(START);
        mvc.perform(get("/api/v1/briefing/today").with(owner.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value("2026-12-10"))
                .andExpect(jsonPath("$.tasksToday.count").value(0))
                .andExpect(jsonPath("$.choresToday.items", hasSize(0)))
                .andExpect(jsonPath("$.expiringSoon", hasSize(0)))
                .andExpect(jsonPath("$.outfitSuggestion").value(nullValue()))
                .andExpect(jsonPath("$.missedYesterday", hasSize(0)));
    }

    @Test
    void briefingFollowsTheUsersOwnBriefingTime_FR_INT_04() throws Exception {
        mvc.perform(api.asJson(patch("/api/v1/me"), member, Map.of("briefingTime", "06:00")))
                .andExpect(status().isOk());
        // 06:30 in Kolkata: after Ravi's 06:00, before Asha's default 07:30.
        clock.set(Instant.parse("2026-12-10T01:00:00Z"));

        mvc.perform(get("/api/v1/briefing/today").with(member.auth())).andExpect(status().isOk());
        mvc.perform(get("/api/v1/briefing/today").with(owner.auth())).andExpect(status().isNoContent());
    }

    @Test
    void ruleSettingsAreForOwnersOnly() throws Exception {
        mvc.perform(get("/api/v1/household/rules").with(owner.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(11)))
                .andExpect(jsonPath("$[0].ruleId").value("R1"))
                .andExpect(jsonPath("$[0].enabled").value(true));
        mvc.perform(get("/api/v1/household/rules").with(member.auth()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("OWNER_ONLY"));
    }

    @Test
    void onlyTheActorOrAnOwnerCanUndoAndOnlyWithin30Minutes_AD7() throws Exception {
        Session other = api.memberOf(household, "Kiran");
        String batchId = wearOutfit(member);

        undo(other, batchId).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN_ACTION"));
        undo(api.ownerWithHousehold("Mira", "Elsewhere").owner(), batchId).andExpect(status().isNotFound());

        clock.advance(Duration.ofMinutes(31));
        undo(owner, batchId).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("UNDO_EXPIRED"));
    }

    @Test
    void anUndoneBatchCannotBeUndoneAgain() throws Exception {
        String batchId = wearOutfit(member);

        undo(owner, batchId).andExpect(status().isOk());
        undo(member, batchId).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("UNDO_EXPIRED"));
    }

    private ResultActions undo(Session session, String batchId) throws Exception {
        return mvc.perform(post("/api/v1/action-batches/" + batchId + "/undo").with(session.auth())
                .header("Idempotency-Key", UUID.randomUUID().toString()));
    }

    /** "Wear today" is the simplest action that records an undoable batch. */
    private String wearOutfit(Session session) throws Exception {
        List<String> items = List.of(createItem(session, "TOP", "WHITE"), createItem(session, "BOTTOM", "NAVY"),
                createItem(session, "FOOTWEAR", "BLACK"));
        return api.read(mvc.perform(api.asJson(post("/api/v1/outfits/wear"), session,
                                Map.of("clothingItemIds", items, "occasion", "CASUAL")))
                        .andExpect(status().isOk())
                        .andReturn().getResponse())
                .get("linkedChanges").get("actionBatchId").asText();
    }

    private String createItem(Session session, String category, String colour) throws Exception {
        return api.read(mvc.perform(api.asJson(post("/api/v1/wardrobe/items"), session,
                                Map.of("category", category, "colour", colour, "occasions", List.of("CASUAL"))))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse())
                .get("id").asText();
    }
}
