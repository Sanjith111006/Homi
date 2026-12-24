package com.homi.household.api;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.homi.support.IntegrationTest;
import com.homi.support.TestApi.Household;
import com.homi.support.TestApi.Session;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;

/** API.md §8.3 (US-03 to US-05, FR-HH-01 to FR-HH-07) and the cross-household rules of API.md §4. */
class HouseholdIntegrationTest extends IntegrationTest {

    @Test
    void creatingAHouseholdMakesTheCreatorOwnerWithAnInviteCode_US_03() throws Exception {
        Session user = api.signUp("Asha");

        mvc.perform(api.asJson(post("/api/v1/households"), user, Map.of("name", "Rao family")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Rao family"))
                .andExpect(jsonPath("$.timezone").value("Asia/Kolkata"))
                .andExpect(jsonPath("$.inviteCode").value(org.hamcrest.Matchers.matchesPattern("^[A-HJ-NP-Z2-9]{6}$")))
                .andExpect(jsonPath("$.dietaryPreference").value(nullValue()))
                .andExpect(jsonPath("$.preferredCuisines", hasSize(0)))
                .andExpect(jsonPath("$.members", hasSize(1)))
                .andExpect(jsonPath("$.members[0].role").value("OWNER"))
                .andExpect(jsonPath("$.members[0].isCurrentUser").value(true))
                .andExpect(jsonPath("$.members[0].email").doesNotExist())
                .andExpect(jsonPath("$.version").value(0));
    }

    @Test
    void aUserCanBelongToOnlyOneHousehold_A2() throws Exception {
        Household household = api.ownerWithHousehold("Asha", "Rao family");
        Household other = api.ownerWithHousehold("Ravi", "Iyer family");

        mvc.perform(api.asJson(post("/api/v1/households"), household.owner(), Map.of("name", "Second")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_IN_HOUSEHOLD"));
        mvc.perform(api.asJson(post("/api/v1/households/join"), household.owner(),
                        Map.of("inviteCode", other.inviteCode())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_IN_HOUSEHOLD"));
    }

    @Test
    void withoutAHouseholdOnlyOnboardingIsAllowed_FR_HH_01() throws Exception {
        Session user = api.signUp("Asha");

        mvc.perform(get("/api/v1/household").with(user.auth()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("HOUSEHOLD_REQUIRED"));
    }

    @Test
    void joiningWithACaseInsensitiveCodeAddsAMemberWhoCannotSeeTheCode_US_04() throws Exception {
        Household household = api.ownerWithHousehold("Asha", "Rao family");
        Session ravi = api.signUp("Ravi");

        mvc.perform(api.asJson(post("/api/v1/households/join"), ravi,
                        Map.of("inviteCode", household.inviteCode().toLowerCase())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(household.id().toString()))
                .andExpect(jsonPath("$.inviteCode").doesNotExist())
                .andExpect(jsonPath("$.members", hasSize(2)))
                .andExpect(jsonPath("$.members[1].name").value("Ravi"))
                .andExpect(jsonPath("$.members[1].role").value("MEMBER"))
                .andExpect(jsonPath("$.members[1].colourIndex").value(2))
                .andExpect(jsonPath("$.members[1].isCurrentUser").value(true));
        mvc.perform(get("/api/v1/household").with(household.owner().auth()))
                .andExpect(jsonPath("$.inviteCode").value(household.inviteCode()));
    }

    @Test
    void anUnknownCodeIsRejected_US_04() throws Exception {
        Session ravi = api.signUp("Ravi");

        mvc.perform(api.asJson(post("/api/v1/households/join"), ravi, Map.of("inviteCode", "ZZZZZ9")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("INVITE_CODE_INVALID"));
    }

    @Test
    void aHouseholdHasAtMostTenMembers_A3() throws Exception {
        Household household = api.ownerWithHousehold("Owner", "Big family");
        for (int i = 1; i < 10; i++) {
            api.memberOf(household, "Member " + i);
        }
        Session eleventh = api.signUp("Eleventh");

        mvc.perform(api.asJson(post("/api/v1/households/join"), eleventh, Map.of("inviteCode", household.inviteCode())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("HOUSEHOLD_FULL"));
    }

    @Test
    void theOwnerEditsSettingsWithOptimisticLocking_FR_HH_07() throws Exception {
        Household household = api.ownerWithHousehold("Asha", "Rao family");

        mvc.perform(api.asJson(patch("/api/v1/household"), household.owner(), Map.of(
                        "name", "Raos", "timezone", "Europe/London", "dietaryPreference", "VEGETARIAN",
                        "preferredCuisines", List.of("INDIAN", "ITALIAN"), "version", 0)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Raos"))
                .andExpect(jsonPath("$.timezone").value("Europe/London"))
                .andExpect(jsonPath("$.dietaryPreference").value("VEGETARIAN"))
                .andExpect(jsonPath("$.preferredCuisines[1]").value("ITALIAN"))
                .andExpect(jsonPath("$.version").value(1));

        // Absent fields stay unchanged (API.md §2.3)
        mvc.perform(api.asJson(patch("/api/v1/household"), household.owner(), Map.of("name", "Raos", "version", 1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dietaryPreference").value("VEGETARIAN"))
                .andExpect(jsonPath("$.timezone").value("Europe/London"));

        Map<String, Object> clearDiet = new HashMap<>();
        clearDiet.put("dietaryPreference", null);
        clearDiet.put("version", 1);
        mvc.perform(api.asJson(patch("/api/v1/household"), household.owner(), clearDiet))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dietaryPreference").value(nullValue()))
                .andExpect(jsonPath("$.name").value("Raos"));

        mvc.perform(api.asJson(patch("/api/v1/household"), household.owner(), Map.of("name", "Old", "version", 0)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STALE_VERSION"))
                .andExpect(jsonPath("$.current.name").value("Raos"))
                .andExpect(jsonPath("$.current.version").value(2));
    }

    @Test
    void rejectsInvalidSettings() throws Exception {
        Household household = api.ownerWithHousehold("Asha", "Rao family");

        mvc.perform(api.asJson(patch("/api/v1/household"), household.owner(),
                        Map.of("timezone", "Mars/Base", "version", 0)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("timezone"));
        mvc.perform(api.asJson(patch("/api/v1/household"), household.owner(),
                        Map.of("preferredCuisines", List.of("INDIAN", "INDIAN"), "version", 0)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("preferredCuisines"));
        mvc.perform(api.asJson(patch("/api/v1/household"), household.owner(),
                        Map.of("dietaryPreference", "PESCATARIAN", "version", 0)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].code").value("INVALID_VALUE"));
        mvc.perform(api.asJson(patch("/api/v1/household"), household.owner(), Map.of("name", "No version")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("version"));
    }

    @Test
    void ownerOnlyActionsAreRejectedForMembers_API_4_3() throws Exception {
        Household household = api.ownerWithHousehold("Asha", "Rao family");
        Session member = api.memberOf(household, "Ravi");

        mvc.perform(api.asJson(patch("/api/v1/household"), member, Map.of("name", "Mine", "version", 0)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("OWNER_ONLY"));
        mvc.perform(post("/api/v1/household/invite-code/regenerate").with(member.auth()))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/household/members/" + household.owner().userId()).with(member.auth()))
                .andExpect(status().isForbidden());
        mvc.perform(api.asJson(post("/api/v1/household/transfer-ownership"), member,
                        Map.of("userId", member.userId().toString())))
                .andExpect(status().isForbidden());
        mvc.perform(api.asJson(delete("/api/v1/household"), member, Map.of("confirmName", "Rao family")))
                .andExpect(status().isForbidden());
    }

    @Test
    void regeneratingTheCodeInvalidatesTheOldOne_US_05() throws Exception {
        Household household = api.ownerWithHousehold("Asha", "Rao family");

        String newCode = api.read(mvc.perform(post("/api/v1/household/invite-code/regenerate")
                        .with(household.owner().auth()))
                .andExpect(status().isOk())
                .andReturn().getResponse()).get("inviteCode").asText();

        Session ravi = api.signUp("Ravi");
        mvc.perform(api.asJson(post("/api/v1/households/join"), ravi, Map.of("inviteCode", household.inviteCode())))
                .andExpect(status().isNotFound());
        mvc.perform(api.asJson(post("/api/v1/households/join"), ravi, Map.of("inviteCode", newCode)))
                .andExpect(status().isOk());
    }

    @Test
    void aRemovedMemberLosesAccessImmediately_US_05() throws Exception {
        Household household = api.ownerWithHousehold("Asha", "Rao family");
        Session member = api.memberOf(household, "Ravi");

        mvc.perform(delete("/api/v1/household/members/" + member.userId()).with(household.owner().auth()))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/household").with(member.auth()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("HOUSEHOLD_REQUIRED"));
        mvc.perform(get("/api/v1/me").with(member.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.household").value(nullValue()));
    }

    @Test
    void theOwnerCannotRemoveThemself() throws Exception {
        Household household = api.ownerWithHousehold("Asha", "Rao family");

        mvc.perform(delete("/api/v1/household/members/" + household.owner().userId()).with(household.owner().auth()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATE"));
    }

    @Test
    void membersOfAnotherHouseholdAreNotFound_FR_HH_05() throws Exception {
        Household ours = api.ownerWithHousehold("Asha", "Rao family");
        Household theirs = api.ownerWithHousehold("Ravi", "Iyer family");
        Session theirMember = api.memberOf(theirs, "Kiran");

        mvc.perform(delete("/api/v1/household/members/" + theirMember.userId()).with(ours.owner().auth()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mvc.perform(api.asJson(post("/api/v1/household/transfer-ownership"), ours.owner(),
                        Map.of("userId", theirMember.userId().toString())))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/household").with(theirMember.auth()))
                .andExpect(jsonPath("$.id").value(theirs.id().toString()))
                .andExpect(jsonPath("$.members", hasSize(2)));
    }

    @Test
    void transferringOwnershipSwapsRoles_FR_HH_04() throws Exception {
        Household household = api.ownerWithHousehold("Asha", "Rao family");
        Session member = api.memberOf(household, "Ravi");

        mvc.perform(api.asJson(post("/api/v1/household/transfer-ownership"), household.owner(),
                        Map.of("userId", member.userId().toString())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members[0].role").value("MEMBER"))
                .andExpect(jsonPath("$.members[1].role").value("OWNER"))
                .andExpect(jsonPath("$.inviteCode").doesNotExist());

        mvc.perform(post("/api/v1/household/invite-code/regenerate").with(member.auth()))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/household/leave").with(household.owner().auth()))
                .andExpect(status().isNoContent());
    }

    @Test
    void theOwnerCannotLeaveButAMemberCan_API_4_3() throws Exception {
        Household household = api.ownerWithHousehold("Asha", "Rao family");
        Session member = api.memberOf(household, "Ravi");

        mvc.perform(post("/api/v1/household/leave").with(household.owner().auth()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("OWNER_CANNOT_LEAVE"));
        mvc.perform(post("/api/v1/household/leave").with(member.auth()))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/household").with(member.auth()))
                .andExpect(status().isForbidden());
    }

    @Test
    void deletingNeedsTheExactNameAndRemovesEveryone_FR_HH_06() throws Exception {
        Household household = api.ownerWithHousehold("Asha", "Rao family");
        Session member = api.memberOf(household, "Ravi");

        mvc.perform(api.asJson(delete("/api/v1/household"), household.owner(), Map.of("confirmName", "rao family")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFIRMATION_MISMATCH"));
        mvc.perform(api.asJson(delete("/api/v1/household"), household.owner(), Map.of("confirmName", "Rao family")))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/household").with(household.owner().auth()))
                .andExpect(jsonPath("$.code").value("HOUSEHOLD_REQUIRED"));
        mvc.perform(get("/api/v1/household").with(member.auth()))
                .andExpect(jsonPath("$.code").value("HOUSEHOLD_REQUIRED"));
    }

    @Test
    void deletingAHouseholdAlsoDeletesItsMembersClothingPhotos_API_8_3() throws Exception {
        Household household = api.ownerWithHousehold("Asha", "Rao family");
        Session member = api.memberOf(household, "Ravi");
        String item = api.read(mvc.perform(api.asJson(post("/api/v1/wardrobe/items"), member,
                Map.of("category", "TOP", "colour", "BLUE", "occasions", List.of("CASUAL"))))
                .andExpect(status().isCreated()).andReturn().getResponse()).get("id").asText();
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "png", png);
        String photoUrl = api.read(mvc.perform(multipart(HttpMethod.PUT, "/api/v1/wardrobe/items/" + item + "/photo")
                .file(new MockMultipartFile("file", "shirt.png", "image/png", png.toByteArray())).with(member.auth()))
                .andExpect(status().isOk()).andReturn().getResponse()).get("photoUrl").asText();
        mvc.perform(get(photoUrl)).andExpect(status().isOk());

        mvc.perform(api.asJson(delete("/api/v1/household"), household.owner(), Map.of("confirmName", "Rao family")))
                .andExpect(status().isNoContent());

        mvc.perform(get(photoUrl)).andExpect(status().isNotFound());
    }

    @Test
    void unknownApiPathsReturnProblemDetails() throws Exception {
        Household household = api.ownerWithHousehold("Asha", "Rao family");

        mvc.perform(get("/api/v1/does-not-exist").with(household.owner().auth()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }
}
