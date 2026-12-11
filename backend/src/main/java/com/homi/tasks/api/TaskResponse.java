package com.homi.tasks.api;

import com.homi.common.web.RecurrenceDto;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.homi.tasks.application.TaskView;
import com.homi.tasks.domain.Priority;
import com.homi.tasks.domain.TaskSource;
import com.homi.tasks.domain.TaskStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/** API.md §7.4 {@code Task}. */
public record TaskResponse(
        UUID id,
        String title,
        String notes,
        LocalDate dueDate,
        @JsonFormat(pattern = "HH:mm") LocalTime dueTime,
        Priority priority,
        Integer reminderOffsetMinutes,
        RecurrenceDto recurrence,
        TaskStatus status,
        Instant completedAt,
        @JsonProperty("isOverdue") boolean isOverdue,
        TaskSource source,
        UUID mealPlanId,
        List<Step> steps,
        StepProgress stepProgress,
        int version) {

    /** API.md §7.4 {@code TaskStep}. */
    public record Step(UUID id, String title, int order, TaskStatus status, boolean locked, Instant completedAt) {
    }

    public record StepProgress(int done, int total) {
    }

    static TaskResponse from(TaskView view) {
        return new TaskResponse(view.id(), view.title(), view.notes(), view.dueDate(), view.dueTime(),
                view.priority(), view.reminderOffsetMinutes(), RecurrenceDto.from(view.recurrence()), view.status(),
                view.completedAt(), view.isOverdue(), view.source(), view.mealPlanId(),
                view.steps().stream()
                        .map(step -> new Step(step.id(), step.title(), step.order(), step.status(), step.locked(),
                                step.completedAt()))
                        .toList(),
                new StepProgress(view.stepsDone(), view.steps().size()),
                view.version());
    }
}
