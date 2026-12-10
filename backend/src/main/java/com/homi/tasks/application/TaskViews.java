package com.homi.tasks.application;

import com.homi.tasks.domain.StepLocking;
import com.homi.tasks.domain.Task;
import com.homi.tasks.domain.TaskSchedule;
import com.homi.tasks.domain.TaskStatus;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Maps task entities to {@link TaskView}s; entities never leave the module. */
final class TaskViews {

    private TaskViews() {
    }

    static TaskView of(Task task, List<Task> stepsInOrder, LocalDateTime householdNow) {
        List<TaskStatus> statuses = stepsInOrder.stream().map(Task::getStatus).toList();
        List<TaskView.StepView> steps = new ArrayList<>();
        for (int i = 0; i < stepsInOrder.size(); i++) {
            Task step = stepsInOrder.get(i);
            steps.add(new TaskView.StepView(step.getId(), step.getTitle(), step.getStepOrder(), step.getStatus(),
                    StepLocking.isLocked(statuses, i), step.getCompletedAt()));
        }
        return new TaskView(task.getId(), task.getTitle(), task.getNotes(), task.getDueDate(), task.getDueTime(),
                task.getPriority(), task.getReminderOffsetMinutes(), task.getRecurrence(), task.getStatus(),
                task.getCompletedAt(),
                TaskSchedule.isOverdue(task.getStatus(), task.getDueDate(), task.getDueTime(), householdNow),
                task.getSource(), task.getMealPlanId().orElse(null), steps, task.getVersion());
    }
}
