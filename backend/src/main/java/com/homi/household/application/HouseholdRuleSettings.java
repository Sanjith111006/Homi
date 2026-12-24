package com.homi.household.application;

import java.util.Set;
import java.util.UUID;

/**
 * Public interface for the intelligence module to save the household's automation rule toggles
 * (US-75, API.md §9.1). The toggles are read through {@link HouseholdDirectory.HouseholdInfo}.
 */
public interface HouseholdRuleSettings {

    /**
     * Replaces the disabled rules; every rule not listed is enabled. Runs in the caller's
     * transaction. The caller checks that the user is the Owner (API.md §8.3).
     *
     * @param disabledRuleIds {@code rule_id} names, {@code R1} … {@code R11}
     */
    void replaceDisabledRules(UUID householdId, Set<String> disabledRuleIds);
}
