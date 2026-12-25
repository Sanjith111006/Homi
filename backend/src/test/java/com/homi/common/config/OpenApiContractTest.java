package com.homi.common.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.homi.support.IntegrationTest;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Guards the OpenAPI contract the frontend types are generated from (API.md §1.2, ARCHITECTURE.md
 * §5.1), and writes it to {@code target/openapi/openapi.json} for {@code openapi-typescript}.
 */
class OpenApiContractTest extends IntegrationTest {

    @Autowired
    private ObjectMapper objectMapper;

    private JsonNode spec;

    @BeforeEach
    void renderContract() throws Exception {
        String json = mvc.perform(get("/api/v1/openapi.json"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        Path out = Path.of("target", "openapi", "openapi.json");
        Files.createDirectories(out.getParent());
        Files.writeString(out, json);
        spec = objectMapper.readTree(json);
    }

    @Test
    void neverAsksTheClientForTheUserOrHousehold_AGENTS_8_2() {
        List<String> leaks = new ArrayList<>();
        forEachOperation((path, operation) -> operation.path("parameters").forEach(parameter -> {
            if (parameter.path("name").asText().equals("context")) {
                leaks.add(path);
            }
        }));
        assertThat(leaks).isEmpty();
    }

    @Test
    void everyOperationDocumentsProblemDetailsErrors_API_5_2() {
        List<String> missing = new ArrayList<>();
        forEachOperation((path, operation) -> {
            String ref = operation.at("/responses/default/content/application~1problem+json/schema/$ref").asText();
            if (!ref.endsWith("/ProblemDetails")) {
                missing.add(path);
            }
        });
        assertThat(missing).isEmpty();
        assertThat(texts(schema("ProblemDetails").path("required")))
                .contains("code", "detail", "requestId", "status");
    }

    @Test
    void responseFieldsAreRequiredAndNullableOnesSaySo_API_2_2() {
        JsonNode me = schema("Me");
        assertThat(texts(me.path("required"))).contains("id", "name", "email", "household", "role", "colourIndex");
        assertThat(me.at("/properties/household/nullable").asBoolean()).isTrue();
        assertThat(me.at("/properties/name/nullable").asBoolean()).isFalse();

        JsonNode household = schema("Household");
        assertThat(texts(household.path("required"))).contains("id", "members", "version").doesNotContain("inviteCode");
        assertThat(household.at("/properties/dietaryPreference/nullable").asBoolean()).isTrue();

        JsonNode occurrence = schema("ChoreOccurrence");
        assertThat(occurrence.at("/properties/assignee/nullable").asBoolean()).isTrue();
        assertThat(occurrence.at("/properties/isOverdue/type").asText()).isEqualTo("boolean");
    }

    @Test
    void patchRequestsCanClearNullableFields_API_2_3() {
        JsonNode updateTask = schema("UpdateTaskRequest");
        assertThat(texts(updateTask.path("required"))).containsExactly("version");
        assertThat(updateTask.at("/properties/dueTime/nullable").asBoolean()).isTrue();
        assertThat(updateTask.at("/properties/title/nullable").asBoolean()).isFalse();
    }

    @Test
    void schemasUseTheApiMdNames_AGENTS_3_2() {
        assertThat(spec.at("/components/schemas").fieldNames()).toIterable()
                .contains("Me", "Household", "HouseholdMember", "Task", "TaskStep", "Recurrence", "Chore",
                        "ChoreOccurrence", "Notification", "UserRef", "LinkedChange", "Ingredient", "PantryItem",
                        "PantryBatch", "PantryLogEntry", "RecipeCard", "Recipe", "MealPlan", "DeductionPreview",
                        "ShoppingItem")
                .doesNotContain("MeResponse", "TaskResponse", "Member", "Step", "Slot", "RecurrenceDto", "PantryItemResponse",
                        "RecipeResponse", "RecipeCardResponse", "MealPlanResponse", "ShoppingItemResponse");
    }

    @Test
    void documentsTheRealStatusCodesOfAuthAndPush_API_8_1() {
        assertThat(spec.at("/paths/~1api~1v1~1auth~1signup/post/responses/201").isMissingNode()).isFalse();
        assertThat(spec.at("/paths/~1api~1v1~1auth~1refresh/post/responses/200/content/*~1*/schema/$ref").asText())
                .endsWith("/TokenResponse");
        assertThat(spec.at("/paths/~1api~1v1~1auth~1logout/post/responses/204").isMissingNode()).isFalse();
        assertThat(spec.at("/paths/~1api~1v1~1push-subscriptions/post/responses/201").isMissingNode()).isFalse();
    }

    @Test
    void kitchenSchemasSayWhatIsRequiredAndNullable_API_7_5_7_6() {
        JsonNode item = schema("PantryItem");
        assertThat(texts(item.path("required"))).contains("id", "totalQuantity", "storageLocation", "updatedBy");
        assertThat(item.at("/properties/storageLocation/nullable").asBoolean()).isTrue();
        assertThat(item.at("/properties/totalQuantity/nullable").asBoolean()).isFalse();
        assertThat(schema("MealPlan").at("/properties/cookingTaskId/nullable").asBoolean()).isTrue();
        assertThat(schema("RecipeCard").at("/properties/imageUrl/nullable").asBoolean()).isTrue();
        assertThat(schema("RecipeCard").at("/properties/servings").isMissingNode()).isTrue();
        assertThat(texts(schema("CompletedItemRequest").path("required"))).containsExactly("shoppingItemId");
        assertThat(texts(schema("UpdateRecipeRequest").path("required"))).containsExactly("version");
        assertThat(schema("UpdateRecipeRequest").at("/properties/description/nullable").asBoolean()).isTrue();
    }

    @Test
    void idempotentKitchenActionsHaveTypedResponses_API_8_7() {
        assertThat(responseSchema("/recipes/{id}/cook", "201")).endsWith("/ActionResultMealPlan");
        assertThat(responseSchema("/meal-plans/{id}/cancel", "200")).endsWith("/ActionResultMealPlan");
        assertThat(responseSchema("/meal-plans/{id}/cook-confirmation", "200")).endsWith("/ActionResultMealPlan");
        assertThat(responseSchema("/shopping/complete", "200")).endsWith("/ActionResultListPantryItem");
    }

    @Test
    void recipePhotoUploadHasATypedResponse_API_8_7() {
        assertThat(spec.path("paths").path("/api/v1/recipes/{id}/photo").at("/put/responses/200/content/*~1*/schema/$ref")
                .asText()).endsWith("/RecipePhotoResponse");
        JsonNode response = schema("RecipePhotoResponse");
        assertThat(texts(response.path("required"))).contains("id", "imageUrl", "version", "warnings");
        assertThat(response.at("/properties/createdBy/nullable").asBoolean()).isTrue();
    }

    @Test
    void everySuccessResponseWithABodyIsTyped_ARCH_5_1() {
        List<String> untyped = new ArrayList<>();
        forEachOperation((path, operation) -> operation.path("responses").fields().forEachRemaining(response -> {
            if (response.getKey().equals("200") && response.getValue().path("content").isEmpty()) {
                untyped.add(path);
            }
        }));
        assertThat(untyped).isEmpty();
    }

    private String responseSchema(String path, String status) {
        return spec.path("paths").path("/api/v1" + path).path("post").path("responses").path(status)
                .path("content").path("*/*").path("schema").path("$ref").asText();
    }

    private JsonNode schema(String name) {
        JsonNode schema = spec.at("/components/schemas/" + name);
        assertThat(schema.isMissingNode()).as("schema %s", name).isFalse();
        return schema;
    }

    private void forEachOperation(OperationVisitor visitor) {
        spec.path("paths").fields().forEachRemaining(path ->
                path.getValue().fields().forEachRemaining(operation ->
                        visitor.visit(operation.getKey().toUpperCase() + " " + path.getKey(), operation.getValue())));
    }

    private static List<String> texts(JsonNode array) {
        List<String> values = new ArrayList<>();
        array.forEach(value -> values.add(value.asText()));
        return values;
    }

    @FunctionalInterface
    private interface OperationVisitor {
        void visit(String path, JsonNode operation);
    }
}
