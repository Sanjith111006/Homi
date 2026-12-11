package com.homi.kitchen;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import com.homi.support.IntegrationTest;
import com.homi.support.TestApi.Household;
import com.homi.support.TestApi.Session;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * API.md §8.6–8.8 through HTTP: request validation, response shapes, status codes and the
 * Idempotency-Key endpoints. The service rules themselves are covered by the service tests.
 * Today is 10 December 2026 in the default Asia/Kolkata timezone.
 */
class KitchenApiIntegrationTest extends IntegrationTest {

    private Household household;
    private Session owner;
    private Session ravi;
    private String grain;
    private String greens;

    @BeforeEach
    void createHousehold() throws Exception {
        household = api.ownerWithHousehold("Asha", "Rao family");
        owner = household.owner();
        ravi = api.memberOf(household, "Ravi");
        grain = createIngredient("Zz grain " + UUID.randomUUID().toString().substring(0, 8), "G");
        greens = createIngredient("Zz greens " + UUID.randomUUID().toString().substring(0, 8), "G");
    }

    @Test
    void customIngredientsAreSearchableAndDuplicatesNameTheExistingOne() throws Exception {
        mvc.perform(get("/api/v1/ingredients").param("q", "zz grain").param("limit", "10").with(ravi.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(grain))
                .andExpect(jsonPath("$[0].isCustom").value(true))
                .andExpect(jsonPath("$[0].aliases", hasSize(0)));
        String existingName = read(mvc.perform(get("/api/v1/ingredients").param("q", "zz grain")
                .with(ravi.auth()))).get(0).get("name").asText();
        mvc.perform(api.asJson(post("/api/v1/ingredients"), ravi,
                        Map.of("name", existingName.toUpperCase(), "canonicalUnit", "G")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE"));
        mvc.perform(get("/api/v1/ingredients").param("q", "").with(ravi.auth()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void addingStockCreatesThenMergesAndAdjustingClampsWithAWarning() throws Exception {
        String itemId = read(addStock(Map.of("ingredientId", grain, "quantity", qty("1000", "G"),
                "expiryDate", "2026-12-20", "storageLocation", "SHELF"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.unit").value("G"))
                .andExpect(jsonPath("$.totalQuantity").value(1000))
                .andExpect(jsonPath("$.nearestExpiryDate").value("2026-12-20"))
                .andExpect(jsonPath("$.updatedBy.name").value("Asha"))).get("id").asText();

        addStock(Map.of("ingredientId", grain, "quantity", qty("0.5", "KG"), "expiryDate", "2026-12-20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(itemId))
                .andExpect(jsonPath("$.batches", hasSize(1)))
                .andExpect(jsonPath("$.totalQuantity").value(1500));
        addStock(Map.of("ingredientId", grain, "quantity", qty("2", "PCS")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("UNIT_INCOMPATIBLE"));
        addStock(Map.of("ingredientId", grain, "quantity", qty("0", "G")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        mvc.perform(api.asJson(patch("/api/v1/pantry-items/" + itemId), ravi, Map.of("lowStockThreshold", 200)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lowStockThreshold").value(200))
                .andExpect(jsonPath("$.storageLocation").value("SHELF"))
                .andExpect(jsonPath("$.updatedBy.name").value("Ravi"));
        Map<String, Object> clearLocation = new HashMap<>();
        clearLocation.put("storageLocation", null);
        mvc.perform(api.asJson(patch("/api/v1/pantry-items/" + itemId), ravi, clearLocation))
                .andExpect(jsonPath("$.storageLocation").doesNotExist());

        mvc.perform(api.asJson(post("/api/v1/pantry-items/" + itemId + "/adjust"), ravi, Map.of("delta", -2000)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalQuantity").value(0))
                .andExpect(jsonPath("$.data.status", hasItem("OUT_OF_STOCK")))
                .andExpect(jsonPath("$.linkedChanges").doesNotExist())
                .andExpect(jsonPath("$.warnings[0].code").value("UNIT_NEEDS_CHECK"));
        mvc.perform(api.asJson(post("/api/v1/pantry-items/" + itemId + "/adjust"), ravi,
                        Map.of("delta", 5, "setToZero", true)))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/v1/pantry-items/" + itemId + "/log").param("size", "2").with(owner.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.items[0].changeAmount").value(-1500))
                .andExpect(jsonPath("$.items[0].user.name").value("Ravi"))
                .andExpect(jsonPath("$.totalItems").value(3));
        mvc.perform(get("/api/v1/pantry-items").param("status", "OUT_OF_STOCK").with(owner.auth()))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].id").value(itemId));
        mvc.perform(get("/api/v1/pantry-items").param("sort", "oldest").with(owner.auth()))
                .andExpect(status().isBadRequest());

        mvc.perform(delete("/api/v1/pantry-items/" + itemId).with(ravi.auth())).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/pantry-items/" + itemId).with(ravi.auth())).andExpect(status().isNotFound());
    }

    @Test
    void anotherHouseholdCannotSeeThePantry() throws Exception {
        String itemId = read(addStock(Map.of("ingredientId", grain, "quantity", qty("100", "G")))).get("id").asText();
        Session outsider = api.ownerWithHousehold("Omar", "Khan family").owner();

        mvc.perform(get("/api/v1/pantry-items/" + itemId).with(outsider.auth())).andExpect(status().isNotFound());
        mvc.perform(api.asJson(post("/api/v1/pantry-items/" + itemId + "/adjust"), outsider, Map.of("delta", -1)))
                .andExpect(status().isNotFound());
        Session homeless = api.signUp("Nina");
        mvc.perform(get("/api/v1/pantry-items").with(homeless.auth()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("HOUSEHOLD_REQUIRED"));
    }

    @Test
    void customRecipesCanBeReadEditedAndCooked() throws Exception {
        addStock(Map.of("ingredientId", grain, "quantity", qty("300", "G")));
        JsonNode recipe = read(mvc.perform(api.asJson(post("/api/v1/recipes"), ravi, recipe("Zz grain bowl")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isCustom").value(true))
                .andExpect(jsonPath("$.createdBy.name").value("Ravi"))
                .andExpect(jsonPath("$.canEdit").value(true))
                .andExpect(jsonPath("$.ingredients", hasSize(2))));
        String id = recipe.get("id").asText();

        mvc.perform(get("/api/v1/recipes/" + id).param("servings", "4").with(owner.auth()))
                .andExpect(jsonPath("$.servings").value(2))
                .andExpect(jsonPath("$.ingredients[?(@.ingredient.id == '" + grain + "')].quantity", hasItem(200.0)))
                .andExpect(jsonPath("$.availability[?(@.ingredient.id == '" + grain + "')].needed.amount", hasItem(400.0)))
                .andExpect(jsonPath("$.availability[?(@.ingredient.id == '" + grain + "')].have.amount", hasItem(300.0)))
                .andExpect(jsonPath("$.availability[?(@.ingredient.id == '" + grain + "')].state", hasItem("NOT_ENOUGH")))
                .andExpect(jsonPath("$.canEdit").value(true));
        mvc.perform(get("/api/v1/recipes").param("q", "zz grain bowl").param("showAll", "true")
                        .with(owner.auth()))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].matchScore").value(50));

        mvc.perform(api.asJson(patch("/api/v1/recipes/" + id), owner,
                        Map.of("version", recipe.get("version").asInt(), "name", "Zz grain bowl, big")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Zz grain bowl, big"))
                .andExpect(jsonPath("$.ingredients", hasSize(2)));
        mvc.perform(api.asJson(patch("/api/v1/recipes/" + id), owner,
                        Map.of("version", recipe.get("version").asInt(), "name", "Stale")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STALE_VERSION"));
        mvc.perform(api.asJson(patch("/api/v1/recipes/" + id), owner, Map.of("name", "No version")))
                .andExpect(status().isBadRequest());

        Map<String, Object> cook = Map.of("plannedDate", "2026-12-11", "plannedTime", "20:00", "servings", 2);
        mvc.perform(api.asJson(post("/api/v1/recipes/" + id + "/cook"), ravi, cook))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REQUIRED"));
        String key = UUID.randomUUID().toString();
        String planId = read(mvc.perform(withKey(api.asJson(post("/api/v1/recipes/" + id + "/cook"), ravi, cook), key))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PLANNED"))
                .andExpect(jsonPath("$.data.recipeName").value("Zz grain bowl, big"))
                .andExpect(jsonPath("$.data.createdBy.name").value("Ravi"))).at("/data/id").asText();
        mvc.perform(withKey(api.asJson(post("/api/v1/recipes/" + id + "/cook"), ravi, cook), key))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(planId));
        mvc.perform(get("/api/v1/meal-plans").param("from", "2026-12-10").param("to", "2026-12-23")
                        .with(owner.auth()))
                .andExpect(jsonPath("$", hasSize(1)));

        mvc.perform(get("/api/v1/meal-plans/" + planId + "/deduction-preview").with(owner.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lines", hasSize(2)))
                .andExpect(jsonPath("$.lines[?(@.ingredient.id == '" + grain + "')].deduct.amount", hasItem(200.0)))
                .andExpect(jsonPath("$.lines[?(@.ingredient.id == '" + grain + "')].currentlyHave.amount", hasItem(300.0)))
                .andExpect(jsonPath("$.lines[?(@.ingredient.id == '" + grain + "')].remainingAfter.amount", hasItem(100.0)))
                .andExpect(jsonPath("$.lines[?(@.ingredient.id == '" + greens + "')].currentlyHave", hasItem(nullValue())));
        Map<String, Object> confirm = Map.of("deductions",
                List.of(Map.of("ingredientId", grain, "quantity", qty("200", "G"))));
        mvc.perform(withKey(api.asJson(post("/api/v1/meal-plans/" + planId + "/cook-confirmation"), owner, confirm),
                        UUID.randomUUID().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COOKED"));
        mvc.perform(withKey(api.asJson(post("/api/v1/meal-plans/" + planId + "/cancel"), owner, Map.of()),
                        UUID.randomUUID().toString()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATE"));
    }

    @Test
    void deletingARecipeWithPlannedMealsAsksFirstAndFavouritesArePersonal() throws Exception {
        String id = read(mvc.perform(api.asJson(post("/api/v1/recipes"), ravi, recipe("Zz greens soup"))))
                .get("id").asText();
        mvc.perform(post("/api/v1/recipes/" + id + "/cook").with(ravi.auth())
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType("application/json")
                        .content(api.json(Map.of("plannedDate", "2026-12-10", "plannedTime", "13:00", "servings", 2))))
                .andExpect(status().isCreated());
        mvc.perform(put("/api/v1/recipes/" + id + "/favourite", ravi)).andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/recipes/" + id).with(ravi.auth())).andExpect(jsonPath("$.isFavourite").value(true));
        mvc.perform(get("/api/v1/recipes/" + id).with(owner.auth())).andExpect(jsonPath("$.isFavourite").value(false));
        mvc.perform(delete("/api/v1/recipes/" + id).with(owner.auth()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IN_USE"));
        mvc.perform(delete("/api/v1/recipes/" + id).param("cancelPlannedMeals", "true").with(owner.auth()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/meal-plans").param("from", "2026-12-10").param("to", "2026-12-10")
                        .param("status", "CANCELLED").with(owner.auth()))
                .andExpect(jsonPath("$[0].recipeName").value("Zz greens soup"))
                .andExpect(jsonPath("$[0].recipeId").doesNotExist());
    }

    @Test
    void shoppingListMergesTicksCompletesAndExports() throws Exception {
        mvc.perform(api.asJson(post("/api/v1/shopping-items"), ravi,
                        Map.of("ingredientId", greens, "quantity", qty("200", "G"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quantity.amount").value(200))
                .andExpect(jsonPath("$.sources[0].source").value("MANUAL"))
                .andExpect(jsonPath("$.addedBy.name").value("Ravi"))
                .andExpect(jsonPath("$.createdAt").exists());
        String greensLine = read(mvc.perform(api.asJson(post("/api/v1/shopping-items"), owner,
                        Map.of("ingredientId", greens, "quantity", qty("1", "KG"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity.amount").value(1200))).get("id").asText();
        String soapLine = read(mvc.perform(api.asJson(post("/api/v1/shopping-items"), owner,
                        Map.of("customName", "Dish soap")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.category").value("OTHER"))).get("id").asText();
        mvc.perform(api.asJson(post("/api/v1/shopping-items"), owner, Map.of()))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/v1/shopping/export").with(owner.auth()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/plain"))
                .andExpect(content().string(containsString("- Dish soap")));

        mvc.perform(api.asJson(patch("/api/v1/shopping-items/" + greensLine), ravi, Map.of("bought", true)))
                .andExpect(jsonPath("$.bought").value(true));
        mvc.perform(api.asJson(patch("/api/v1/shopping-items/" + soapLine), ravi, Map.of("bought", true)));
        Map<String, Object> done = Map.of("items", List.of(
                Map.of("shoppingItemId", greensLine, "quantity", qty("1.2", "KG"), "expiryDate", "2026-12-14"),
                Map.of("shoppingItemId", soapLine)));
        mvc.perform(withKey(api.asJson(post("/api/v1/shopping/complete"), ravi, done), UUID.randomUUID().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());
        mvc.perform(get("/api/v1/shopping-items").with(owner.auth())).andExpect(jsonPath("$", hasSize(0)));
    }

    private String createIngredient(String name, String unit) throws Exception {
        return read(mvc.perform(api.asJson(post("/api/v1/ingredients"), owner,
                        Map.of("name", name, "category", "GRAINS_PULSES", "canonicalUnit", unit, "defaultThreshold", 100)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isCustom").value(true))).get("id").asText();
    }

    private Map<String, Object> recipe(String name) {
        return Map.of("name", name, "cuisine", "INDIAN", "diet", "VEGETARIAN", "mealTypes", List.of("DINNER"),
                "prepMinutes", 20, "difficulty", "EASY", "servings", 2, "steps", List.of("Cook it."),
                "ingredients", List.of(
                        Map.of("ingredientId", grain, "quantity", 200, "unit", "G", "isEssential", true),
                        Map.of("ingredientId", greens, "quantity", 100, "unit", "G", "isEssential", false)));
    }

    private ResultActions addStock(Map<String, Object> body) throws Exception {
        return mvc.perform(api.asJson(post("/api/v1/pantry-items"), owner, body));
    }

    private static Map<String, Object> qty(String amount, String unit) {
        return Map.of("amount", new java.math.BigDecimal(amount), "unit", unit);
    }

    private static MockHttpServletRequestBuilder withKey(MockHttpServletRequestBuilder builder, String key) {
        return builder.header("Idempotency-Key", key);
    }

    private static MockHttpServletRequestBuilder put(String path, Session session) {
        return org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(path).with(session.auth());
    }

    private JsonNode read(ResultActions result) throws Exception {
        return api.read(result.andReturn().getResponse());
    }
}
