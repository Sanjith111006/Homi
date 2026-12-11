package com.homi.homecare.api;

import com.homi.common.error.ValidationException;
import com.homi.common.security.HouseholdContext;
import com.homi.homecare.api.ChoreRequests.CreateChoreRequest;
import com.homi.homecare.api.ChoreRequests.RescheduleOccurrenceRequest;
import com.homi.homecare.api.ChoreRequests.UpdateChoreRequest;
import com.homi.homecare.api.ChoreResponses.ChoreResponse;
import com.homi.homecare.api.ChoreResponses.HistoryResponse;
import com.homi.homecare.api.ChoreResponses.OccurrenceResponse;
import com.homi.homecare.application.ChoreBoardFilter;
import com.homi.homecare.application.ChoreOccurrenceService;
import com.homi.homecare.application.ChoreService;
import com.homi.homecare.domain.ChoreCategory;
import com.homi.homecare.domain.OccurrenceStatus;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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

/** API.md §8.5 HomeCare. All endpoints are MEMBER-level; action rules are checked by the services. */
@RestController
@RequestMapping("/api/v1")
class ChoreController {

    /** API.md §6.1: page size default 50, maximum 100. */
    private static final int MAX_PAGE_SIZE = 100;

    private final ChoreService choreService;
    private final ChoreOccurrenceService occurrenceService;

    ChoreController(ChoreService choreService, ChoreOccurrenceService occurrenceService) {
        this.choreService = choreService;
        this.occurrenceService = occurrenceService;
    }

    @GetMapping("/chores")
    List<ChoreResponse> list(HouseholdContext context, @RequestParam(required = false) Boolean active) {
        return choreService.list(context, active).stream().map(ChoreResponse::from).toList();
    }

    @PostMapping("/chores")
    @ResponseStatus(HttpStatus.CREATED)
    ChoreResponse create(HouseholdContext context, @Valid @RequestBody CreateChoreRequest request) {
        return ChoreResponse.from(choreService.create(context, request.toChanges()));
    }

    @GetMapping("/chores/history")
    HistoryResponse history(HouseholdContext context, @RequestParam(defaultValue = "30") int days,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "50") int size) {
        if (days < 1 || days > ChoreOccurrenceService.MAX_HISTORY_DAYS) {
            throw ValidationException.ofField("days", "OUT_OF_RANGE", "Choose 1 to 30 days.");
        }
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw ValidationException.ofField(page < 0 ? "page" : "size", "OUT_OF_RANGE", "This value is out of range.");
        }
        return HistoryResponse.from(occurrenceService.history(context, days, page, size));
    }

    @GetMapping("/chores/{id}")
    ChoreResponse get(HouseholdContext context, @PathVariable UUID id) {
        return ChoreResponse.from(choreService.get(context, id));
    }

    @PatchMapping("/chores/{id}")
    ChoreResponse update(HouseholdContext context, @PathVariable UUID id,
                         @Valid @RequestBody UpdateChoreRequest request) {
        return ChoreResponse.from(choreService.update(context, id, request.toChanges(), request.version()));
    }

    @DeleteMapping("/chores/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(HouseholdContext context, @PathVariable UUID id) {
        choreService.delete(context, id);
    }

    @GetMapping("/chore-occurrences")
    List<OccurrenceResponse> board(HouseholdContext context, @RequestParam LocalDate from, @RequestParam LocalDate to,
                                   @RequestParam(required = false) List<String> assignee,
                                   @RequestParam(required = false) List<OccurrenceStatus> status,
                                   @RequestParam(required = false) List<ChoreCategory> category) {
        return occurrenceService.board(context, from, to, filter(assignee, status, category)).stream()
                .map(OccurrenceResponse::from)
                .toList();
    }

    @PostMapping("/chore-occurrences/{id}/complete")
    OccurrenceResponse complete(HouseholdContext context, @PathVariable UUID id) {
        return OccurrenceResponse.from(occurrenceService.complete(context, id));
    }

    @PostMapping("/chore-occurrences/{id}/reopen")
    OccurrenceResponse reopen(HouseholdContext context, @PathVariable UUID id) {
        return OccurrenceResponse.from(occurrenceService.reopen(context, id));
    }

    @PostMapping("/chore-occurrences/{id}/reschedule")
    OccurrenceResponse reschedule(HouseholdContext context, @PathVariable UUID id,
                                  @Valid @RequestBody RescheduleOccurrenceRequest request) {
        return OccurrenceResponse.from(occurrenceService.reschedule(context, id, request.dueDate()));
    }

    /** {@code assignee} values: {@code me}, {@code unassigned}, or a user ID (API.md §8.5). */
    private static ChoreBoardFilter filter(List<String> assignees, List<OccurrenceStatus> statuses,
                                           List<ChoreCategory> categories) {
        boolean me = false;
        boolean unassigned = false;
        Set<UUID> users = new HashSet<>();
        for (String value : assignees == null ? List.<String>of() : assignees) {
            switch (value) {
                case "me" -> me = true;
                case "unassigned" -> unassigned = true;
                default -> users.add(parseUserId(value));
            }
        }
        return new ChoreBoardFilter(me, unassigned, users,
                statuses == null ? Set.of() : Set.copyOf(statuses),
                categories == null ? Set.of() : Set.copyOf(categories));
    }

    private static UUID parseUserId(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException invalid) {
            throw ValidationException.ofField("assignee", "INVALID_FORMAT", "Use me, unassigned or a member ID.");
        }
    }
}
