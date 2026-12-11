package com.homi.homecare.api;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.homi.common.web.PageResponse;
import com.homi.common.web.RecurrenceDto;
import com.homi.common.web.UserRef;
import com.homi.homecare.application.ChoreHistory;
import com.homi.homecare.application.ChoreView;
import com.homi.homecare.application.OccurrenceView;
import com.homi.homecare.domain.ChoreCategory;
import com.homi.homecare.domain.OccurrenceStatus;
import jakarta.annotation.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/** Response schemas of API.md §7.4 and §8.5. */
final class ChoreResponses {

    private ChoreResponses() {
    }

    /** API.md §7.4 {@code Chore}. */
    @Schema(name = "Chore")
    record ChoreResponse(UUID id, String title, ChoreCategory category, RecurrenceDto recurrence, LocalDate startDate,
                         @Nullable @JsonFormat(pattern = "HH:mm") LocalTime dueTime, @Nullable UserRef assignee,
                         UserRef createdBy,
                         boolean active, boolean canDelete, int version) {

        static ChoreResponse from(ChoreView view) {
            return new ChoreResponse(view.id(), view.title(), view.category(), RecurrenceDto.from(view.recurrence()),
                    view.startDate(), view.dueTime(), view.assignee(), view.createdBy(), view.active(),
                    view.canDelete(), view.version());
        }
    }

    /** API.md §7.4 {@code ChoreOccurrence}. */
    @Schema(name = "ChoreOccurrence")
    record OccurrenceResponse(UUID id, UUID choreId, String title, ChoreCategory category, LocalDate dueDate,
                              @Nullable @JsonFormat(pattern = "HH:mm") LocalTime dueTime, LocalDate scheduledDate,
                              @Nullable UserRef assignee, OccurrenceStatus status,
                              @JsonProperty("isOverdue") boolean isOverdue, @Nullable UserRef completedBy,
                              @Nullable Instant completedAt, boolean canComplete) {

        static OccurrenceResponse from(OccurrenceView view) {
            return new OccurrenceResponse(view.id(), view.choreId(), view.title(), view.category(), view.dueDate(),
                    view.dueTime(), view.scheduledDate(), view.assignee(), view.status(), view.isOverdue(),
                    view.completedBy(), view.completedAt(), view.canComplete());
        }
    }

    /** API.md §8.5 history response. */
    @Schema(name = "ChoreHistory")
    record HistoryResponse(List<SummaryLine> summary, PageResponse<OccurrenceResponse> occurrences) {

        @Schema(name = "ChoreHistorySummary")
        record SummaryLine(UserRef member, long done, long missed) {
        }

        static HistoryResponse from(ChoreHistory history) {
            PageResponse<OccurrenceView> page = history.occurrences();
            return new HistoryResponse(
                    history.summary().stream()
                            .map(line -> new SummaryLine(line.member(), line.done(), line.missed()))
                            .toList(),
                    new PageResponse<>(page.items().stream().map(OccurrenceResponse::from).toList(), page.page(),
                            page.size(), page.totalItems(), page.totalPages()));
        }
    }
}
