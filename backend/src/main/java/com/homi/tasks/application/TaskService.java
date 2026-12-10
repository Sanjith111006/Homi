package com.homi.tasks.application;

import com.homi.common.error.ConflictException;
import com.homi.common.error.ErrorCode;
import com.homi.common.error.NotFoundException;
import com.homi.common.security.HouseholdContext;
import com.homi.common.web.ActionResult;
import com.homi.household.application.HouseholdTime;
import com.homi.tasks.domain.Priority;
import com.homi.tasks.domain.Recurrence;
import com.homi.tasks.domain.RecurrenceType;
import com.homi.tasks.domain.StepLocking;
import com.homi.tasks.domain.Task;
import com.homi.tasks.domain.TaskSchedule;
import com.homi.tasks.domain.TaskSource;
import com.homi.tasks.domain.TaskStatus;
import com.homi.tasks.domain.TaskTemplate;
import com.homi.tasks.domain.events.TaskCompleted;
import com.homi.tasks.persistence.TaskRepository;
import com.homi.tasks.persistence.TaskTemplateRepository;
import com.homi.tasks.persistence.TaskVersions;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * My Day task use cases (API.md §8.4; US-10 to US-16, FR-TASK-01 to FR-TASK-09). Tasks are private:
 * every lookup is scoped by the caller's household and user, and others' tasks are {@code 404}.
 */
@Service
public class TaskService {

    private final TaskRepository tasks;
    private final TaskTemplateRepository templates;
    private final TaskSteps steps;
    private final TaskOccurrences occurrences;
    private final TaskVersions taskVersions;
    private final HouseholdTime householdTime;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    TaskService(TaskRepository tasks, TaskTemplateRepository templates, TaskSteps steps, TaskOccurrences occurrences,
                TaskVersions taskVersions, HouseholdTime householdTime, ApplicationEventPublisher events,
                Clock clock) {
        this.tasks = tasks;
        this.templates = templates;
        this.steps = steps;
        this.occurrences = occurrences;
        this.taskVersions = taskVersions;
        this.householdTime = householdTime;
        this.events = events;
        this.clock = clock;
    }

    /**
     * FR-TASK-02: tasks due on {@code date}, undated pending tasks and, only when {@code date} is
     * today, overdue tasks. Order: overdue, timed (time, then priority), anytime.
     */
    @Transactional(readOnly = true)
    public List<TaskView> listForDay(HouseholdContext context, LocalDate date, boolean includeCompleted) {
        UUID householdId = context.requireHouseholdId();
        ZoneId zone = householdTime.zone(householdId);
        LocalDateTime now = LocalDateTime.ofInstant(clock.instant(), zone);
        List<Task> found = tasks.findForMyDay(householdId, context.userId(), date, date.equals(now.toLocalDate()))
                .stream()
                .filter(task -> isShownOn(task, date, includeCompleted, zone))
                .sorted(myDayOrder(date))
                .toList();
        Map<UUID, List<Task>> stepsByParent = found.isEmpty() ? Map.of()
                : tasks.findByParentTaskIdInOrderByStepOrderAsc(found.stream().map(Task::getId).toList()).stream()
                        .collect(Collectors.groupingBy(step -> step.getParentTaskId().orElseThrow()));
        return found.stream()
                .map(task -> TaskViews.of(task, stepsByParent.getOrDefault(task.getId(), List.of()), now))
                .toList();
    }

    /** US-10, US-11, US-13, US-15. */
    @Transactional
    public TaskView create(HouseholdContext context, TaskChanges changes) {
        UUID householdId = context.requireHouseholdId();
        Task task = Task.topLevel(householdId, context.userId(), changes.title(), TaskSource.MANUAL);
        task.changeNotes(changes.notes() == null ? null : changes.notes().orElse(null));
        task.changePriority(changes.priority() == null ? Priority.MEDIUM : changes.priority());
        LocalDate dueDate = valueOrNull(changes.dueDate());
        LocalTime dueTime = valueOrNull(changes.dueTime());
        Integer offset = changes.reminderOffsetMinutes() == null
                ? defaultReminder(dueTime) : changes.reminderOffsetMinutes().orElse(null);
        Recurrence recurrence = changes.recurrence() == null ? Recurrence.NONE : changes.recurrence();
        List<TaskChanges.StepInput> stepInputs = changes.steps() == null ? List.of() : changes.steps();
        TaskRules.validate(dueDate, dueTime, offset, recurrence, stepInputs.size());
        task.schedule(dueDate, dueTime, offset, householdTime.zone(householdId));
        task.changeRecurrence(recurrence);
        tasks.save(task);
        steps.create(task, stepInputs.stream().map(TaskChanges.StepInput::title).toList());
        return view(task);
    }

    /** US-14, FR-TASK-07: the parent and its steps in one action; recurrence from the template. */
    @Transactional
    public TaskView createFromTemplate(HouseholdContext context, UUID templateId, LocalDate dueDate, LocalTime dueTime,
                                       Optional<Integer> reminderOffset) {
        UUID householdId = context.requireHouseholdId();
        TaskTemplate template = templates.findById(templateId).orElseThrow(NotFoundException::new);
        Recurrence recurrence = template.getDefaultRecurrenceType() == RecurrenceType.DAILY
                ? Recurrence.daily() : Recurrence.NONE;
        LocalDate date = dueDate == null && recurrence.isRecurring() ? householdTime.today(householdId) : dueDate;
        Integer offset = reminderOffset == null ? defaultReminder(dueTime) : reminderOffset.orElse(null);
        TaskRules.validate(date, dueTime, offset, recurrence, template.getSteps().size());
        Task task = Task.topLevel(householdId, context.userId(), template.getName(), TaskSource.TEMPLATE);
        task.schedule(date, dueTime, offset, householdTime.zone(householdId));
        task.changeRecurrence(recurrence);
        tasks.save(task);
        steps.create(task, template.getSteps());
        return view(task);
    }

    @Transactional(readOnly = true)
    public TaskView get(HouseholdContext context, UUID taskId) {
        return view(loadTopLevel(context, taskId));
    }

    /**
     * Partial update with optimistic locking. With {@code FUTURE}, the shared fields also change on
     * later pending occurrences of the series. A recurrence change always applies to the series.
     */
    @Transactional
    public TaskView update(HouseholdContext context, UUID taskId, TaskChanges changes, int version,
                           TaskChanges.Scope scope) {
        Task task = loadTopLevel(context, taskId);
        if (task.getVersion() != version) {
            throw ConflictException.staleVersion(view(task));
        }
        LocalDate dueDate = changes.dueDate() == null ? task.getDueDate() : changes.dueDate().orElse(null);
        LocalTime dueTime = changes.dueTime() == null ? task.getDueTime() : changes.dueTime().orElse(null);
        Integer offset = resolveOffset(task, changes, dueTime);
        Recurrence recurrence = changes.recurrence() == null ? task.getRecurrence() : changes.recurrence();
        int stepCount = changes.steps() == null ? steps.load(task).size() : changes.steps().size();
        TaskRules.validate(dueDate, dueTime, offset, recurrence, stepCount);

        boolean recurrenceChanged = !recurrence.equals(task.getRecurrence());
        List<Task> later = scope == TaskChanges.Scope.FUTURE || recurrenceChanged
                ? occurrences.laterPending(task) : List.of();
        applySharedFields(task, changes, dueTime, offset, recurrence);
        task.schedule(dueDate, dueTime, offset, householdTime.zone(task.getHouseholdId()));
        if (changes.steps() != null) {
            steps.replace(task, changes.steps());
            // Steps are part of the task, so changing them must move the version too (API.md §2.6)
            taskVersions.forceIncrement(task);
        }
        if (recurrenceChanged && !recurrence.isRecurring()) {
            tasks.deleteAll(later);
        } else {
            later.forEach(occurrence -> applySharedFields(occurrence, changes, dueTime, offset, recurrence));
        }
        tasks.saveAndFlush(task);
        return view(task);
    }

    /** Deleting a cooking task does not cancel its meal plan (API.md §8.4). */
    @Transactional
    public void delete(HouseholdContext context, UUID taskId, TaskChanges.DeleteScope scope) {
        Task task = loadTopLevel(context, taskId);
        if (scope == TaskChanges.DeleteScope.SERIES && task.getSeriesId().isPresent()) {
            tasks.deleteAll(tasks.findByHouseholdIdAndUserIdAndSeriesId(task.getHouseholdId(), task.getUserId(),
                    task.getSeriesId().get()));
        } else {
            tasks.delete(task);
        }
    }

    /**
     * US-12, J4: completes a task or a step. A step must be unlocked (FR-TASK-05); completing the
     * last step completes the parent; completing a recurring task creates the next occurrence.
     * Completing a parent directly also completes its remaining steps.
     */
    @Transactional
    public ActionResult<TaskView> complete(HouseholdContext context, UUID taskId) {
        Task task = loadAny(context, taskId);
        Task parent = task.isStep() ? loadParent(task) : task;
        List<Task> parentSteps = steps.load(parent);
        UUID nextStepId = null;
        if (task.isStep()) {
            int index = indexOf(parentSteps, task);
            if (StepLocking.isLocked(parentSteps.stream().map(Task::getStatus).toList(), index)) {
                throw new ConflictException(ErrorCode.STEP_LOCKED);
            }
            task.complete(clock.instant());
            int open = StepLocking.firstOpen(parentSteps.stream().map(Task::getStatus).toList());
            if (open < 0) {
                completeParent(parent);
            } else {
                nextStepId = parentSteps.get(open).getId();
            }
        } else {
            parentSteps.forEach(step -> step.complete(clock.instant()));
            completeParent(parent);
        }
        events.publishEvent(new TaskCompleted(parent.getHouseholdId(), parent.getUserId(), task.getId(),
                task.getParentTaskId().orElse(null), parent.getMealPlanId().orElse(null), nextStepId));
        tasks.flush();
        return ActionResult.of(view(parent));
    }

    /** US-12, FR-TASK-06: reopening a step reopens the parent and locks the later steps again. */
    @Transactional
    public TaskView reopen(HouseholdContext context, UUID taskId) {
        Task task = loadAny(context, taskId);
        Task parent = task.isStep() ? loadParent(task) : task;
        if (task.isStep()) {
            steps.load(parent).stream()
                    .filter(step -> step.getStepOrder() >= task.getStepOrder())
                    .forEach(Task::reopen);
        }
        parent.reopen();
        tasks.flush();
        return view(parent);
    }

    /** J8, FR-INT-05: "Later today" (next free 30-minute slot before 22:00) and "Tomorrow, same time". */
    @Transactional(readOnly = true)
    public RescheduleOptions rescheduleOptions(HouseholdContext context, UUID taskId) {
        Task task = loadTopLevel(context, taskId);
        LocalDateTime now = householdTime.now(task.getHouseholdId());
        LocalDate today = now.toLocalDate();
        List<LocalTime> busy = tasks.findByHouseholdIdAndUserIdAndParentTaskIdIsNullAndDueDateAndDueTimeIsNotNullAndStatus(
                        task.getHouseholdId(), task.getUserId(), today, TaskStatus.PENDING).stream()
                .filter(other -> !other.getId().equals(task.getId()))
                .map(Task::getDueTime)
                .toList();
        RescheduleOptions.Slot laterToday = TaskSchedule.laterToday(now.toLocalTime(), busy)
                .map(time -> new RescheduleOptions.Slot(today, time))
                .orElse(null);
        return new RescheduleOptions(laterToday, new RescheduleOptions.Slot(today.plusDays(1), task.getDueTime()));
    }

    /** J8: moves a task and recomputes its reminder. */
    @Transactional
    public TaskView reschedule(HouseholdContext context, UUID taskId, LocalDate dueDate, LocalTime dueTime) {
        Task task = loadTopLevel(context, taskId);
        if (task.getStatus() != TaskStatus.PENDING) {
            throw new ConflictException(ErrorCode.INVALID_STATE, "Only pending tasks can be moved.");
        }
        if (task.getSeriesId().isPresent() && !dueDate.equals(task.getDueDate())
                && tasks.existsBySeriesIdAndDueDate(task.getSeriesId().get(), dueDate)) {
            throw new ConflictException(ErrorCode.INVALID_STATE, "This task already happens on that day.");
        }
        Integer offset = dueTime == null ? null : task.getReminderOffsetMinutes();
        TaskRules.validate(dueDate, dueTime, offset, task.getRecurrence(), 0);
        task.schedule(dueDate, dueTime, offset, householdTime.zone(task.getHouseholdId()));
        tasks.saveAndFlush(task);
        return view(task);
    }

    @Transactional(readOnly = true)
    public List<TaskTemplate> listTemplates() {
        return templates.findAllInDisplayOrder();
    }

    private void completeParent(Task parent) {
        parent.complete(clock.instant());
        occurrences.createNextAfterCompletion(parent);
    }

    private void applySharedFields(Task task, TaskChanges changes, LocalTime dueTime, Integer offset,
                                   Recurrence recurrence) {
        if (changes.title() != null) {
            task.rename(changes.title());
        }
        if (changes.notes() != null) {
            task.changeNotes(changes.notes().orElse(null));
        }
        if (changes.priority() != null) {
            task.changePriority(changes.priority());
        }
        task.changeRecurrence(recurrence);
        if (task.getDueDate() != null) {
            task.schedule(task.getDueDate(), dueTime, offset, householdTime.zone(task.getHouseholdId()));
        }
    }

    /** Clearing the due time clears the reminder; setting a first due time gets the 15-minute default (US-15). */
    private static Integer resolveOffset(Task task, TaskChanges changes, LocalTime dueTime) {
        if (dueTime == null) {
            return null;
        }
        if (changes.reminderOffsetMinutes() != null) {
            return changes.reminderOffsetMinutes().orElse(null);
        }
        return task.getDueTime() == null ? TaskSchedule.DEFAULT_REMINDER_OFFSET : task.getReminderOffsetMinutes();
    }

    private static Integer defaultReminder(LocalTime dueTime) {
        return dueTime == null ? null : TaskSchedule.DEFAULT_REMINDER_OFFSET;
    }

    private boolean isShownOn(Task task, LocalDate date, boolean includeCompleted, ZoneId zone) {
        if (task.isDone()) {
            if (!includeCompleted) {
                return false;
            }
            return task.getDueDate() != null
                    || LocalDate.ofInstant(task.getCompletedAt(), zone).equals(date);
        }
        return true;
    }

    private static Comparator<Task> myDayOrder(LocalDate date) {
        Comparator<Task> group = Comparator.comparingInt(task -> {
            if (task.getDueDate() != null && task.getDueDate().isBefore(date)) {
                return 0;
            }
            return task.getDueTime() != null ? 1 : 2;
        });
        return group
                .thenComparing(Task::getDueDate, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Task::getDueTime, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Task::getPriority, Comparator.reverseOrder())
                .thenComparing(Task::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()));
    }

    private TaskView view(Task task) {
        return TaskViews.of(task, steps.load(task), householdTime.now(task.getHouseholdId()));
    }

    private Task loadAny(HouseholdContext context, UUID taskId) {
        return tasks.findByIdAndHouseholdIdAndUserId(taskId, context.requireHouseholdId(), context.userId())
                .orElseThrow(NotFoundException::new);
    }

    private Task loadTopLevel(HouseholdContext context, UUID taskId) {
        Task task = loadAny(context, taskId);
        if (task.isStep()) {
            throw new NotFoundException();
        }
        return task;
    }

    private Task loadParent(Task step) {
        return tasks.findByIdAndHouseholdIdAndUserId(step.getParentTaskId().orElseThrow(), step.getHouseholdId(),
                step.getUserId()).orElseThrow(NotFoundException::new);
    }

    private static int indexOf(List<Task> stepsInOrder, Task step) {
        for (int i = 0; i < stepsInOrder.size(); i++) {
            if (stepsInOrder.get(i).getId().equals(step.getId())) {
                return i;
            }
        }
        throw new NotFoundException();
    }

    private static <T> T valueOrNull(Optional<T> value) {
        return value == null ? null : value.orElse(null);
    }
}
