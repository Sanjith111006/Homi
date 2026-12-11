package com.homi.homecare.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.homi.homecare.application.ChoreRolloverJob;
import com.homi.support.IntegrationTest;
import com.homi.support.TestApi.Household;
import com.homi.support.TestApi.Session;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

/**
 * API.md §8.5 (US-20 to US-24, FR-CHORE-01 to FR-CHORE-08). The clock starts at 2026-12-10T08:00Z,
 * which is 13:30 on Thursday 10 December in the default Asia/Kolkata timezone.
 */
class ChoreIntegrationTest extends IntegrationTest {

    /** 00:10 on 11 December in Asia/Kolkata: after the 00:05 daily run. */
    private static final Instant NEXT_DAY_AFTER_ROLLOVER = Instant.parse("2026-12-10T18:40:00Z");

    @Autowired
    private ChoreRolloverJob rolloverJob;

    private Household household;
    private Session owner;
    private Session ravi;
    private Session kiran;

    @BeforeEach
    void createHousehold() throws Exception {
        household = api.ownerWithHousehold("Asha", "Rao family");
        owner = household.owner();
        ravi = api.memberOf(household, "Ravi");
        kiran = api.memberOf(household, "Kiran");
    }

    @Test
    void creatingAChoreGeneratesTheNextSevenDays_US_20() throws Exception {
        mvc.perform(api.asJson(post("/api/v1/chores"), ravi,
                        Map.of("title", "Water plants", "recurrence", Map.of("type", "DAILY"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.category").value("OTHER"))
                .andExpect(jsonPath("$.startDate").value("2026-12-10"))
                .andExpect(jsonPath("$.assignee").value(nullValue()))
                .andExpect(jsonPath("$.createdBy.name").value("Ravi"))
                .andExpect(jsonPath("$.createdBy.formerMember").value(false))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.canDelete").value(true))
                .andExpect(jsonPath("$.version").value(0));

        board(owner, "2026-12-10", "2026-12-23")
                .andExpect(jsonPath("$", hasSize(7)))
                .andExpect(jsonPath("$[0].dueDate").value("2026-12-10"))
                .andExpect(jsonPath("$[6].dueDate").value("2026-12-16"))
                .andExpect(jsonPath("$[*].status", everyItem(is("PENDING"))));
    }

    @Test
    void weeklyAndMaintenanceChoresFollowTheirRule_US_24() throws Exception {
        createChore(owner, Map.of("title", "Clean AC filter", "category", "MAINTENANCE",
                "recurrence", Map.of("type", "WEEKLY", "weekdays", List.of("FRI"))));

        board(owner, "2026-12-10", "2026-12-16")
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].dueDate").value("2026-12-11"))
                .andExpect(jsonPath("$[0].category").value("MAINTENANCE"));
    }

    @Test
    void rejectsInvalidChores() throws Exception {
        Session outsider = api.ownerWithHousehold("Omar", "Khan family").owner();

        expectFieldError(Map.of("title", "x", "recurrence", Map.of("type", "NONE")), "recurrence.type");
        expectFieldError(Map.of("title", "x"), "recurrence");
        expectFieldError(Map.of("title", "x", "recurrence", Map.of("type", "MONTHLY")), "recurrence.monthDay");
        expectFieldError(Map.of("title", "x", "recurrence", Map.of("type", "DAILY"),
                "assigneeUserId", outsider.userId().toString()), "assigneeUserId");
    }

    @Test
    void onlyTheOwnerOrTheCreatorCanDelete_API_4_3() throws Exception {
        String ravisChore = createChore(ravi, daily("Dishes")).get("id").asText();
        String kiransChore = createChore(kiran, daily("Laundry")).get("id").asText();

        mvc.perform(get("/api/v1/chores/" + ravisChore).with(kiran.auth()))
                .andExpect(jsonPath("$.canDelete").value(false));
        mvc.perform(delete("/api/v1/chores/" + ravisChore).with(kiran.auth()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN_ACTION"));
        mvc.perform(delete("/api/v1/chores/" + ravisChore).with(ravi.auth())).andExpect(status().isNoContent());
        mvc.perform(delete("/api/v1/chores/" + kiransChore).with(owner.auth())).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/chores").with(owner.auth())).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void theAssigneeTheOwnerOrAnyoneForUnassignedCanComplete_FR_CHORE_06() throws Exception {
        createChore(owner, Map.of("title", "Feed cat", "recurrence", Map.of("type", "DAILY"),
                "assigneeUserId", ravi.userId().toString()));
        createChore(owner, daily("Take out trash"));
        JsonNode today = api.read(board(kiran, "2026-12-10", "2026-12-10").andReturn().getResponse());
        String feedCat = occurrenceId(today, "Feed cat");
        String trash = occurrenceId(today, "Take out trash");

        mvc.perform(post("/api/v1/chore-occurrences/" + feedCat + "/complete").with(kiran.auth()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN_ACTION"));
        mvc.perform(post("/api/v1/chore-occurrences/" + feedCat + "/complete").with(ravi.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.completedBy.name").value("Ravi"))
                .andExpect(jsonPath("$.completedAt").value("2026-12-10T08:00:00Z"))
                .andExpect(jsonPath("$.assignee.name").value("Ravi"));
        mvc.perform(post("/api/v1/chore-occurrences/" + trash + "/complete").with(kiran.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedBy.name").value("Kiran"));
        mvc.perform(post("/api/v1/chore-occurrences/" + feedCat + "/reopen").with(owner.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.completedBy").value(nullValue()));
    }

    @Test
    void choresOfAnotherHouseholdAreNotFound_FR_HH_05() throws Exception {
        String choreId = createChore(owner, daily("Dishes")).get("id").asText();
        String occurrence = api.read(board(owner, "2026-12-10", "2026-12-10").andReturn().getResponse())
                .get(0).get("id").asText();
        Session outsider = api.ownerWithHousehold("Omar", "Khan family").owner();

        mvc.perform(get("/api/v1/chores/" + choreId).with(outsider.auth())).andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/chores/" + choreId).with(outsider.auth())).andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/chore-occurrences/" + occurrence + "/complete").with(outsider.auth()))
                .andExpect(status().isNotFound());
        board(outsider, "2026-12-10", "2026-12-16").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void unfinishedChoresBecomeMissedAndStayOverdueForOneDay_FR_CHORE_03() throws Exception {
        createChore(owner, Map.of("title", "Sweep", "recurrence", Map.of("type", "DAILY"),
                "assigneeUserId", ravi.userId().toString()));

        clock.set(NEXT_DAY_AFTER_ROLLOVER);
        rolloverJob.run();
        rolloverJob.run();
        ravi = api.refreshed(ravi);

        board(ravi, "2026-12-11", "2026-12-17")
                .andExpect(jsonPath("$", hasSize(8)))
                .andExpect(jsonPath("$[0].dueDate").value("2026-12-10"))
                .andExpect(jsonPath("$[0].status").value("MISSED"))
                .andExpect(jsonPath("$[0].isOverdue").value(true))
                .andExpect(jsonPath("$[7].dueDate").value("2026-12-17"));

        String missed = api.read(board(ravi, "2026-12-11", "2026-12-11").andReturn().getResponse())
                .get(0).get("id").asText();
        mvc.perform(post("/api/v1/chore-occurrences/" + missed + "/complete").with(ravi.auth()))
                .andExpect(jsonPath("$.status").value("DONE"));
        mvc.perform(post("/api/v1/chore-occurrences/" + missed + "/reopen").with(ravi.auth()))
                .andExpect(jsonPath("$.status").value("MISSED"));
    }

    @Test
    void aMissedChoreCanBeRescheduledWithin14Days_R11_J5() throws Exception {
        createChore(owner, daily("Mop floor"));
        clock.set(NEXT_DAY_AFTER_ROLLOVER);
        rolloverJob.run();
        owner = api.refreshed(owner);
        String missed = api.read(board(owner, "2026-12-11", "2026-12-11").andReturn().getResponse())
                .get(0).get("id").asText();

        mvc.perform(api.asJson(post("/api/v1/chore-occurrences/" + missed + "/reschedule"), owner,
                        Map.of("dueDate", "2026-12-26")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("dueDate"));
        mvc.perform(api.asJson(post("/api/v1/chore-occurrences/" + missed + "/reschedule"), owner,
                        Map.of("dueDate", "2026-12-12")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.dueDate").value("2026-12-12"))
                .andExpect(jsonPath("$.scheduledDate").value("2026-12-10"));
    }

    @Test
    void pausingStopsNewOccurrencesAndEditsRegenerateTheFuture_FR_CHORE_08() throws Exception {
        String choreId = createChore(owner, daily("Dust shelves")).get("id").asText();

        mvc.perform(api.asJson(patch("/api/v1/chores/" + choreId), owner, Map.of("active", false, "version", 0)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.version").value(1));
        board(owner, "2026-12-10", "2026-12-16").andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/v1/chores").param("active", "false").with(owner.auth()))
                .andExpect(jsonPath("$", hasSize(1)));

        mvc.perform(api.asJson(patch("/api/v1/chores/" + choreId), owner, Map.of("active", true,
                        "assigneeUserId", kiran.userId().toString(), "dueTime", "18:00", "version", 1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignee.name").value("Kiran"));
        board(owner, "2026-12-10", "2026-12-16")
                .andExpect(jsonPath("$", hasSize(7)))
                .andExpect(jsonPath("$[*].assignee.name", everyItem(is("Kiran"))))
                .andExpect(jsonPath("$[0].dueTime").value("18:00"));

        Map<String, Object> unassign = new HashMap<>();
        unassign.put("assigneeUserId", null);
        unassign.put("version", 2);
        mvc.perform(api.asJson(patch("/api/v1/chores/" + choreId), owner, unassign))
                .andExpect(jsonPath("$.assignee").value(nullValue()))
                .andExpect(jsonPath("$.dueTime").value("18:00"));
        mvc.perform(api.asJson(patch("/api/v1/chores/" + choreId), owner, Map.of("title", "Old", "version", 0)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STALE_VERSION"))
                .andExpect(jsonPath("$.current.title").value("Dust shelves"));
    }

    @Test
    void theBoardFiltersByAssigneeStatusAndCategory_FR_CHORE_04() throws Exception {
        createChore(owner, Map.of("title", "Mine", "category", "KITCHEN", "recurrence", Map.of("type", "DAILY"),
                "assigneeUserId", ravi.userId().toString()));
        createChore(owner, Map.of("title", "Kirans", "category", "PETS", "recurrence", Map.of("type", "DAILY"),
                "assigneeUserId", kiran.userId().toString()));
        createChore(owner, daily("Nobodys"));

        mvc.perform(get("/api/v1/chore-occurrences").with(ravi.auth())
                        .param("from", "2026-12-10").param("to", "2026-12-10").param("assignee", "me"))
                .andExpect(jsonPath("$[*].title", contains("Mine")));
        mvc.perform(get("/api/v1/chore-occurrences").with(ravi.auth())
                        .param("from", "2026-12-10").param("to", "2026-12-10")
                        .param("assignee", "unassigned").param("assignee", kiran.userId().toString()))
                .andExpect(jsonPath("$[*].title", contains("Kirans", "Nobodys")));
        mvc.perform(get("/api/v1/chore-occurrences").with(ravi.auth())
                        .param("from", "2026-12-10").param("to", "2026-12-10").param("category", "PETS"))
                .andExpect(jsonPath("$[*].title", contains("Kirans")));
        mvc.perform(get("/api/v1/chore-occurrences").with(ravi.auth())
                        .param("from", "2026-12-10").param("to", "2026-12-10").param("status", "DONE"))
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/v1/chore-occurrences").with(ravi.auth())
                        .param("from", "2026-12-10").param("to", "2026-12-10").param("assignee", "someone"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void theBoardRangeIsAtMost14Days() throws Exception {
        board(owner, "2026-12-10", "2026-12-24")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("to"));
        board(owner, "2026-12-10", "2026-12-09").andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/chore-occurrences").with(owner.auth()).param("from", "2026-12-10"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void historyCountsDoneAndMissedPerMember_FR_CHORE_07() throws Exception {
        createChore(owner, Map.of("title", "Feed cat", "recurrence", Map.of("type", "DAILY"),
                "assigneeUserId", ravi.userId().toString()));
        String today = api.read(board(ravi, "2026-12-10", "2026-12-10").andReturn().getResponse())
                .get(0).get("id").asText();
        mvc.perform(post("/api/v1/chore-occurrences/" + today + "/complete").with(ravi.auth()));
        clock.set(Instant.parse("2026-12-11T18:40:00Z")); // 00:10 on 12 December: 11 December is missed
        rolloverJob.run();
        ravi = api.refreshed(ravi);

        mvc.perform(get("/api/v1/chores/history").with(ravi.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary", hasSize(3)))
                .andExpect(jsonPath("$.summary[?(@.member.name == 'Ravi')].done").value(contains(1)))
                .andExpect(jsonPath("$.summary[?(@.member.name == 'Ravi')].missed").value(contains(1)))
                .andExpect(jsonPath("$.occurrences.totalItems").value(2))
                .andExpect(jsonPath("$.occurrences.items[0].status").value("MISSED"))
                .andExpect(jsonPath("$.occurrences.items[1].status").value("DONE"));
        mvc.perform(get("/api/v1/chores/history").with(ravi.auth()).param("size", "1"))
                .andExpect(jsonPath("$.occurrences.items", hasSize(1)))
                .andExpect(jsonPath("$.occurrences.totalPages").value(2));
        mvc.perform(get("/api/v1/chores/history").with(ravi.auth()).param("days", "31"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aRemovedMemberIsUnassignedFromChores_DATABASE_5_1() throws Exception {
        String choreId = createChore(owner, Map.of("title", "Feed cat", "recurrence", Map.of("type", "DAILY"),
                "assigneeUserId", ravi.userId().toString())).get("id").asText();

        mvc.perform(delete("/api/v1/household/members/" + ravi.userId()).with(owner.auth()))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/chores/" + choreId).with(owner.auth()))
                .andExpect(jsonPath("$.assignee").value(nullValue()));
        board(owner, "2026-12-10", "2026-12-10").andExpect(jsonPath("$[0].assignee").value(nullValue()));
    }

    private JsonNode createChore(Session session, Map<String, ?> body) throws Exception {
        return api.read(mvc.perform(api.asJson(post("/api/v1/chores"), session, body))
                .andExpect(status().isCreated())
                .andReturn().getResponse());
    }

    private static Map<String, Object> daily(String title) {
        return Map.of("title", title, "recurrence", Map.of("type", "DAILY"));
    }

    private ResultActions board(Session session, String from, String to) throws Exception {
        return mvc.perform(get("/api/v1/chore-occurrences").with(session.auth()).param("from", from).param("to", to));
    }

    private void expectFieldError(Map<String, ?> body, String field) throws Exception {
        mvc.perform(api.asJson(post("/api/v1/chores"), owner, body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value(field));
    }

    private static String occurrenceId(JsonNode occurrences, String title) {
        for (JsonNode occurrence : occurrences) {
            if (occurrence.get("title").asText().equals(title)) {
                return occurrence.get("id").asText();
            }
        }
        throw new AssertionError("No occurrence " + title);
    }
}
