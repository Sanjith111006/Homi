package com.homi.household.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import com.homi.support.IntegrationTest;
import com.homi.support.TestApi.Household;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

/** Saving rule toggles for the intelligence module (US-75, API.md §9.1). */
class HouseholdRuleSettingsIntegrationTest extends IntegrationTest {

    @Autowired
    private HouseholdRuleSettings ruleSettings;

    @Autowired
    private HouseholdDirectory directory;

    @Test
    void replacesTheTogglesWithoutMakingAnOpenSettingsFormStale() throws Exception {
        Household household = api.ownerWithHousehold("Asha", "Rao family");
        Household other = api.ownerWithHousehold("Omar", "Khan family");

        ruleSettings.replaceDisabledRules(household.id(), Set.of("R7", "R1"));
        assertThat(disabled(household)).containsExactlyInAnyOrder("R1", "R7");
        ruleSettings.replaceDisabledRules(household.id(), Set.of("R2"));
        assertThat(disabled(household)).containsExactly("R2");
        assertThat(disabled(other)).isEmpty();
        mvc.perform(get("/api/v1/household").with(household.owner().auth())).andExpect(jsonPath("$.version").value(0));

        ruleSettings.replaceDisabledRules(household.id(), Set.of());
        assertThat(disabled(household)).isEmpty();
    }

    @Test
    void theDatabaseRejectsUnknownRules() throws Exception {
        Household household = api.ownerWithHousehold("Asha", "Rao family");

        assertThatThrownBy(() -> ruleSettings.replaceDisabledRules(household.id(), Set.of("R99")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private List<String> disabled(Household household) {
        return directory.findHousehold(household.id()).orElseThrow().disabledRules();
    }
}
