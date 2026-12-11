package com.homi.tasks.api;

import com.homi.common.web.RecurrenceDto;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.homi.tasks.application.TaskChanges;
import com.homi.tasks.domain.Priority;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Request bodies of API.md §8.4. Nullable fields are {@code Optional}: absent → {@code null}
 * (unchanged / default), JSON {@code null} → {@code Optional.empty()} (clear).
 */
final class TaskRequests {

    private TaskRequests() {
    }

    record StepRequest(UUID id, @NotBlank @Size(max = 120) String title) {
    }

    /**
     * Field-based (not a record) so an absent field stays {@code null} while JSON {@code null}
     * becomes {@code Optional.empty()}; Jackson fills absent record components with empty Optionals.
     */
    static class CreateTaskRequest {

        @JsonProperty
        @NotBlank
        @Size(max = 120)
        private String title;

        @JsonProperty
        private Optional<@Size(max = 1000) String> notes;

        @JsonProperty
        private Optional<LocalDate> dueDate;

        @JsonProperty
        private Optional<LocalTime> dueTime;

        @JsonProperty
        private Priority priority;

        @JsonProperty
        private Optional<Integer> reminderOffsetMinutes;

        @JsonProperty
        @Valid
        private RecurrenceDto recurrence;

        @JsonProperty
        @Size(max = 20)
        private List<@Valid @NotNull StepRequest> steps;

        TaskChanges toChanges() {
            return new TaskChanges(title, notes, dueDate, dueTime, priority, reminderOffsetMinutes,
                    recurrence == null ? null : recurrence.toDomain(), toSteps(steps));
        }
    }

    /** PATCH body; field-based for the same reason as {@link CreateTaskRequest}. */
    static class UpdateTaskRequest {

        @JsonProperty
        @Size(min = 1, max = 120)
        private String title;

        @JsonProperty
        private Optional<@Size(max = 1000) String> notes;

        @JsonProperty
        private Optional<LocalDate> dueDate;

        @JsonProperty
        private Optional<LocalTime> dueTime;

        @JsonProperty
        private Priority priority;

        @JsonProperty
        private Optional<Integer> reminderOffsetMinutes;

        @JsonProperty
        @Valid
        private RecurrenceDto recurrence;

        @JsonProperty
        @Size(max = 20)
        private List<@Valid @NotNull StepRequest> steps;

        @JsonProperty
        @NotNull
        private Integer version;

        @JsonProperty
        private TaskChanges.Scope scope;

        TaskChanges toChanges() {
            return new TaskChanges(title, notes, dueDate, dueTime, priority, reminderOffsetMinutes,
                    recurrence == null ? null : recurrence.toDomain(), toSteps(steps));
        }

        int version() {
            return version;
        }

        TaskChanges.Scope scope() {
            return scope == null ? TaskChanges.Scope.THIS : scope;
        }
    }

    record RescheduleRequest(@NotNull LocalDate dueDate, LocalTime dueTime) {
    }

    /** Field-based so an absent {@code reminderOffsetMinutes} gets the default (US-15). */
    static class FromTemplateRequest {

        @JsonProperty
        @NotNull
        private UUID templateId;

        @JsonProperty
        private LocalDate dueDate;

        @JsonProperty
        private LocalTime dueTime;

        @JsonProperty
        private Optional<Integer> reminderOffsetMinutes;

        UUID templateId() {
            return templateId;
        }

        LocalDate dueDate() {
            return dueDate;
        }

        LocalTime dueTime() {
            return dueTime;
        }

        Optional<Integer> reminderOffsetMinutes() {
            return reminderOffsetMinutes;
        }
    }

    private static List<TaskChanges.StepInput> toSteps(List<StepRequest> steps) {
        return steps == null ? null
                : steps.stream().map(step -> new TaskChanges.StepInput(step.id(), step.title())).toList();
    }
}
