package com.homi.tasks.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.homi.support.IntegrationTest;
import com.homi.support.TestApi.Household;
import com.homi.support.TestApi.Session;
import com.homi.tasks.application.TaskCommandService;
import com.homi.tasks.application.TaskRolloverJob;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * API.md §8.4 (US-10 to US-16, FR-TASK-01 to FR-TASK-09, J4, J8). The clock starts at
 * 2026-12-10T08:00Z, which is 13:30 on 10 December in the default Asia/Kolkata timezone.
 */
class TaskIntegrationTest extends IntegrationTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);

    @Autowired
    private TaskRolloverJob rolloverJob;

    @Autowired
    private TaskCommandService taskCommands;

    @Autowired
    private JdbcTemplate jdbc;

    private Household household;
    private Session owner;

    @BeforeEach
    void createHousehold() throws Exception {
        household = api.ownerWithHousehold("Asha", "Rao family");
        owner = household.owner();
    }

    @Test
    void onlyTheTitleIsRequired_US_10() throws Exception {
        mvc.perform(api.asJson(post("/api/v1/tasks"), owner, Map.of("title", "Call plumber")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Call plumber"))
                .andExpect(jsonPath("$.priority").value("MEDIUM"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.recurrence.type").value("NONE"))
                .andExpect(jsonPath("$.dueDate").value(nullValue()))
                .andExpect(jsonPath("$.reminderOffsetMinutes").value(nullValue()))
                .andExpect(jsonPath("$.source").value("MANUAL"))
                .andExpect(jsonPath("$.isOverdue").value(false))
                .andExpect(jsonPath("$.stepProgress.total").value(0))
                .andExpect(jsonPath("$.version").value(0));
    }

    @Test
    void aDueTimeGetsA15MinuteReminderUnlessTurnedOff_US_15() throws Exception {
        JsonNode task = createTask(Map.of("title", "Pay rent", "dueDate", "2026-12-10", "dueTime", "20:00"));
        assertThat(task.get("reminderOffsetMinutes").asInt()).isEqualTo(15);
        assertThat(task.get("dueTime").asText()).isEqualTo("20:00");
        assertThat(remindAt(task)).isEqualTo(Instant.parse("2026-12-10T14:15:00Z"));

        Map<String, Object> noReminder = new HashMap<>(Map.of("title", "Water plants", "dueDate", "2026-12-10",
                "dueTime", "18:00"));
        noReminder.put("reminderOffsetMinutes", null);
        assertThat(createTask(noReminder).get("reminderOffsetMinutes").isNull()).isTrue();
    }

    @Test
    void rejectsInconsistentFieldsWithFieldErrors() throws Exception {
        expectFieldError(Map.of("title", "x", "dueTime", "10:00"), "dueTime");
        expectFieldError(Map.of("title", "x", "dueDate", "2026-12-10", "dueTime", "10:00",
                "reminderOffsetMinutes", 10), "reminderOffsetMinutes");
        expectFieldError(Map.of("title", "x", "dueDate", "2026-12-10", "recurrence", Map.of("type", "WEEKLY")),
                "recurrence.weekdays");
        expectFieldError(Map.of("title", "x", "recurrence", Map.of("type", "DAILY")), "dueDate");
        expectFieldError(Map.of("title", "x".repeat(121)), "title");
    }

    @Test
    void myDayListsOverdueThenTimedThenAnytime_FR_TASK_02() throws Exception {
        createTask(Map.of("title", "Anytime", "dueDate", "2026-12-10"));
        createTask(Map.of("title", "Undated"));
        createTask(Map.of("title", "Evening", "dueDate", "2026-12-10", "dueTime", "19:00"));
        createTask(Map.of("title", "Morning low", "dueDate", "2026-12-10", "dueTime", "09:00", "priority", "LOW"));
        createTask(Map.of("title", "Morning high", "dueDate", "2026-12-10", "dueTime", "09:00", "priority", "HIGH"));
        createTask(Map.of("title", "Yesterday", "dueDate", "2026-12-09"));
        createTask(Map.of("title", "Tomorrow", "dueDate", "2026-12-11"));

        mvc.perform(get("/api/v1/tasks").param("date", "2026-12-10").with(owner.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].title", contains("Yesterday", "Morning high", "Morning low", "Evening",
                        "Anytime", "Undated")))
                .andExpect(jsonPath("$[0].isOverdue").value(true))
                .andExpect(jsonPath("$[1].isOverdue").value(true))
                .andExpect(jsonPath("$[3].isOverdue").value(false));
        // Overdue tasks appear only on today's view
        mvc.perform(get("/api/v1/tasks").param("date", "2026-12-11").with(owner.auth()))
                .andExpect(jsonPath("$[*].title", contains("Tomorrow", "Undated")));
    }

    @Test
    void tasksArePrivateToTheirOwner_FR_TASK_08() throws Exception {
        String taskId = createTask(Map.of("title", "Private")).get("id").asText();
        Session member = api.memberOf(household, "Ravi");
        Session outsider = api.ownerWithHousehold("Kiran", "Iyer family").owner();

        for (Session other : List.of(member, outsider)) {
            mvc.perform(get("/api/v1/tasks/" + taskId).with(other.auth())).andExpect(status().isNotFound());
            mvc.perform(post("/api/v1/tasks/" + taskId + "/complete").with(other.auth()))
                    .andExpect(status().isNotFound());
            mvc.perform(api.asJson(patch("/api/v1/tasks/" + taskId), other, Map.of("title", "Mine", "version", 0)))
                    .andExpect(status().isNotFound());
            mvc.perform(delete("/api/v1/tasks/" + taskId).with(other.auth())).andExpect(status().isNotFound());
            mvc.perform(get("/api/v1/tasks").param("date", "2026-12-10").with(other.auth()))
                    .andExpect(jsonPath("$", hasSize(0)));
        }
    }

    @Test
    void taskEndpointsNeedAUserWithAHousehold() throws Exception {
        Session homeless = api.signUp("Omar");

        mvc.perform(get("/api/v1/tasks").param("date", "2026-12-10")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/tasks").param("date", "2026-12-10").with(homeless.auth()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("HOUSEHOLD_REQUIRED"));
        mvc.perform(get("/api/v1/tasks").with(owner.auth()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("date"));
    }

    @Test
    void stepsMustBeCompletedInOrderAndTheLastOneCompletesTheParent_FR_TASK_05() throws Exception {
        JsonNode task = createTask(Map.of("title", "Laundry", "steps",
                List.of(Map.of("title", "Wash"), Map.of("title", "Dry"), Map.of("title", "Fold"))));
        String wash = task.at("/steps/0/id").asText();
        String dry = task.at("/steps/1/id").asText();
        String fold = task.at("/steps/2/id").asText();
        assertThat(task.at("/steps/1/locked").asBoolean()).isTrue();

        mvc.perform(post("/api/v1/tasks/" + dry + "/complete").with(owner.auth()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STEP_LOCKED"));
        mvc.perform(post("/api/v1/tasks/" + wash + "/complete").with(owner.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.steps[1].locked").value(false))
                .andExpect(jsonPath("$.data.stepProgress.done").value(1))
                .andExpect(jsonPath("$.linkedChanges").value(nullValue()))
                .andExpect(jsonPath("$.warnings", hasSize(0)));
        mvc.perform(post("/api/v1/tasks/" + dry + "/complete").with(owner.auth())).andExpect(status().isOk());
        mvc.perform(post("/api/v1/tasks/" + fold + "/complete").with(owner.auth()))
                .andExpect(jsonPath("$.data.status").value("DONE"))
                .andExpect(jsonPath("$.data.completedAt").value("2026-12-10T08:00:00Z"));
    }

    @Test
    void completingALaundryStepSuggestsAReminderForTheNextStep_R7_J4() throws Exception {
        JsonNode task = createTask(Map.of("title", "Laundry", "steps",
                List.of(Map.of("title", "Wash"), Map.of("title", "Dry"))));

        mvc.perform(post("/api/v1/tasks/" + task.at("/steps/0/id").asText() + "/complete").with(owner.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suggestions", hasSize(1)))
                .andExpect(jsonPath("$.suggestions[0].type").value("NEXT_STEP_REMINDER"))
                .andExpect(jsonPath("$.suggestions[0].acceptAction.method").value("POST"));
        // The suggestion belongs to that one response only
        mvc.perform(post("/api/v1/tasks/" + task.at("/steps/1/id").asText() + "/complete").with(owner.auth()))
                .andExpect(jsonPath("$.suggestions", hasSize(0)));
    }

    @Test
    void reopeningAStepReopensTheParentAndLocksLaterSteps_FR_TASK_06() throws Exception {
        JsonNode task = createTask(Map.of("title", "Laundry", "steps",
                List.of(Map.of("title", "Wash"), Map.of("title", "Dry"), Map.of("title", "Fold"))));
        String taskId = task.get("id").asText();
        mvc.perform(post("/api/v1/tasks/" + taskId + "/complete").with(owner.auth()))
                .andExpect(jsonPath("$.data.stepProgress.done").value(3));

        mvc.perform(post("/api/v1/tasks/" + task.at("/steps/1/id").asText() + "/reopen").with(owner.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.steps[0].status").value("DONE"))
                .andExpect(jsonPath("$.steps[1].status").value("PENDING"))
                .andExpect(jsonPath("$.steps[2].status").value("PENDING"))
                .andExpect(jsonPath("$.steps[2].locked").value(true));
    }

    @Test
    void editingStepsKeepsIdsAndProtectsCompletedSteps_API_7_4() throws Exception {
        JsonNode task = createTask(Map.of("title", "Laundry", "steps",
                List.of(Map.of("title", "Wash"), Map.of("title", "Dry"), Map.of("title", "Fold"))));
        String taskId = task.get("id").asText();
        String wash = task.at("/steps/0/id").asText();
        String dry = task.at("/steps/1/id").asText();
        String fold = task.at("/steps/2/id").asText();
        mvc.perform(post("/api/v1/tasks/" + wash + "/complete").with(owner.auth()));

        mvc.perform(api.asJson(patch("/api/v1/tasks/" + taskId), owner, Map.of("version", 0, "steps", List.of(
                        Map.of("id", wash, "title", "Wash"),
                        Map.of("id", fold, "title", "Fold neatly"),
                        Map.of("title", "Iron"),
                        Map.of("id", dry, "title", "Dry")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps[*].title", contains("Wash", "Fold neatly", "Iron", "Dry")))
                .andExpect(jsonPath("$.steps[1].id").value(fold))
                .andExpect(jsonPath("$.steps[0].status").value("DONE"));

        mvc.perform(api.asJson(patch("/api/v1/tasks/" + taskId), owner, Map.of("version", 1, "steps", List.of(
                        Map.of("id", dry, "title", "Dry")))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATE"));
    }

    @Test
    void patchUsesOptimisticLockingAndCanClearNullableFields_API_2_6() throws Exception {
        String taskId = createTask(Map.of("title", "Pay rent", "notes", "Landlord", "dueDate", "2026-12-12",
                "dueTime", "10:00")).get("id").asText();

        Map<String, Object> clear = new HashMap<>();
        clear.put("dueTime", null);
        clear.put("notes", null);
        clear.put("version", 0);
        mvc.perform(api.asJson(patch("/api/v1/tasks/" + taskId), owner, clear))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dueTime").value(nullValue()))
                .andExpect(jsonPath("$.reminderOffsetMinutes").value(nullValue()))
                .andExpect(jsonPath("$.notes").value(nullValue()))
                .andExpect(jsonPath("$.dueDate").value("2026-12-12"))
                .andExpect(jsonPath("$.version").value(1));

        mvc.perform(api.asJson(patch("/api/v1/tasks/" + taskId), owner, Map.of("title", "Old", "version", 0)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STALE_VERSION"))
                .andExpect(jsonPath("$.current.title").value("Pay rent"));
    }

    @Test
    void completingARecurringTaskCreatesTheNextOccurrenceWithItsSteps_FR_TASK_04() throws Exception {
        String taskId = createTask(Map.of("title", "Morning routine", "dueDate", "2026-12-10", "dueTime", "07:00",
                "recurrence", Map.of("type", "DAILY"), "steps", List.of(Map.of("title", "Make bed"))))
                .get("id").asText();

        mvc.perform(post("/api/v1/tasks/" + taskId + "/complete").with(owner.auth())).andExpect(status().isOk());
        mvc.perform(post("/api/v1/tasks/" + taskId + "/complete").with(owner.auth())).andExpect(status().isOk());

        mvc.perform(get("/api/v1/tasks").param("date", "2026-12-11").with(owner.auth()))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Morning routine"))
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[0].dueTime").value("07:00"))
                .andExpect(jsonPath("$[0].reminderOffsetMinutes").value(15))
                .andExpect(jsonPath("$[0].steps[0].title").value("Make bed"))
                .andExpect(jsonPath("$[0].steps[0].status").value("PENDING"));
    }

    @Test
    void theDailyRolloverKeepsOnlyTheLatestMissedOccurrence_FR_TASK_04_NFR_REL_01() throws Exception {
        String firstId = createTask(Map.of("title", "Charge devices", "dueDate", "2026-12-08",
                "recurrence", Map.of("type", "DAILY"))).get("id").asText();

        rolloverJob.run();
        rolloverJob.run();

        mvc.perform(get("/api/v1/tasks").param("date", "2026-12-10").with(owner.auth()))
                .andExpect(jsonPath("$[*].dueDate", contains("2026-12-08", "2026-12-10")))
                .andExpect(jsonPath("$[0].isOverdue").value(true));

        clock.advance(Duration.ofDays(1));
        owner = api.refreshed(owner);
        rolloverJob.run();

        mvc.perform(get("/api/v1/tasks/" + firstId).with(owner.auth()))
                .andExpect(jsonPath("$.status").value("SKIPPED"));
        mvc.perform(get("/api/v1/tasks").param("date", "2026-12-11").with(owner.auth()))
                .andExpect(jsonPath("$[*].dueDate", contains("2026-12-10", "2026-12-11")));
    }

    @Test
    void futureScopeEditsLaterOccurrencesAndSeriesDeleteRemovesAll() throws Exception {
        String taskId = createTask(Map.of("title", "Gym", "dueDate", "2026-12-09",
                "recurrence", Map.of("type", "DAILY"))).get("id").asText();
        rolloverJob.run();

        mvc.perform(api.asJson(patch("/api/v1/tasks/" + taskId), owner,
                        Map.of("title", "Gym session", "priority", "HIGH", "version", 0, "scope", "FUTURE")))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/tasks").param("date", "2026-12-10").with(owner.auth()))
                .andExpect(jsonPath("$[*].title", contains("Gym session", "Gym session")))
                .andExpect(jsonPath("$[1].priority").value("HIGH"));

        mvc.perform(delete("/api/v1/tasks/" + taskId).param("scope", "SERIES").with(owner.auth()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/tasks").param("date", "2026-12-10").with(owner.auth()))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void offersLaterTodayAndTomorrowForAMissedTask_J8_FR_INT_05() throws Exception {
        String missed = createTask(Map.of("title", "Call bank", "dueDate", "2026-12-10", "dueTime", "11:00"))
                .get("id").asText();
        createTask(Map.of("title", "Busy", "dueDate", "2026-12-10", "dueTime", "14:10"));

        mvc.perform(get("/api/v1/tasks/" + missed + "/reschedule-options").with(owner.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.laterToday.dueDate").value("2026-12-10"))
                .andExpect(jsonPath("$.laterToday.dueTime").value("14:30"))
                .andExpect(jsonPath("$.tomorrow.dueDate").value("2026-12-11"))
                .andExpect(jsonPath("$.tomorrow.dueTime").value("11:00"));

        JsonNode moved = api.read(mvc.perform(api.asJson(post("/api/v1/tasks/" + missed + "/reschedule"), owner,
                        Map.of("dueDate", "2026-12-10", "dueTime", "14:30")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isOverdue").value(false))
                .andReturn().getResponse());
        assertThat(remindAt(moved)).isEqualTo(Instant.parse("2026-12-10T08:45:00Z"));
    }

    @Test
    void laterTodayIsNullLateInTheEvening_FR_INT_05() throws Exception {
        clock.set(Instant.parse("2026-12-10T16:05:00Z")); // 21:35 in Asia/Kolkata
        owner = api.refreshed(owner);
        String missed = createTask(Map.of("title", "Call bank", "dueDate", "2026-12-10", "dueTime", "11:00"))
                .get("id").asText();

        mvc.perform(get("/api/v1/tasks/" + missed + "/reschedule-options").with(owner.auth()))
                .andExpect(jsonPath("$.laterToday").value(nullValue()));
    }

    @Test
    void templatesCreateTheTaskAndItsSteps_US_14() throws Exception {
        JsonNode templates = api.read(mvc.perform(get("/api/v1/task-templates").with(owner.auth()))
                .andExpect(status().isOk()).andReturn().getResponse());
        String laundry = templateId(templates, "LAUNDRY");
        String chargeDevices = templateId(templates, "CHARGE_DEVICES");

        mvc.perform(api.asJson(post("/api/v1/tasks/from-template"), owner,
                        Map.of("templateId", laundry, "dueDate", "2026-12-10", "dueTime", "18:00")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Laundry"))
                .andExpect(jsonPath("$.source").value("TEMPLATE"))
                .andExpect(jsonPath("$.reminderOffsetMinutes").value(15))
                .andExpect(jsonPath("$.steps[*].title", contains("Wash", "Dry", "Fold", "Put away")));
        mvc.perform(api.asJson(post("/api/v1/tasks/from-template"), owner, Map.of("templateId", chargeDevices)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.recurrence.type").value("DAILY"))
                .andExpect(jsonPath("$.dueDate").value("2026-12-10"));
        mvc.perform(api.asJson(post("/api/v1/tasks/from-template"), owner,
                        Map.of("templateId", UUID.randomUUID().toString())))
                .andExpect(status().isNotFound());
    }

    @Test
    void changingTheHouseholdTimezoneRecomputesReminders_API_8_3() throws Exception {
        JsonNode task = createTask(Map.of("title", "Pay rent", "dueDate", "2026-12-12", "dueTime", "20:00"));

        mvc.perform(api.asJson(patch("/api/v1/household"), owner, Map.of("timezone", "Europe/London", "version", 0)))
                .andExpect(status().isOk());

        assertThat(remindAt(task)).isEqualTo(Instant.parse("2026-12-12T19:45:00Z"));
    }

    @Test
    void aRemovedMemberLosesTheirPersonalTasks_DATABASE_5_1() throws Exception {
        Session member = api.memberOf(household, "Ravi");
        mvc.perform(api.asJson(post("/api/v1/tasks"), member, Map.of("title", "Mine")))
                .andExpect(status().isCreated());

        mvc.perform(delete("/api/v1/household/members/" + member.userId()).with(owner.auth()))
                .andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("SELECT count(*) FROM tasks WHERE user_id = ?", Integer.class,
                member.userId())).isZero();
    }

    @Test
    void ruleTasksAreIdempotentBySourceKey_FR_INT_01() {
        TaskCommandService.RuleTask request = new TaskCommandService.RuleTask(household.id(), owner.userId(),
                "R3:test:" + UUID.randomUUID(), "Cook dinner", TODAY, java.time.LocalTime.of(20, 0), 30, null);

        UUID first = taskCommands.createRuleTask(request);
        UUID second = taskCommands.createRuleTask(request);

        assertThat(second).isEqualTo(first);
        assertThat(jdbc.queryForObject("SELECT source FROM tasks WHERE id = ?", String.class, first)).isEqualTo("RULE");
    }

    private JsonNode createTask(Map<String, ?> body) throws Exception {
        return api.read(mvc.perform(api.asJson(post("/api/v1/tasks"), owner, body))
                .andExpect(status().isCreated())
                .andReturn().getResponse());
    }

    private void expectFieldError(Map<String, ?> body, String field) throws Exception {
        mvc.perform(api.asJson(post("/api/v1/tasks"), owner, body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value(field));
    }

    private Instant remindAt(JsonNode task) {
        return jdbc.queryForObject("SELECT remind_at FROM tasks WHERE id = ?", java.sql.Timestamp.class,
                UUID.fromString(task.get("id").asText())).toInstant();
    }

    private static String templateId(JsonNode templates, String code) {
        for (JsonNode template : templates) {
            if (template.get("code").asText().equals(code)) {
                return template.get("id").asText();
            }
        }
        throw new AssertionError("No template " + code);
    }
}
