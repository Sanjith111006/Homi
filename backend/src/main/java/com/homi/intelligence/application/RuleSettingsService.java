package com.homi.intelligence.application;

import com.homi.common.error.NotFoundException;
import com.homi.common.security.HouseholdContext;
import com.homi.household.application.HouseholdDirectory;
import com.homi.intelligence.domain.RuleId;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** {@code GET /household/rules} (API.md §8.3, US-75): every rule with its toggle, Owner only. */
@Service
public class RuleSettingsService {

    private final HouseholdDirectory directory;

    RuleSettingsService(HouseholdDirectory directory) {
        this.directory = directory;
    }

    public List<RuleSetting> list(HouseholdContext context) {
        UUID householdId = context.requireOwnerHouseholdId();
        List<String> disabled = directory.findHousehold(householdId)
                .map(HouseholdDirectory.HouseholdInfo::disabledRules)
                .orElseThrow(NotFoundException::new);
        return Arrays.stream(RuleId.values())
                .map(rule -> new RuleSetting(rule.name(), rule.displayName(), rule.description(),
                        !disabled.contains(rule.name())))
                .toList();
    }

    /** API.md §7.7 {@code RuleSetting}. */
    public record RuleSetting(String ruleId, String name, String description, boolean enabled) {
    }
}
