package com.homi.tasks.api;

import com.homi.common.web.RecurrenceDto;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.homi.common.security.HouseholdContext;
import com.homi.common.web.ActionBatchRecorder;
import com.homi.common.web.ActionResult;
import com.homi.tasks.api.TaskRequests.CreateTaskRequest;
import com.homi.tasks.api.TaskRequests.FromTemplateRequest;
import com.homi.tasks.api.TaskRequests.RescheduleRequest;
import com.homi.tasks.api.TaskRequests.UpdateTaskRequest;
import com.homi.tasks.application.RescheduleOptions;
import com.homi.tasks.application.TaskChanges;
import com.homi.tasks.application.TaskService;
import com.homi.tasks.application.TaskView;
import com.homi.tasks.domain.TaskTemplate;
import jakarta.validation.Valid;
import jakarta.annotation.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** API.md §8.4 Tasks (My Day). All task endpoints are SELF: only the owner's tasks are visible. */
@RestController
@RequestMapping("/api/v1")
class TaskController {

    private final TaskService taskService;
    private final ActionBatchRecorder recorder;

    TaskController(TaskService taskService, ActionBatchRecorder recorder) {
        this.taskService = taskService;
        this.recorder = recorder;
    }

    @GetMapping("/tasks")
    List<TaskResponse> list(HouseholdContext context, @RequestParam LocalDate date,
                            @RequestParam(defaultValue = "true") boolean includeCompleted) {
        return taskService.listForDay(context, date, includeCompleted).stream().map(TaskResponse::from).toList();
    }

    @PostMapping("/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    TaskResponse create(HouseholdContext context, @Valid @RequestBody CreateTaskRequest request) {
        return TaskResponse.from(taskService.create(context, request.toChanges()));
    }

    @PostMapping("/tasks/from-template")
    @ResponseStatus(HttpStatus.CREATED)
    TaskResponse createFromTemplate(HouseholdContext context, @Valid @RequestBody FromTemplateRequest request) {
        return TaskResponse.from(taskService.createFromTemplate(context, request.templateId(), request.dueDate(),
                request.dueTime(), request.reminderOffsetMinutes()));
    }

    @GetMapping("/tasks/{id}")
    TaskResponse get(HouseholdContext context, @PathVariable UUID id) {
        return TaskResponse.from(taskService.get(context, id));
    }

    @PatchMapping("/tasks/{id}")
    TaskResponse update(HouseholdContext context, @PathVariable UUID id,
                        @Valid @RequestBody UpdateTaskRequest request) {
        return TaskResponse.from(taskService.update(context, id, request.toChanges(), request.version(),
                request.scope()));
    }

    @DeleteMapping("/tasks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(HouseholdContext context, @PathVariable UUID id,
                @RequestParam(defaultValue = "THIS") TaskChanges.DeleteScope scope) {
        taskService.delete(context, id, scope);
    }

    /**
     * The service commits before this returns, so the after-commit rules (R4 "Update pantry?", R7
     * next-step reminder) have already added their suggestions, which {@code attach} puts in the
     * response (API.md §7.2).
     */
    @PostMapping("/tasks/{id}/complete")
    ActionResult<TaskResponse> complete(HouseholdContext context, @PathVariable UUID id) {
        ActionResult<TaskView> result = taskService.complete(context, id);
        return recorder.attach(new ActionResult<>(TaskResponse.from(result.data()), result.linkedChanges(),
                result.suggestions(), result.warnings()));
    }

    @PostMapping("/tasks/{id}/reopen")
    TaskResponse reopen(HouseholdContext context, @PathVariable UUID id) {
        return TaskResponse.from(taskService.reopen(context, id));
    }

    @GetMapping("/tasks/{id}/reschedule-options")
    RescheduleOptionsResponse rescheduleOptions(HouseholdContext context, @PathVariable UUID id) {
        return RescheduleOptionsResponse.from(taskService.rescheduleOptions(context, id));
    }

    @PostMapping("/tasks/{id}/reschedule")
    TaskResponse reschedule(HouseholdContext context, @PathVariable UUID id,
                            @Valid @RequestBody RescheduleRequest request) {
        return TaskResponse.from(taskService.reschedule(context, id, request.dueDate(), request.dueTime()));
    }

    @GetMapping("/task-templates")
    List<TaskTemplateResponse> templates(HouseholdContext context) {
        context.requireHouseholdId();
        return taskService.listTemplates().stream().map(TaskTemplateResponse::from).toList();
    }

    /** API.md §7.4 {@code RescheduleOptions}. */
    @Schema(name = "RescheduleOptions")
    record RescheduleOptionsResponse(@Nullable Slot laterToday, Slot tomorrow) {

        @Schema(name = "RescheduleSlot")
        record Slot(LocalDate dueDate, @Nullable @JsonFormat(pattern = "HH:mm") LocalTime dueTime) {
        }

        static RescheduleOptionsResponse from(RescheduleOptions options) {
            return new RescheduleOptionsResponse(slot(options.laterToday()), slot(options.tomorrow()));
        }

        private static Slot slot(RescheduleOptions.Slot slot) {
            return slot == null ? null : new Slot(slot.dueDate(), slot.dueTime());
        }
    }

    /** API.md §7.4 {@code TaskTemplate}. */
    @Schema(name = "TaskTemplate")
    record TaskTemplateResponse(UUID id, String code, String name, RecurrenceDto defaultRecurrence,
                                List<String> steps) {

        static TaskTemplateResponse from(TaskTemplate template) {
            return new TaskTemplateResponse(template.getId(), template.getCode(), template.getName(),
                    new RecurrenceDto(template.getDefaultRecurrenceType(), null, null, null), template.getSteps());
        }
    }
}
