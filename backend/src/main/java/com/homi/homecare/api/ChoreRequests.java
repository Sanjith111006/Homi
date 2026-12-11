package com.homi.homecare.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.homi.common.web.RecurrenceDto;
import com.homi.homecare.application.ChoreChanges;
import com.homi.homecare.domain.ChoreCategory;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;

/**
 * Request bodies of API.md §8.5. Field-based (not records) so an absent field stays {@code null}
 * while JSON {@code null} becomes {@code Optional.empty()} (clear).
 */
final class ChoreRequests {

    private ChoreRequests() {
    }

    static class CreateChoreRequest {

        @JsonProperty
        @NotBlank
        @Size(max = 120)
        private String title;

        @JsonProperty
        private ChoreCategory category;

        @JsonProperty
        @NotNull
        @Valid
        private RecurrenceDto recurrence;

        @JsonProperty
        private LocalDate startDate;

        @JsonProperty
        private Optional<LocalTime> dueTime;

        @JsonProperty
        private Optional<UUID> assigneeUserId;

        @JsonProperty
        private Boolean active;

        ChoreChanges toChanges() {
            return new ChoreChanges(title, category, recurrence.toDomain(), startDate, dueTime, assigneeUserId,
                    active);
        }
    }

    static class UpdateChoreRequest {

        @JsonProperty
        @Size(min = 1, max = 120)
        private String title;

        @JsonProperty
        private ChoreCategory category;

        @JsonProperty
        @Valid
        private RecurrenceDto recurrence;

        @JsonProperty
        private LocalDate startDate;

        @JsonProperty
        private Optional<LocalTime> dueTime;

        @JsonProperty
        private Optional<UUID> assigneeUserId;

        @JsonProperty
        private Boolean active;

        @JsonProperty
        @NotNull
        private Integer version;

        ChoreChanges toChanges() {
            return new ChoreChanges(title, category, recurrence == null ? null : recurrence.toDomain(), startDate,
                    dueTime, assigneeUserId, active);
        }

        int version() {
            return version;
        }
    }

    record RescheduleOccurrenceRequest(@NotNull LocalDate dueDate) {
    }
}
