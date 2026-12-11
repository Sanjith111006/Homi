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
    record ChoreResponse(UUID id, String title, ChoreCategory category, RecurrenceDto recurrence, LocalDate startDate,
                         @JsonFormat(pattern = "HH:mm") LocalTime dueTime, UserRef assignee, UserRef createdBy,
                         boolean active, boolean canDelete, int version) {

        static ChoreResponse from(ChoreView view) {
            return new ChoreResponse(view.id(), view.title(), view.category(), RecurrenceDto.from(view.recurrence()),
                    view.startDate(), view.dueTime(), view.assignee(), view.createdBy(), view.active(),
                    view.canDelete(), view.version());
        }
    }

    /** API.md §7.4 {@code ChoreOccurrence}. */
    record OccurrenceResponse(UUID id, UUID choreId, String title, ChoreCategory category, LocalDate dueDate,
                              @JsonFormat(pattern = "HH:mm") LocalTime dueTime, LocalDate scheduledDate,
                              UserRef assignee, OccurrenceStatus status, @JsonProperty("isOverdue") boolean isOverdue,
                              UserRef completedBy, Instant completedAt, boolean canComplete) {

        static OccurrenceResponse from(OccurrenceView view) {
            return new OccurrenceResponse(view.id(), view.choreId(), view.title(), view.category(), view.dueDate(),
                    view.dueTime(), view.scheduledDate(), view.assignee(), view.status(), view.isOverdue(),
                    view.completedBy(), view.completedAt(), view.canComplete());
        }
    }

    /** API.md §8.5 history response. */
    record HistoryResponse(List<SummaryLine> summary, PageResponse<OccurrenceResponse> occurrences) {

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
