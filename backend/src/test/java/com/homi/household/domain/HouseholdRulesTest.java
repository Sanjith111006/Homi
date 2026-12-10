package com.homi.household.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class HouseholdRulesTest {

    @Test
    void cyclesMemberColoursFromOneToTen_DESIGN_3_5() {
        assertThat(HouseholdRules.nextColour(1)).isEqualTo(2);
        assertThat(HouseholdRules.nextColour(9)).isEqualTo(10);
        assertThat(HouseholdRules.nextColour(10)).isEqualTo(1);
    }

    @Test
    void acceptsOnlyIanaRegionTimezones_FR_HH_07() {
        assertThat(HouseholdRules.isValidTimezone("Asia/Kolkata")).isTrue();
        assertThat(HouseholdRules.isValidTimezone("Europe/London")).isTrue();
        assertThat(HouseholdRules.isValidTimezone("+05:30")).isFalse();
        assertThat(HouseholdRules.isValidTimezone("Mars/Base")).isFalse();
        assertThat(HouseholdRules.isValidTimezone(null)).isFalse();
    }
}
