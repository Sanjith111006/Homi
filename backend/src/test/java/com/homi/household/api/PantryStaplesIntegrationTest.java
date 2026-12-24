package com.homi.household.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.homi.household.application.HouseholdDirectory;
import com.homi.support.IntegrationTest;
import com.homi.support.TestApi.Household;
import com.homi.support.TestApi.Session;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/** API.md §8.3 pantry staples (FR-COOK-04, FR-HH-07) and {@code HouseholdDirectory} (API.md §9.1). */
class PantryStaplesIntegrationTest extends IntegrationTest {

    /** FR-COOK-04: every new household starts with these. */
    private static final String[] DEFAULTS =
            {"Cooking oil", "Red chilli powder", "Salt", "Sugar", "Turmeric", "Water"};

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private HouseholdDirectory directory;

    private Household household;
    private Session owner;
    private UUID salt;
    private UUID ghee;

    @BeforeEach
    void createHouseholdWithIngredients() throws Exception {
        household = api.ownerWithHousehold("Asha", "Rao family");
        owner = household.owner();
        salt = customIngredient(household.id(), "Rock salt");
        ghee = customIngredient(household.id(), "Ghee");
    }

    @Test
    void theOwnerReplacesTheStaplesAndMembersCanReadThem_FR_COOK_04() throws Exception {
        Session member = api.memberOf(household, "Ravi");

        mvc.perform(get("/api/v1/household/pantry-staples").with(member.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains(DEFAULTS)));
        mvc.perform(api.asJson(put("/api/v1/household/pantry-staples"), owner,
                        Map.of("ingredientIds", List.of(salt, ghee))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains("Ghee", "Rock salt")))
                .andExpect(jsonPath("$[0].id").value(ghee.toString()))
                .andExpect(jsonPath("$[0].category").value("OTHER"))
                .andExpect(jsonPath("$[0].canonicalUnit").value("G"))
                .andExpect(jsonPath("$[0].isCustom").value(true));
        mvc.perform(get("/api/v1/household/pantry-staples").with(member.auth()))
                .andExpect(jsonPath("$[*].name", contains("Ghee", "Rock salt")));

        assertThat(directory.stapleIngredientIds(household.id())).containsExactlyInAnyOrder(salt, ghee);

        mvc.perform(api.asJson(put("/api/v1/household/pantry-staples"), owner, Map.of("ingredientIds", List.of())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
        assertThat(directory.stapleIngredientIds(household.id())).isEmpty();
    }

    @Test
    void onlyTheOwnerCanChangeStaples_API_4_3() throws Exception {
        Session member = api.memberOf(household, "Ravi");

        mvc.perform(api.asJson(put("/api/v1/household/pantry-staples"), member,
                        Map.of("ingredientIds", List.of(salt))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("OWNER_ONLY"));
    }

    @Test
    void rejectsDuplicatesUnknownForeignAndTooManyIngredients() throws Exception {
        Household other = api.ownerWithHousehold("Kiran", "Iyer family");
        UUID theirs = customIngredient(other.id(), "Their spice");
        List<UUID> fiftyOne = new ArrayList<>();
        IntStream.range(0, 51).forEach(i -> fiftyOne.add(UUID.randomUUID()));

        for (List<UUID> invalid : List.of(List.of(salt, salt), List.of(UUID.randomUUID()), List.of(theirs),
                fiftyOne)) {
            mvc.perform(api.asJson(put("/api/v1/household/pantry-staples"), owner, Map.of("ingredientIds", invalid)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors[0].field").value("ingredientIds"));
        }
        mvc.perform(api.asJson(put("/api/v1/household/pantry-staples"), owner, Map.of()))
                .andExpect(status().isBadRequest());
        assertThat(directory.stapleIngredientIds(household.id())).hasSize(DEFAULTS.length);
    }

    @Test
    void staplesAreScopedToTheHousehold_FR_HH_05() throws Exception {
        mvc.perform(api.asJson(put("/api/v1/household/pantry-staples"), owner,
                Map.of("ingredientIds", List.of(salt))));
        Session outsider = api.ownerWithHousehold("Kiran", "Iyer family").owner();

        mvc.perform(get("/api/v1/household/pantry-staples").with(outsider.auth()))
                .andExpect(jsonPath("$[*].name", contains(DEFAULTS)));
        mvc.perform(get("/api/v1/household/pantry-staples").with(api.signUp("Omar").auth()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("HOUSEHOLD_REQUIRED"));
    }

    private UUID customIngredient(UUID householdId, String name) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO ingredients (id, household_id, name, category, canonical_unit)
                VALUES (?, ?, ?, 'OTHER', 'G')""", id, householdId, name);
        return id;
    }
}
