package com.homi.accounts.api;

import static com.homi.support.TestApi.uniqueClientIp;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.homi.support.IntegrationTest;
import com.homi.support.TestApi;
import com.homi.support.TestApi.Household;
import com.homi.support.TestApi.Session;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

/** {@code DELETE /me} (DR-03, API.md §8.2, ADR 0013). */
class AccountDeletionIntegrationTest extends IntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void aMembersAccountGoesAndSharedChoresShowAFormerMember_DR_03() throws Exception {
        Household household = api.ownerWithHousehold("Asha", "Rao family");
        Session ravi = api.memberOf(household, "Ravi");
        mvc.perform(api.asJson(post("/api/v1/tasks"), ravi, Map.of("title", "Mine"))).andExpect(status().isCreated());
        mvc.perform(api.asJson(post("/api/v1/chores"), ravi, Map.of("title", "Dishes",
                "recurrence", Map.of("type", "DAILY"), "assigneeUserId", ravi.userId().toString())))
                .andExpect(status().isCreated());

        deleteMe(ravi, TestApi.PASSWORD)
                .andExpect(status().isNoContent())
                .andExpect(header().string("Set-Cookie", containsString("Max-Age=0")));

        mvc.perform(get("/api/v1/me").with(ravi.auth())).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/login").with(uniqueClientIp()).contentType(MediaType.APPLICATION_JSON)
                .content(api.json(Map.of("email", ravi.email(), "password", TestApi.PASSWORD))))
                .andExpect(status().isUnauthorized());
        assertThat(rows("tasks", "user_id", ravi.userId())).isZero();
        assertThat(rows("refresh_tokens", "user_id", ravi.userId())).isZero();
        mvc.perform(get("/api/v1/household").with(household.owner().auth()))
                .andExpect(jsonPath("$.members", hasSize(1)));
        mvc.perform(get("/api/v1/chores").with(household.owner().auth()))
                .andExpect(jsonPath("$[0].title").value("Dishes"))
                .andExpect(jsonPath("$[0].createdBy.formerMember").value(true))
                .andExpect(jsonPath("$[0].assignee").isEmpty());
    }

    @Test
    void anOwnerWithMembersMustTransferFirst_API5() throws Exception {
        Household household = api.ownerWithHousehold("Asha", "Rao family");
        Session ravi = api.memberOf(household, "Ravi");

        deleteMe(household.owner(), TestApi.PASSWORD)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("OWNER_MUST_TRANSFER"));
        mvc.perform(get("/api/v1/me").with(household.owner().auth())).andExpect(status().isOk());

        mvc.perform(api.asJson(post("/api/v1/household/transfer-ownership"), household.owner(),
                Map.of("userId", ravi.userId().toString()))).andExpect(status().isOk());
        deleteMe(household.owner(), TestApi.PASSWORD).andExpect(status().isNoContent());
    }

    @Test
    void aSoleMembersHouseholdIsDeletedToo_API5() throws Exception {
        Household household = api.ownerWithHousehold("Asha", "Rao family");

        deleteMe(household.owner(), TestApi.PASSWORD).andExpect(status().isNoContent());

        assertThat(rows("households", "id", household.id())).isZero();
        assertThat(rows("users", "id", household.owner().userId())).isZero();
    }

    @Test
    void theRightPasswordIsNeededAndGuessingIsLimited_API_12_1() throws Exception {
        Session user = api.signUp("Omar");

        for (int i = 0; i < 5; i++) {
            deleteMe(user, "Wrong12345")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors[0].field").value("password"));
        }
        deleteMe(user, TestApi.PASSWORD).andExpect(status().isTooManyRequests());

        assertThat(rows("users", "id", user.userId())).isOne();
        mvc.perform(delete("/api/v1/me")).andExpect(status().isUnauthorized());
    }

    private ResultActions deleteMe(Session session, String password) throws Exception {
        return mvc.perform(api.asJson(delete("/api/v1/me"), session, Map.of("password", password)));
    }

    private int rows(String table, String column, UUID id) {
        return jdbc.queryForObject("SELECT count(*) FROM " + table + " WHERE " + column + " = ?", Integer.class, id);
    }
}
