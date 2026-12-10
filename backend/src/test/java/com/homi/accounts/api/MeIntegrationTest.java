package com.homi.accounts.api;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.homi.support.IntegrationTest;
import com.homi.support.TestApi;
import com.homi.support.TestApi.Session;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** API.md §8.2 (US-07). */
class MeIntegrationTest extends IntegrationTest {

    @Test
    void showsNoHouseholdBeforeOnboarding_FR_HH_01() throws Exception {
        Session user = api.signUp("Asha");

        mvc.perform(get("/api/v1/me").with(user.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.userId().toString()))
                .andExpect(jsonPath("$.name").value("Asha"))
                .andExpect(jsonPath("$.household").value(nullValue()))
                .andExpect(jsonPath("$.role").value(nullValue()))
                .andExpect(jsonPath("$.colourIndex").value(nullValue()));
    }

    @Test
    void showsTheHouseholdRoleAndColourOnceInAHousehold() throws Exception {
        TestApi.Household household = api.ownerWithHousehold("Asha", "Rao family");
        Session member = api.memberOf(household, "Ravi");

        mvc.perform(get("/api/v1/me").with(household.owner().auth()))
                .andExpect(jsonPath("$.household.id").value(household.id().toString()))
                .andExpect(jsonPath("$.household.name").value("Rao family"))
                .andExpect(jsonPath("$.household.timezone").value("Asia/Kolkata"))
                .andExpect(jsonPath("$.role").value("OWNER"))
                .andExpect(jsonPath("$.colourIndex").value(1));
        mvc.perform(get("/api/v1/me").with(member.auth()))
                .andExpect(jsonPath("$.role").value("MEMBER"))
                .andExpect(jsonPath("$.colourIndex").value(2));
    }

    @Test
    void updatesNameAndBriefingTimeAndLeavesAbsentFieldsUnchanged_US_07() throws Exception {
        Session user = api.signUp("Asha");

        mvc.perform(api.asJson(patch("/api/v1/me"), user, Map.of("briefingTime", "06:45")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.briefingTime").value("06:45"))
                .andExpect(jsonPath("$.name").value("Asha"));
        mvc.perform(api.asJson(patch("/api/v1/me"), user, Map.of("name", "  Asha Rao  ")))
                .andExpect(jsonPath("$.name").value("Asha Rao"))
                .andExpect(jsonPath("$.briefingTime").value("06:45"));
    }

    @Test
    void rejectsInvalidProfileValues() throws Exception {
        Session user = api.signUp("Asha");

        mvc.perform(api.asJson(patch("/api/v1/me"), user, Map.of("briefingTime", "7am")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("briefingTime"));
        mvc.perform(api.asJson(patch("/api/v1/me"), user, Map.of("name", "x".repeat(81))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].code").value("TOO_LONG"));
    }
}
