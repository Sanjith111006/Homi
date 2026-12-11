package com.homi.tasks.application;

import com.homi.notifications.application.NewNotification;
import com.homi.notifications.application.NotificationType;
import com.homi.notifications.application.ReminderSource;
import com.homi.tasks.domain.Task;
import com.homi.tasks.persistence.TaskRepository;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

/** Task and cooking reminders for the notifications dispatcher (US-15, FR-NOT-05). */
@Component
class TaskReminders implements ReminderSource {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final TaskRepository tasks;

    TaskReminders(TaskRepository tasks) {
        this.tasks = tasks;
    }

    @Override
    public List<NewNotification> claimDue(Instant now, int limit) {
        List<Task> due = tasks.findDueReminders(now, PageRequest.of(0, limit));
        due.forEach(task -> task.markReminderSent(now));
        return due.stream().map(TaskReminders::reminder).toList();
    }

    private static NewNotification reminder(Task task) {
        boolean cooking = task.getMealPlanId().isPresent();
        NotificationType type = cooking ? NotificationType.COOKING_REMINDER : NotificationType.TASK_REMINDER;
        String title = (cooking ? "Time to cook: " : "Reminder: ") + task.getTitle();
        return new NewNotification(task.getHouseholdId(), task.getUserId(), type, title,
                "Due at " + TIME.format(task.getDueTime()), "/day/task/" + task.getId(),
                type.name() + ":" + task.getId() + ":" + task.getRemindAt().getEpochSecond());
    }
}
