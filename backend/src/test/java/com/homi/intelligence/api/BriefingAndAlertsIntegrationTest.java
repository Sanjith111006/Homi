package com.homi.intelligence.api;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.homi.homecare.application.ChoreRolloverJob;
import com.homi.intelligence.application.MorningBriefingJob;
import com.homi.pantry.application.PantryItemExpiringSoon;
import com.homi.support.IntegrationTest;
import com.homi.support.TestApi.Household;
import com.homi.support.TestApi.Session;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Notifications sent by the intelligence module: the morning briefing (FR-INT-04, J6), expiring
 * food (R6) and missed chores (R11). A repeated job or event never notifies twice (FR-NOT-06).
 */
class BriefingAndAlertsIntegrationTest extends IntegrationTest {

    @Autowired
    private MorningBriefingJob briefingJob;

    @Autowired
    private ChoreRolloverJob rolloverJob;

    @Autowired
    private ApplicationEventPublisher events;

    @Autowired
    private TransactionTemplate transactions;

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
    void theBriefingIsAnnouncedOncePerDayAtEachMembersOwnTime_J6() throws Exception {
        mvc.perform(api.asJson(patch("/api/v1/me"), member, Map.of("briefingTime", "06:00")))
                .andExpect(status().isOk());

        moveTo("2026-12-11T00:35:00Z"); // 06:05 in Kolkata: Ravi's time, not yet Asha's 07:30
        briefingJob.run();
        briefingJob.run();
        notifications(member, "MORNING_BRIEFING", 1)
                .andExpect(jsonPath("$.items[?(@.type == 'MORNING_BRIEFING')].targetPath").value("/home"))
                .andExpect(jsonPath("$.items[?(@.type == 'MORNING_BRIEFING')].body")
                        .value("0 tasks and 0 chores today."));
        notifications(owner, "MORNING_BRIEFING", 0);

        moveTo("2026-12-11T02:05:00Z"); // 07:35
        briefingJob.run();
        notifications(member, "MORNING_BRIEFING", 1);
        notifications(owner, "MORNING_BRIEFING", 1);
    }

    @Test
    void aBriefingMissedByMoreThanTwoHoursIsNotSentLate() throws Exception {
        moveTo("2026-12-11T04:05:00Z"); // 09:35 in Kolkata, after downtime since before 07:30
        briefingJob.run();

        notifications(owner, "MORNING_BRIEFING", 0);
    }

    @Test
    void everyMemberIsWarnedOnceAboutExpiringFood_R6() throws Exception {
        String name = "Zz milk " + UUID.randomUUID().toString().substring(0, 8);
        String ingredient = read(mvc.perform(api.asJson(post("/api/v1/ingredients"), owner,
                Map.of("name", name, "category", "DAIRY", "canonicalUnit", "ML")))
                .andExpect(status().isCreated())).get("id").asText();
        JsonNode item = read(mvc.perform(api.asJson(post("/api/v1/pantry-items"), owner,
                Map.of("ingredientId", ingredient, "quantity", Map.of("amount", 500, "unit", "ML"),
                        "expiryDate", "2026-12-11"))).andExpect(status().isCreated()));
        PantryItemExpiringSoon event = new PantryItemExpiringSoon(household.id(),
                UUID.fromString(item.get("id").asText()),
                UUID.fromString(item.get("batches").get(0).get("id").asText()), LocalDate.of(2026, 12, 11));

        transactions.executeWithoutResult(status -> events.publishEvent(event));
        transactions.executeWithoutResult(status -> events.publishEvent(event));

        for (Session session : List.of(owner, member)) {
            notifications(session, "EXPIRY_ALERT", 1)
                    .andExpect(jsonPath("$.items[?(@.type == 'EXPIRY_ALERT')].title")
                            .value(name + " expires tomorrow"));
        }
    }

    @Test
    void aMissedChoreIsReportedToItsAssigneeAndTheOwnerOnly_R11() throws Exception {
        Session other = api.memberOf(household, "Kiran");
        mvc.perform(api.asJson(post("/api/v1/chores"), owner, Map.of("title", "Sweep",
                        "recurrence", Map.of("type", "DAILY"), "assigneeUserId", member.userId().toString())))
                .andExpect(status().isCreated());

        moveTo("2026-12-10T18:40:00Z"); // 00:10 on 11 December in Kolkata
        rolloverJob.run();
        rolloverJob.run();

        notifications(member, "CHORE_MISSED", 1)
                .andExpect(jsonPath("$.items[?(@.type == 'CHORE_MISSED')].title")
                        .value("You missed a chore yesterday"));
        notifications(owner, "CHORE_MISSED", 1)
                .andExpect(jsonPath("$.items[?(@.type == 'CHORE_MISSED')].title")
                        .value("A chore was missed yesterday"));
        notifications(api.refreshed(other), "CHORE_MISSED", 0);
    }

    /** Moves the clock and renews both sessions, because access tokens last 15 minutes. */
    private void moveTo(String instant) throws Exception {
        clock.set(Instant.parse(instant));
        owner = api.refreshed(owner);
        member = api.refreshed(member);
    }

    private ResultActions notifications(Session session, String type, int count) throws Exception {
        return mvc.perform(get("/api/v1/notifications").with(session.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[?(@.type == '" + type + "')]", hasSize(count)));
    }

    private JsonNode read(ResultActions result) throws Exception {
        return api.read(result.andReturn().getResponse());
    }
}
