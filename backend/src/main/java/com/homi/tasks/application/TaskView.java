package com.homi.tasks.application;

import com.homi.tasks.domain.Priority;
import com.homi.tasks.domain.Recurrence;
import com.homi.tasks.domain.TaskSource;
import com.homi.tasks.domain.TaskStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/** Read model of a top-level task with its steps (API.md §7.4 {@code Task}). */
public record TaskView(UUID id, String title, String notes, LocalDate dueDate, LocalTime dueTime, Priority priority,
                       Integer reminderOffsetMinutes, Recurrence recurrence, TaskStatus status, Instant completedAt,
                       boolean isOverdue, TaskSource source, UUID mealPlanId, List<StepView> steps, int version) {

    public int stepsDone() {
        return (int) steps.stream().filter(step -> step.status() == TaskStatus.DONE).count();
    }

    /** API.md §7.4 {@code TaskStep}: {@code locked} follows FR-TASK-05. */
    public record StepView(UUID id, String title, int order, TaskStatus status, boolean locked, Instant completedAt) {
    }
}
