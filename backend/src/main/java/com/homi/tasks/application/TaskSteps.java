package com.homi.tasks.application;

import com.homi.common.error.ConflictException;
import com.homi.common.error.ErrorCode;
import com.homi.common.error.FieldError;
import com.homi.common.error.ValidationException;
import com.homi.tasks.domain.Task;
import com.homi.tasks.persistence.TaskRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Creating, replacing and copying the ordered steps of a task (FR-TASK-05, API.md §7.4 {@code steps}). */
@Component
class TaskSteps {

    static final int MAX_STEPS = 20;

    private final TaskRepository tasks;

    TaskSteps(TaskRepository tasks) {
        this.tasks = tasks;
    }

    List<Task> load(Task parent) {
        return tasks.findByParentTaskIdOrderByStepOrderAsc(parent.getId());
    }

    void create(Task parent, List<String> titles) {
        List<Task> steps = new ArrayList<>();
        for (int i = 0; i < titles.size(); i++) {
            steps.add(Task.step(parent, null, i + 1, titles.get(i)));
        }
        tasks.saveAll(steps);
    }

    /** Copies step titles to a new occurrence of a recurring task, all pending. */
    void copy(Task from, Task to) {
        create(to, load(from).stream().map(Task::getTitle).toList());
    }

    /**
     * Applies the PATCH semantics of API.md §7.4: existing steps keep their {@code id}, omitted
     * steps are deleted, new steps have no {@code id}. Done steps cannot be removed or reordered.
     */
    void replace(Task parent, List<TaskChanges.StepInput> inputs) {
        List<Task> existing = load(parent);
        Map<UUID, Task> byId = existing.stream().collect(Collectors.toMap(Task::getId, Function.identity()));
        requireKnownIds(inputs, byId);
        requireDoneStepsKeepTheirPlace(existing, inputs);

        List<Task> pending = existing.stream().filter(step -> !step.isDone()).toList();
        // Pending steps are re-inserted in their new positions; deleting first frees the unique positions
        tasks.deleteAll(pending);
        tasks.flush();
        List<Task> reinserted = new ArrayList<>();
        for (int i = 0; i < inputs.size(); i++) {
            TaskChanges.StepInput input = inputs.get(i);
            Task current = input.id() == null ? null : byId.get(input.id());
            if (current != null && current.isDone()) {
                current.rename(input.title());
            } else {
                reinserted.add(Task.step(parent, input.id(), i + 1, input.title()));
            }
        }
        tasks.saveAll(reinserted);
        if (parent.isDone() && !reinserted.isEmpty()) {
            parent.reopen();
        }
    }

    private static void requireKnownIds(List<TaskChanges.StepInput> inputs, Map<UUID, Task> byId) {
        List<FieldError> errors = new ArrayList<>();
        for (int i = 0; i < inputs.size(); i++) {
            UUID id = inputs.get(i).id();
            if (id != null && !byId.containsKey(id)) {
                errors.add(new FieldError("steps[" + i + "].id", "INVALID_VALUE", "This step does not exist."));
            }
        }
        long distinctIds = inputs.stream().map(TaskChanges.StepInput::id).filter(Objects::nonNull).distinct().count();
        long ids = inputs.stream().map(TaskChanges.StepInput::id).filter(Objects::nonNull).count();
        if (distinctIds != ids) {
            errors.add(new FieldError("steps", "INVALID_VALUE", "Each step can appear once."));
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    private static void requireDoneStepsKeepTheirPlace(List<Task> existing, List<TaskChanges.StepInput> inputs) {
        for (int i = 0; i < existing.size(); i++) {
            Task step = existing.get(i);
            if (step.isDone() && (i >= inputs.size() || !step.getId().equals(inputs.get(i).id()))) {
                throw new ConflictException(ErrorCode.INVALID_STATE, "Completed steps can't be removed or moved.");
            }
        }
    }
}
