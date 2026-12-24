package com.homi.intelligence.application;

import com.homi.common.error.NotFoundException;
import com.homi.common.error.ValidationException;
import com.homi.common.security.HouseholdContext;
import com.homi.household.application.HouseholdDirectory;
import com.homi.household.application.HouseholdRuleSettings;
import com.homi.intelligence.domain.RuleId;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** {@code GET} and {@code PUT /household/rules} (API.md §8.3, US-75): the rule toggles, Owner only. */
@Service
public class RuleSettingsService {

    private final HouseholdDirectory directory;
    private final HouseholdRuleSettings settings;

    RuleSettingsService(HouseholdDirectory directory, HouseholdRuleSettings settings) {
        this.directory = directory;
        this.settings = settings;
    }

    public List<RuleSetting> list(HouseholdContext context) {
        UUID householdId = context.requireOwnerHouseholdId();
        return toSettings(disabledRules(householdId));
    }

    /**
     * Saves the given toggles. API.md §8.3 sends all 11 rules; a rule that is left out keeps its
     * current value (the settings screen sends only the switch that changed), so it is never
     * switched back on by accident. Rules check their toggle on every run, so the change applies
     * from the next event.
     */
    @Transactional
    public List<RuleSetting> replace(HouseholdContext context, List<Toggle> toggles) {
        // Before any validation: a Member always gets 403 OWNER_ONLY.
        UUID householdId = context.requireOwnerHouseholdId();
        Map<RuleId, Boolean> enabled = new EnumMap<>(RuleId.class);
        toggles.forEach(toggle -> enabled.put(toggle.ruleId(), toggle.enabled()));
        if (enabled.size() != toggles.size()) {
            throw ValidationException.ofField("rules", "INVALID_VALUE", "Send each rule only once.");
        }
        Set<String> disabled = new HashSet<>(disabledRules(householdId));
        enabled.forEach((rule, isEnabled) -> {
            if (isEnabled) {
                disabled.remove(rule.name());
            } else {
                disabled.add(rule.name());
            }
        });
        settings.replaceDisabledRules(householdId, disabled);
        return toSettings(disabled);
    }

    private List<String> disabledRules(UUID householdId) {
        return directory.findHousehold(householdId)
                .map(HouseholdDirectory.HouseholdInfo::disabledRules)
                .orElseThrow(NotFoundException::new);
    }

    private static List<RuleSetting> toSettings(Collection<String> disabled) {
        return Arrays.stream(RuleId.values())
                .map(rule -> new RuleSetting(rule.name(), rule.displayName(), rule.description(),
                        !disabled.contains(rule.name())))
                .toList();
    }

    /** One toggle to save. */
    public record Toggle(RuleId ruleId, boolean enabled) {
    }

    /** API.md §7.7 {@code RuleSetting}. */
    public record RuleSetting(String ruleId, String name, String description, boolean enabled) {
    }
}
