package com.homi.intelligence.api;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.homi.homecare.application.ChoreRolloverJob;
import com.homi.intelligence.domain.RuleId;
import com.homi.support.IntegrationTest;
import com.homi.support.TestApi.Household;
import com.homi.support.TestApi.Session;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

/**
 * API.md §8.11 (US-70, US-71, DESIGN §7.13) and {@code /household/rules}. The clock starts on
 * Thursday 10 December 2026 at 13:30 in Asia/Kolkata.
 */
class IntelligenceIntegrationTest extends IntegrationTest {

    @Autowired
    private ChoreRolloverJob rolloverJob;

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
    void briefingListsYesterdaysMissedChoresInFull_J6() throws Exception {
        mvc.perform(api.asJson(post("/api/v1/chores"), owner, Map.of("title", "Sweep", "category", "CLEANING",
                        "recurrence", Map.of("type", "DAILY"), "assigneeUserId", member.userId().toString())))
                .andExpect(status().isCreated());
        // 08:30 on 11 December in Kolkata: after the daily rollover and the default briefing time.
        clock.set(Instant.parse("2026-12-11T03:00:00Z"));
        rolloverJob.run();
        member = api.refreshed(member);
        owner = api.refreshed(owner);

        mvc.perform(get("/api/v1/briefing/today").with(member.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.choresToday.count").value(1))
                .andExpect(jsonPath("$.missedYesterday", hasSize(1)))
                .andExpect(jsonPath("$.missedYesterday[0].title").value("Sweep"))
                .andExpect(jsonPath("$.missedYesterday[0].category").value("CLEANING"))
                .andExpect(jsonPath("$.missedYesterday[0].dueDate").value("2026-12-10"))
                .andExpect(jsonPath("$.missedYesterday[0].status").value("MISSED"))
                .andExpect(jsonPath("$.missedYesterday[0].isOverdue").value(true))
                .andExpect(jsonPath("$.missedYesterday[0].assignee.name").value("Ravi"))
                .andExpect(jsonPath("$.missedYesterday[0].canComplete").value(true));
        // Only the user's own chores.
        mvc.perform(get("/api/v1/briefing/today").with(owner.auth()))
                .andExpect(jsonPath("$.missedYesterday", hasSize(0)));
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
    void anOwnerTurnsARuleOffAndOnAgain_US_75() throws Exception {
        saveRules(owner, rulesWithDisabled("R10")).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(11)))
                .andExpect(jsonPath("$[?(@.enabled == false)].ruleId").value("R10"));
        mvc.perform(get("/api/v1/household/rules").with(owner.auth()))
                .andExpect(jsonPath("$[?(@.enabled == false)].ruleId").value("R10"));
        // R10 no longer offers to iron the outfit; the outfit itself is still worn.
        wear(member).andExpect(jsonPath("$.suggestions", hasSize(0)))
                .andExpect(jsonPath("$.linkedChanges.changes", hasSize(1)));

        saveRules(owner, rulesWithDisabled()).andExpect(status().isOk());
        wear(owner).andExpect(jsonPath("$.suggestions[0].type").value("IRON_OUTFIT"));
    }

    @Test
    void aRuleThatIsLeftOutKeepsItsToggle() throws Exception {
        saveRules(owner, rulesWithDisabled("R1", "R7")).andExpect(status().isOk());

        saveRules(owner, List.of(Map.of("ruleId", "R1", "enabled", true))).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(11)))
                .andExpect(jsonPath("$[?(@.enabled == false)].ruleId").value("R7"));
    }

    @Test
    void ruleTogglesAreForOwnersAndValidated() throws Exception {
        saveRules(member, rulesWithDisabled("R1")).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("OWNER_ONLY"));
        saveRules(member, List.of()).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("OWNER_ONLY"));

        Map<String, Object> r1 = Map.of("ruleId", "R1", "enabled", false);
        saveRules(owner, List.of(r1, r1)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("rules"));
        saveRules(owner, List.of(Map.of("ruleId", "R99", "enabled", true))).andExpect(status().isBadRequest());
        saveRules(owner, List.of(Map.of("ruleId", "R1"))).andExpect(status().isBadRequest());

        mvc.perform(get("/api/v1/household/rules").with(owner.auth()))
                .andExpect(jsonPath("$[?(@.enabled == false)]", hasSize(0)));
    }

    @Test
    void onlyTheActorOrAnOwnerCanUndoAndOnlyWithin30Minutes_AD7() throws Exception {
        Session other = api.memberOf(household, "Kiran");
        String batchId = wearOutfit(member);

        undo(other, batchId).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN_ACTION"));
        undo(api.ownerWithHousehold("Mira", "Elsewhere").owner(), batchId).andExpect(status().isNotFound());

        clock.advance(Duration.ofMinutes(31));
        undo(api.refreshed(owner), batchId).andExpect(status().isConflict())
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
        return api.read(wear(session).andReturn().getResponse()).get("linkedChanges").get("actionBatchId").asText();
    }

    private ResultActions wear(Session session) throws Exception {
        List<String> items = List.of(createItem(session, "TOP", "WHITE"), createItem(session, "BOTTOM", "NAVY"),
                createItem(session, "FOOTWEAR", "BLACK"));
        return mvc.perform(api.asJson(post("/api/v1/outfits/wear"), session,
                        Map.of("clothingItemIds", items, "occasion", "CASUAL")))
                .andExpect(status().isOk());
    }

    private ResultActions saveRules(Session session, List<Map<String, Object>> rules) throws Exception {
        return mvc.perform(api.asJson(put("/api/v1/household/rules"), session, Map.of("rules", rules)));
    }

    /** All 11 toggles, as API.md §8.3 sends them. */
    private static List<Map<String, Object>> rulesWithDisabled(String... disabled) {
        List<Map<String, Object>> rules = new ArrayList<>();
        for (RuleId rule : RuleId.values()) {
            rules.add(Map.of("ruleId", rule.name(), "enabled", !Arrays.asList(disabled).contains(rule.name())));
        }
        return rules;
    }

    private String createItem(Session session, String category, String colour) throws Exception {
        return api.read(mvc.perform(api.asJson(post("/api/v1/wardrobe/items"), session,
                                Map.of("category", category, "colour", colour, "occasions", List.of("CASUAL"))))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse())
                .get("id").asText();
    }
}
