package com.homi.intelligence.api;

import com.homi.common.security.HouseholdContext;
import com.homi.common.web.IdempotentRequests;
import com.homi.intelligence.api.IntelligenceResponses.BriefingResponse;
import com.homi.intelligence.api.IntelligenceResponses.RuleSettingResponse;
import com.homi.intelligence.api.IntelligenceResponses.UndoResponse;
import com.homi.intelligence.api.IntelligenceResponses.WhatsNextItemResponse;
import com.homi.intelligence.application.BriefingService;
import com.homi.intelligence.application.RuleSettingsService;
import com.homi.intelligence.application.UndoService;
import com.homi.intelligence.application.WhatsNextService;
import com.homi.intelligence.domain.RuleId;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API.md §8.11 Intelligence (dashboard) and the rule toggles of §8.3. What's Next and the
 * briefing are MEMBER-level and computed per request; undo is idempotent (IK).
 */
@RestController
@RequestMapping("/api/v1")
class IntelligenceController {

    private final WhatsNextService whatsNext;
    private final BriefingService briefings;
    private final UndoService undo;
    private final RuleSettingsService ruleSettings;
    private final IdempotentRequests idempotentRequests;

    IntelligenceController(WhatsNextService whatsNext, BriefingService briefings, UndoService undo,
                           RuleSettingsService ruleSettings, IdempotentRequests idempotentRequests) {
        this.whatsNext = whatsNext;
        this.briefings = briefings;
        this.undo = undo;
        this.ruleSettings = ruleSettings;
        this.idempotentRequests = idempotentRequests;
    }

    @GetMapping("/whats-next")
    List<WhatsNextItemResponse> whatsNext(HouseholdContext context) {
        return whatsNext.whatsNext(context.requireHouseholdId(), context.userId()).stream()
                .map(WhatsNextItemResponse::from)
                .toList();
    }

    /** {@code 204} before the user's briefing time. */
    @GetMapping("/briefing/today")
    ResponseEntity<BriefingResponse> briefing(HouseholdContext context) {
        return briefings.today(context)
                .map(briefing -> ResponseEntity.ok(BriefingResponse.from(briefing)))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping("/action-batches/{id}/undo")
    ResponseEntity<?> undo(HouseholdContext context, HttpServletRequest http, @PathVariable UUID id) {
        context.requireHouseholdId();
        return idempotentRequests.execute(context, http,
                () -> ResponseEntity.ok(new UndoResponse(undo.undo(context, id))));
    }

    @GetMapping("/household/rules")
    List<RuleSettingResponse> rules(HouseholdContext context) {
        return responses(ruleSettings.list(context));
    }

    /** Saves the toggles (US-75). Owner only, which the service checks before the list itself. */
    @PutMapping("/household/rules")
    List<RuleSettingResponse> replaceRules(HouseholdContext context, @Valid @RequestBody UpdateRulesRequest request) {
        return responses(ruleSettings.replace(context, request.rules().stream()
                .map(rule -> new RuleSettingsService.Toggle(rule.ruleId(), rule.enabled()))
                .toList()));
    }

    private static List<RuleSettingResponse> responses(List<RuleSettingsService.RuleSetting> settings) {
        return settings.stream()
                .map(rule -> new RuleSettingResponse(rule.ruleId(), rule.name(), rule.description(), rule.enabled()))
                .toList();
    }

    record UpdateRulesRequest(@NotNull List<@NotNull @Valid RuleToggleRequest> rules) {
    }

    record RuleToggleRequest(@NotNull RuleId ruleId, @NotNull Boolean enabled) {
    }
}
