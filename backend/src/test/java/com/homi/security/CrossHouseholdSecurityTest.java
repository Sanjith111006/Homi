package com.homi.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import com.fasterxml.jackson.databind.JsonNode;
import com.homi.common.web.IdempotentRequests;
import com.homi.notifications.application.NewNotification;
import com.homi.notifications.application.NotificationService;
import com.homi.notifications.application.NotificationType;
import com.homi.support.IntegrationTest;
import com.homi.support.TestApi.Household;
import com.homi.support.TestApi.Session;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Cross-household security sweep (FR-HH-05, NFR-SEC-04, PRD §18.1 item 4, ARCHITECTURE.md §15.2):
 * household A owns one resource of every kind; a user from household B must get {@code 404} for
 * every endpoint that takes one of A's IDs (API.md §4.1: other households' resources are not found,
 * never forbidden), and must never see A's IDs in any list. Driven by the OpenAPI spec, so a new
 * endpoint that is not covered here fails the build instead of going untested.
 */
class CrossHouseholdSecurityTest extends IntegrationTest {

    @Autowired
    private NotificationService notifications;

    @Autowired
    private JdbcTemplate jdbc;

    private LocalDate today;
    private Household householdA;
    private Session ownerA;
    private Session memberA;
    private Session ownerB;
    /** A's resource IDs by kind; also the strings that must never reach B. */
    private final Map<String, String> idsOfA = new LinkedHashMap<>();
    private String secretIngredientName;

    @BeforeEach
    void createTwoHouseholds() throws Exception {
        today = LocalDate.of(2026, 12, 10); // the fixed clock's date in Asia/Kolkata
        householdA = api.ownerWithHousehold("Asha", "Rao family");
        ownerA = householdA.owner();
        memberA = api.memberOf(householdA, "Ravi");
        ownerB = api.ownerWithHousehold("Omar", "Khan family").owner();
        createEveryResourceKindInA();
    }

    @Test
    void everyEndpointWithAnIdIsCoveredByThisSweep() throws Exception {
        Set<String> inSpec = new TreeSet<>();
        forEachOperation((method, path, operation) -> {
            boolean hasPathId = false;
            for (JsonNode parameter : operation.path("parameters")) {
                hasPathId |= parameter.path("in").asText().equals("path");
            }
            if (hasPathId) {
                inSpec.add(method + " " + path);
            }
        });

        assertThat(inSpec).as("Endpoints with an ID that this sweep does not call yet: add them to calls()")
                .isSubsetOf(calls().keySet());
        assertThat(calls().keySet()).as("Calls for endpoints that no longer exist").isSubsetOf(inSpec);
    }

    @Test
    void anotherHouseholdGets404ForEveryResourceOfA_FR_HH_05() throws Exception {
        List<String> failures = new ArrayList<>();
        for (Map.Entry<String, Call> entry : calls().entrySet()) {
            String endpoint = entry.getKey();
            Call call = entry.getValue();
            String path = endpoint.substring(endpoint.indexOf(' ') + 1)
                    .replace("{id}", idsOfA.get(call.resource()))
                    .replace("{userId}", idsOfA.get(call.resource()));
            MockHttpServletResponse response = mvc.perform(build(endpoint, path, call, ownerB))
                    .andReturn().getResponse();
            int expected = call.isCallerScoped() ? statusForUnknownId(endpoint, call) : 404;
            if (response.getStatus() != expected) {
                failures.add(endpoint + " -> " + response.getStatus() + " (expected " + expected + ") "
                        + summary(response));
            }
        }
        assertThat(failures).as("A user from household B reached household A's data").isEmpty();
    }

    @Test
    void noListEverShowsAnotherHouseholdsData_FR_HH_05() throws Exception {
        List<String> failures = new ArrayList<>();
        List<String> listPaths = new ArrayList<>();
        forEachOperation((method, path, operation) -> {
            if (method.equals("GET") && !path.contains("{")) {
                listPaths.add(path);
            }
        });
        for (String path : listPaths) {
            MockHttpServletRequestBuilder builder = get(path).with(ownerB.auth());
            requiredQuery(path).forEach(builder::param);
            String body = mvc.perform(builder).andReturn().getResponse().getContentAsString();
            idsOfA.forEach((kind, id) -> {
                if (body.contains(id)) {
                    failures.add("GET " + path + " shows A's " + kind);
                }
            });
            if (body.contains(secretIngredientName)) {
                failures.add("GET " + path + " shows A's custom ingredient");
            }
        }
        assertThat(listPaths).hasSizeGreaterThan(20);
        assertThat(failures).isEmpty();
    }

    @Test
    void ownerOnlyEndpointsRejectMembers_API_4_3() throws Exception {
        Map<String, Object> ownerOnly = new LinkedHashMap<>();
        ownerOnly.put("PATCH /api/v1/household", Map.of("name", "Mine", "version", 0));
        ownerOnly.put("POST /api/v1/household/invite-code/regenerate", null);
        ownerOnly.put("DELETE /api/v1/household/members/" + ownerA.userId(), null);
        ownerOnly.put("POST /api/v1/household/transfer-ownership", Map.of("userId", memberA.userId().toString()));
        ownerOnly.put("DELETE /api/v1/household", Map.of("confirmName", "Rao family"));
        ownerOnly.put("PUT /api/v1/household/pantry-staples", Map.of("ingredientIds", List.of()));
        ownerOnly.put("GET /api/v1/household/rules", null);
        ownerOnly.put("PUT /api/v1/household/rules", Map.of("rules", List.of()));

        Set<String> inSpec = new TreeSet<>();
        forEachOperation((method, path, operation) -> inSpec.add(method + " " + path));
        List<String> failures = new ArrayList<>();
        for (Map.Entry<String, Object> entry : ownerOnly.entrySet()) {
            String[] parts = entry.getKey().split(" ", 2);
            String template = parts[0] + " " + parts[1].replace(ownerA.userId().toString(), "{userId}");
            if (!inSpec.contains(template)) {
                // Not implemented yet (a missing endpoint is not a permission bug); it is checked once it exists
                continue;
            }
            MockHttpServletRequestBuilder builder = request(HttpMethod.valueOf(parts[0]), parts[1]).with(memberA.auth());
            if (entry.getValue() != null) {
                builder.contentType(MediaType.APPLICATION_JSON).content(api.json(entry.getValue()));
            }
            MockHttpServletResponse response = mvc.perform(builder).andReturn().getResponse();
            if (response.getStatus() != 403 || !response.getContentAsString().contains("OWNER_ONLY")) {
                failures.add(entry.getKey() + " -> " + response.getStatus() + " " + summary(response));
            }
        }
        assertThat(failures).as("Members could use Owner-only endpoints").isEmpty();
    }

    /**
     * For an endpoint that only touches the caller's own data (e.g. their own favourite marker), A's
     * ID must give exactly the same answer as an ID that does not exist, so B learns nothing.
     */
    private int statusForUnknownId(String endpoint, Call call) throws Exception {
        String path = endpoint.substring(endpoint.indexOf(' ') + 1).replace("{id}", UUID.randomUUID().toString());
        return mvc.perform(build(endpoint, path, call, ownerB)).andReturn().getResponse().getStatus();
    }

    /** One call per endpoint with an ID: which of A's resources to use and a valid body. */
    private Map<String, Call> calls() {
        Map<String, Object> schedule = Map.of("turnOn", true, "timeOfDay", "07:00", "weekdays", List.of("MON"),
                "active", true);
        Map<String, Call> calls = new LinkedHashMap<>();
        calls.put("POST /api/v1/action-batches/{id}/undo", Call.idempotent("actionBatch", null));
        calls.put("POST /api/v1/chore-occurrences/{id}/complete", Call.of("choreOccurrence", null));
        calls.put("POST /api/v1/chore-occurrences/{id}/reopen", Call.of("choreOccurrence", null));
        calls.put("POST /api/v1/chore-occurrences/{id}/reschedule",
                Call.of("choreOccurrence", Map.of("dueDate", today.toString())));
        calls.put("GET /api/v1/chores/{id}", Call.of("chore", null));
        calls.put("DELETE /api/v1/chores/{id}", Call.of("chore", null));
        calls.put("PATCH /api/v1/chores/{id}", Call.of("chore", Map.of("title", "Mine", "version", 0)));
        calls.put("DELETE /api/v1/device-schedules/{id}", Call.of("deviceSchedule", null));
        calls.put("PATCH /api/v1/device-schedules/{id}", Call.of("deviceSchedule", schedule));
        calls.put("DELETE /api/v1/devices/{id}", Call.of("device", null));
        calls.put("PATCH /api/v1/devices/{id}", Call.of("device", Map.of("name", "Mine")));
        calls.put("GET /api/v1/devices/{id}/log", Call.of("device", null));
        calls.put("GET /api/v1/devices/{id}/schedules", Call.of("device", null));
        calls.put("POST /api/v1/devices/{id}/schedules", Call.of("device", schedule));
        calls.put("POST /api/v1/devices/{id}/state", Call.of("device", Map.of("isOn", true)));
        calls.put("DELETE /api/v1/household/members/{userId}", Call.of("memberUser", null));
        calls.put("POST /api/v1/meal-plans/{id}/cancel", Call.idempotent("mealPlan", null));
        calls.put("POST /api/v1/meal-plans/{id}/cook-confirmation",
                Call.idempotent("mealPlan", Map.of("deductions", List.of())));
        calls.put("GET /api/v1/meal-plans/{id}/deduction-preview", Call.of("mealPlan", null));
        calls.put("POST /api/v1/notifications/{id}/read", Call.of("notification", null));
        calls.put("DELETE /api/v1/outfits/saved/{id}", Call.of("outfit", null));
        calls.put("POST /api/v1/pantry-batches/{id}/discard", Call.of("pantryBatch", null));
        calls.put("POST /api/v1/pantry-batches/{id}/keep", Call.of("pantryBatch", null));
        calls.put("GET /api/v1/pantry-items/{id}", Call.of("pantryItem", null));
        calls.put("DELETE /api/v1/pantry-items/{id}", Call.of("pantryItem", null));
        calls.put("PATCH /api/v1/pantry-items/{id}", Call.of("pantryItem", Map.of("lowStockThreshold", 1)));
        calls.put("POST /api/v1/pantry-items/{id}/adjust", Call.of("pantryItem", Map.of("delta", -1)));
        calls.put("GET /api/v1/pantry-items/{id}/log", Call.of("pantryItem", null));
        calls.put("GET /api/v1/recipes/{id}", Call.of("recipe", null));
        calls.put("DELETE /api/v1/recipes/{id}", Call.of("recipe", null));
        calls.put("PATCH /api/v1/recipes/{id}", Call.of("recipe", Map.of("name", "Mine", "version", 0)));
        calls.put("POST /api/v1/recipes/{id}/cook", Call.idempotent("recipe",
                Map.of("plannedDate", today.toString(), "plannedTime", "20:00", "servings", 2)));
        calls.put("PUT /api/v1/recipes/{id}/photo", Call.photo("recipe"));
        calls.put("DELETE /api/v1/recipes/{id}/photo", Call.of("recipe", null));
        calls.put("PUT /api/v1/recipes/{id}/favourite", Call.of("recipe", null));
        // Removes only the caller's own favourite marker, for any ID (idempotent DELETE, API.md §2.3)
        calls.put("DELETE /api/v1/recipes/{id}/favourite", Call.callerScoped("recipe"));
        calls.put("DELETE /api/v1/shopping-items/{id}", Call.of("shoppingItem", null));
        calls.put("PATCH /api/v1/shopping-items/{id}", Call.of("shoppingItem", Map.of("bought", true)));
        calls.put("GET /api/v1/tasks/{id}", Call.of("task", null));
        calls.put("DELETE /api/v1/tasks/{id}", Call.of("task", null));
        calls.put("PATCH /api/v1/tasks/{id}", Call.of("task", Map.of("title", "Mine", "version", 0)));
        calls.put("POST /api/v1/tasks/{id}/complete", Call.of("task", null));
        calls.put("POST /api/v1/tasks/{id}/reopen", Call.of("task", null));
        calls.put("POST /api/v1/tasks/{id}/reschedule", Call.of("task", Map.of("dueDate", today.toString())));
        calls.put("GET /api/v1/tasks/{id}/reschedule-options", Call.of("task", null));
        calls.put("DELETE /api/v1/wardrobe/items/{id}", Call.of("clothingTop", null));
        calls.put("PATCH /api/v1/wardrobe/items/{id}", Call.of("clothingTop", Map.of("name", "Mine")));
        calls.put("PUT /api/v1/wardrobe/items/{id}/photo", Call.photo("clothingTop"));
        calls.put("DELETE /api/v1/wardrobe/items/{id}/photo", Call.of("clothingTop", null));
        calls.put("GET /api/v1/wardrobe/trips/{id}", Call.of("trip", null));
        calls.put("PATCH /api/v1/wardrobe/trips/{id}", Call.of("trip", Map.of("bag", "SUITCASE")));
        calls.put("DELETE /api/v1/wardrobe/trips/{id}", Call.of("trip", null));
        return calls;
    }

    private void createEveryResourceKindInA() throws Exception {
        idsOfA.put("memberUser", memberA.userId().toString());
        idsOfA.put("task", create("/api/v1/tasks", Map.of("title", "Secret task",
                "steps", List.of(Map.of("title", "Secret step")))).get("id").asText());
        idsOfA.put("chore", create("/api/v1/chores", Map.of("title", "Secret chore",
                "recurrence", Map.of("type", "DAILY"))).get("id").asText());
        idsOfA.put("choreOccurrence", api.read(mvc.perform(get("/api/v1/chore-occurrences").with(ownerA.auth())
                .param("from", today.toString()).param("to", today.toString())).andReturn().getResponse())
                .get(0).get("id").asText());
        idsOfA.put("notification", notifications.notify(new NewNotification(householdA.id(), ownerA.userId(),
                NotificationType.LOW_STOCK, "Secret notification", null, "/kitchen/pantry",
                "LOW_STOCK:security:" + UUID.randomUUID())).orElseThrow().toString());

        secretIngredientName = "Secretspice" + UUID.randomUUID().toString().substring(0, 8);
        String ingredient = create("/api/v1/ingredients", Map.of("name", secretIngredientName,
                "canonicalUnit", "G")).get("id").asText();
        idsOfA.put("ingredient", ingredient);
        JsonNode pantryItem = create("/api/v1/pantry-items", Map.of("ingredientId", ingredient,
                "quantity", Map.of("amount", 500, "unit", "G"), "expiryDate", today.plusDays(3).toString()));
        idsOfA.put("pantryItem", pantryItem.get("id").asText());
        idsOfA.put("pantryBatch", pantryItem.at("/batches/0/id").asText());
        String recipe = create("/api/v1/recipes", Map.of("name", "Secret curry", "cuisine", "INDIAN",
                "diet", "VEGETARIAN", "mealTypes", List.of("DINNER"), "prepMinutes", 20, "difficulty", "EASY",
                "servings", 2, "steps", List.of("Cook it"),
                "ingredients", List.of(Map.of("ingredientId", ingredient, "quantity", 1000, "unit", "G",
                        "isEssential", true)))).get("id").asText();
        idsOfA.put("recipe", recipe);
        JsonNode cooked = api.read(mvc.perform(post("/api/v1/recipes/" + recipe + "/cook").with(ownerA.auth())
                        .header(IdempotentRequests.HEADER, UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(api.json(Map.of("plannedDate", today.toString(), "plannedTime", "20:00",
                                "servings", 2))))
                .andReturn().getResponse());
        idsOfA.put("mealPlan", cooked.at("/data/id").asText());
        idsOfA.put("shoppingItem", create("/api/v1/shopping-items", Map.of("customName", "Secret milk"))
                .get("id").asText());

        String top = create("/api/v1/wardrobe/items", Map.of("name", "Secret top", "category", "TOP",
                "colour", "BLACK", "occasions", List.of("CASUAL"), "seasons", List.of("ALL"))).get("id").asText();
        String bottom = create("/api/v1/wardrobe/items", Map.of("name", "Secret jeans", "category", "BOTTOM",
                "colour", "BLUE", "occasions", List.of("CASUAL"), "seasons", List.of("ALL"))).get("id").asText();
        String shoes = create("/api/v1/wardrobe/items", Map.of("name", "Secret shoes", "category", "FOOTWEAR",
                "colour", "WHITE", "occasions", List.of("CASUAL"), "seasons", List.of("ALL"))).get("id").asText();
        idsOfA.put("clothingTop", top);
        idsOfA.put("trip", create("/api/v1/wardrobe/trips", Map.of(
                "city", Map.of("name", "Pune", "latitude", 18.52, "longitude", 73.85), "startsOn", today.toString(),
                "endsOn", today.toString(), "bag", "DAYPACK", "purposes", List.of("CASUAL"))).get("id").asText());
        idsOfA.put("clothingBottom", bottom);
        idsOfA.put("clothingShoes", shoes);
        idsOfA.put("outfit", create("/api/v1/outfits/saved", Map.of("clothingItemIds", List.of(top, bottom, shoes),
                "occasion", "CASUAL")).get("id").asText());

        String device = create("/api/v1/devices", Map.of("name", "Secret lamp", "type", "LIGHT", "room", "Hall"))
                .get("id").asText();
        idsOfA.put("device", device);
        idsOfA.put("deviceSchedule", create("/api/v1/devices/" + device + "/schedules", Map.of("turnOn", true,
                "timeOfDay", "07:00", "weekdays", List.of("MON"), "active", true)).get("id").asText());

        UUID batch = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO action_batches (id, household_id, user_id, trigger, undo_expires_at, created_at)
                VALUES (?, ?, ?, 'COOK_THIS', ?, ?)""", batch, householdA.id(), ownerA.userId(),
                Timestamp.from(clock.instant().plus(Duration.ofMinutes(30))), Timestamp.from(clock.instant()));
        idsOfA.put("actionBatch", batch.toString());

        idsOfA.forEach((kind, id) -> assertThat(id).as("fixture %s", kind).isNotBlank().doesNotContain("null"));
    }

    private JsonNode create(String path, Map<String, ?> body) throws Exception {
        MockHttpServletResponse response = mvc.perform(api.asJson(post(path), ownerA, body)).andReturn().getResponse();
        assertThat(response.getStatus()).as("create %s: %s", path, response.getContentAsString()).isBetween(200, 201);
        return api.read(response);
    }

    private MockHttpServletRequestBuilder build(String endpoint, String path, Call call, Session session)
            throws Exception {
        HttpMethod method = HttpMethod.valueOf(endpoint.substring(0, endpoint.indexOf(' ')));
        MockHttpServletRequestBuilder builder = call.isPhoto()
                ? multipart(method, path).file(new MockMultipartFile("file", "photo.png", "image/png", tinyPng()))
                : request(method, path);
        builder.with(session.auth());
        if (call.body() != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(api.json(call.body()));
        }
        if (call.isIdempotent()) {
            builder.header(IdempotentRequests.HEADER, UUID.randomUUID().toString());
        }
        return builder;
    }

    /** Values for required query parameters, so list endpoints answer instead of failing validation. */
    private Map<String, String> requiredQuery(String path) {
        Map<String, String> query = new HashMap<>();
        switch (path) {
            case "/api/v1/tasks" -> query.put("date", today.toString());
            case "/api/v1/chore-occurrences", "/api/v1/meal-plans" -> {
                query.put("from", today.toString());
                query.put("to", today.plusDays(6).toString());
            }
            case "/api/v1/ingredients" -> query.put("q", secretIngredientName);
            case "/api/v1/outfits/suggestions" -> query.put("occasion", "CASUAL");
            default -> {
                // no required parameters
            }
        }
        return query;
    }

    private void forEachOperation(OperationVisitor visitor) throws Exception {
        JsonNode spec = api.read(mvc.perform(get("/api/v1/openapi.json")).andReturn().getResponse());
        spec.path("paths").fields().forEachRemaining(path ->
                path.getValue().fields().forEachRemaining(operation ->
                        visitor.visit(operation.getKey().toUpperCase(), path.getKey(), operation.getValue())));
    }

    private static String summary(MockHttpServletResponse response) throws Exception {
        String body = response.getContentAsString();
        return body.length() <= 160 ? body : body.substring(0, 160) + "…";
    }

    private static byte[] tinyPng() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "png", out);
        return out.toByteArray();
    }

    @FunctionalInterface
    private interface OperationVisitor {
        void visit(String method, String path, JsonNode operation);
    }

    /**
     * @param resource   key into {@link #idsOfA}
     * @param body       a valid JSON body, so the request reaches the ownership check
     * @param isIdempotent sends an {@code Idempotency-Key} (IK endpoints)
     * @param isPhoto    sends a real PNG as multipart
     * @param isCallerScoped touches only the caller's own data: must answer as for an unknown ID
     */
    private record Call(String resource, Object body, boolean isIdempotent, boolean isPhoto, boolean isCallerScoped) {

        static Call of(String resource, Object body) {
            return new Call(resource, body, false, false, false);
        }

        static Call idempotent(String resource, Object body) {
            return new Call(resource, body, true, false, false);
        }

        static Call photo(String resource) {
            return new Call(resource, null, false, true, false);
        }

        static Call callerScoped(String resource) {
            return new Call(resource, null, false, false, true);
        }
    }
}
