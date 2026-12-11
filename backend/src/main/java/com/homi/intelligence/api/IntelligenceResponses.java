package com.homi.intelligence.api;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.homi.intelligence.application.BriefingService;
import com.homi.intelligence.application.BriefingService.Briefing;
import com.homi.intelligence.domain.WhatsNextPlanner;
import com.homi.recipes.application.RecipeViews.RecipeCard;
import com.homi.wardrobe.application.WardrobeViews.OutfitSuggestionView;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/** Response bodies of API.md §8.11 (schemas in §7.7). Local times are {@code HH:mm} (API.md §2.2). */
final class IntelligenceResponses {

    private IntelligenceResponses() {
    }

    /** API.md §7.7 {@code WhatsNextItem}. */
    record WhatsNextItemResponse(int rank, String kind, String title, String reason, String reasonSeverity,
                                 UUID targetId, String targetPath, String quickAction) {

        static WhatsNextItemResponse from(WhatsNextPlanner.Item item) {
            return new WhatsNextItemResponse(item.rank(), item.kind().name(), item.title(), item.reason(),
                    item.reasonSeverity().name(), item.targetId(), item.targetPath(), item.quickAction().name());
        }
    }

    /** API.md §7.7 {@code Briefing}. {@code mealSuggestion} is a {@code RecipeCard}, {@code outfitSuggestion} an {@code OutfitSuggestion}. */
    record BriefingResponse(LocalDate date, Instant generatedAt, SectionResponse tasksToday,
                            SectionResponse choresToday, List<BriefingService.ExpiringItem> expiringSoon,
                            int lowStockCount, RecipeCard mealSuggestion, OutfitSuggestionView outfitSuggestion,
                            List<MissedChoreResponse> missedYesterday) {

        static BriefingResponse from(Briefing briefing) {
            return new BriefingResponse(briefing.date(), briefing.generatedAt(),
                    SectionResponse.from(briefing.tasksToday()), SectionResponse.from(briefing.choresToday()),
                    briefing.expiringSoon(), briefing.lowStockCount(), briefing.mealSuggestion(),
                    briefing.outfitSuggestion(),
                    briefing.missedYesterday().stream().map(MissedChoreResponse::from).toList());
        }
    }

    record SectionResponse(int count, List<SectionItemResponse> items) {

        static SectionResponse from(BriefingService.Section section) {
            return new SectionResponse(section.count(), section.items().stream()
                    .map(item -> new SectionItemResponse(item.id(), item.title(), item.dueTime()))
                    .toList());
        }
    }

    record SectionItemResponse(UUID id, String title, @JsonFormat(pattern = "HH:mm") LocalTime dueTime) {
    }

    record MissedChoreResponse(UUID id, UUID choreId, String title, LocalDate dueDate,
                               @JsonFormat(pattern = "HH:mm") LocalTime dueTime, String status) {

        static MissedChoreResponse from(BriefingService.MissedChore chore) {
            return new MissedChoreResponse(chore.id(), chore.choreId(), chore.title(), chore.dueDate(),
                    chore.dueTime(), chore.status());
        }
    }

    /** {@code POST /action-batches/{id}/undo}. */
    record UndoResponse(List<String> undoneChanges) {
    }

    /** API.md §7.7 {@code RuleSetting}. */
    record RuleSettingResponse(String ruleId, String name, String description, boolean enabled) {
    }
}
