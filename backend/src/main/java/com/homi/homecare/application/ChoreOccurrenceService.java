package com.homi.homecare.application;

import com.homi.common.error.ConflictException;
import com.homi.common.error.ErrorCode;
import com.homi.common.error.FieldError;
import com.homi.common.error.ForbiddenException;
import com.homi.common.error.NotFoundException;
import com.homi.common.error.ValidationException;
import com.homi.common.security.HouseholdContext;
import com.homi.common.web.PageResponse;
import com.homi.household.application.HouseholdDirectory;
import com.homi.household.application.HouseholdTime;
import com.homi.homecare.domain.Chore;
import com.homi.homecare.domain.ChoreOccurrence;
import com.homi.homecare.domain.ChoreSchedule;
import com.homi.homecare.domain.OccurrenceStatus;
import com.homi.homecare.persistence.ChoreOccurrenceRepository;
import com.homi.homecare.persistence.ChoreRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Chore board, completion and history (API.md §8.5; US-21 to US-23, FR-CHORE-02 to FR-CHORE-07). */
@Service
public class ChoreOccurrenceService {

    /** API.md §8.5: history covers 1–30 days, 30 by default. */
    public static final int MAX_HISTORY_DAYS = 30;
    private static final Set<OccurrenceStatus> FINISHED = Set.of(OccurrenceStatus.DONE, OccurrenceStatus.MISSED);

    private final ChoreOccurrenceRepository occurrences;
    private final ChoreRepository chores;
    private final HouseholdDirectory directory;
    private final HouseholdTime householdTime;
    private final Clock clock;

    ChoreOccurrenceService(ChoreOccurrenceRepository occurrences, ChoreRepository chores,
                           HouseholdDirectory directory, HouseholdTime householdTime, Clock clock) {
        this.occurrences = occurrences;
        this.chores = chores;
        this.directory = directory;
        this.householdTime = householdTime;
        this.clock = clock;
    }

    /**
     * FR-CHORE-04: occurrences due between {@code from} and {@code to} (at most 14 days), plus
     * yesterday's missed ones when {@code from} is today (FR-CHORE-03). Sorted by date, time, title.
     */
    @Transactional(readOnly = true)
    public List<OccurrenceView> board(HouseholdContext context, LocalDate from, LocalDate to, ChoreBoardFilter filter) {
        UUID householdId = context.requireHouseholdId();
        requireRange(from, to);
        LocalDateTime now = householdTime.now(householdId);
        List<ChoreOccurrence> found = new ArrayList<>(occurrences.findByHouseholdIdAndDueDateBetween(householdId,
                from, to));
        if (from.equals(now.toLocalDate())) {
            found.addAll(occurrences.findByHouseholdIdAndDueDateAndStatus(householdId, from.minusDays(1),
                    OccurrenceStatus.MISSED));
        }
        Map<UUID, Chore> choresById = choresOf(householdId, found);
        MemberRefs refs = MemberRefs.of(directory, householdId);
        return found.stream()
                .filter(occurrence -> matches(occurrence, choresById.get(occurrence.getChoreId()), filter, context))
                .map(occurrence -> view(occurrence, choresById.get(occurrence.getChoreId()), context, refs, now))
                .sorted(Comparator.comparing(OccurrenceView::dueDate)
                        .thenComparing(OccurrenceView::dueTime, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(OccurrenceView::title))
                .toList();
    }

    /** US-22, FR-CHORE-05/06. A Missed occurrence can still be completed. */
    @Transactional
    public OccurrenceView complete(HouseholdContext context, UUID occurrenceId) {
        ChoreOccurrence occurrence = loadActionable(context, occurrenceId);
        occurrence.complete(context.userId(), clock.instant());
        return view(occurrence, context);
    }

    /** Undo completion: back to Pending, or Missed if its due date has passed. */
    @Transactional
    public OccurrenceView reopen(HouseholdContext context, UUID occurrenceId) {
        ChoreOccurrence occurrence = loadActionable(context, occurrenceId);
        if (occurrence.getStatus() != OccurrenceStatus.DONE) {
            throw new ConflictException(ErrorCode.INVALID_STATE, "This chore isn't done.");
        }
        occurrence.reopen(householdTime.today(occurrence.getHouseholdId()));
        return view(occurrence, context);
    }

    /** R11, J5: move a pending or missed occurrence to today or up to 14 days ahead; it becomes Pending. */
    @Transactional
    public OccurrenceView reschedule(HouseholdContext context, UUID occurrenceId, LocalDate dueDate) {
        ChoreOccurrence occurrence = loadActionable(context, occurrenceId);
        if (occurrence.getStatus() == OccurrenceStatus.DONE) {
            throw new ConflictException(ErrorCode.INVALID_STATE, "This chore is already done.");
        }
        LocalDate today = householdTime.today(occurrence.getHouseholdId());
        if (dueDate.isBefore(today) || dueDate.isAfter(today.plusDays(ChoreSchedule.MAX_RESCHEDULE_DAYS))) {
            throw ValidationException.ofField("dueDate", "OUT_OF_RANGE", "Pick a day from today up to 14 days ahead.");
        }
        occurrence.moveTo(dueDate, occurrence.getDueTime(), householdTime.zone(occurrence.getHouseholdId()));
        occurrence.markPending();
        return view(occurrence, context);
    }

    /** S13, FR-CHORE-07: the last {@code days} days, newest first, with per-member counts. */
    @Transactional(readOnly = true)
    public ChoreHistory history(HouseholdContext context, int days, int page, int size) {
        UUID householdId = context.requireHouseholdId();
        LocalDateTime now = householdTime.now(householdId);
        LocalDate to = now.toLocalDate();
        LocalDate from = to.minusDays(days - 1L);
        MemberRefs refs = MemberRefs.of(directory, householdId);

        List<ChoreOccurrence> window = occurrences.findAllInWindow(householdId, from, to, FINISHED);
        List<ChoreHistory.MemberSummary> summary = refs.all().entrySet().stream()
                .map(member -> new ChoreHistory.MemberSummary(member.getValue(),
                        count(window, OccurrenceStatus.DONE, ChoreOccurrence::getCompletedByUserId, member.getKey()),
                        count(window, OccurrenceStatus.MISSED, ChoreOccurrence::getAssigneeUserId, member.getKey())))
                .sorted(Comparator.comparing(entry -> entry.member().name()))
                .toList();

        Page<ChoreOccurrence> found = occurrences.findHistory(householdId, from, to, FINISHED,
                PageRequest.of(page, size));
        Map<UUID, Chore> choresById = choresOf(householdId, found.getContent());
        PageResponse<OccurrenceView> pageOfViews = PageResponse.of(found, occurrence ->
                view(occurrence, choresById.get(occurrence.getChoreId()), context, refs, now));
        return new ChoreHistory(summary, pageOfViews);
    }

    private static long count(List<ChoreOccurrence> window, OccurrenceStatus status,
                              Function<ChoreOccurrence, Optional<UUID>> who, UUID userId) {
        return window.stream()
                .filter(occurrence -> occurrence.getStatus() == status)
                .filter(occurrence -> who.apply(occurrence).map(userId::equals).orElse(false))
                .count();
    }

    private boolean matches(ChoreOccurrence occurrence, Chore chore, ChoreBoardFilter filter,
                            HouseholdContext context) {
        if (!filter.statuses().isEmpty() && !filter.statuses().contains(occurrence.getStatus())) {
            return false;
        }
        if (!filter.categories().isEmpty() && !filter.categories().contains(chore.getCategory())) {
            return false;
        }
        if (!filter.hasAssigneeFilter()) {
            return true;
        }
        UUID assignee = occurrence.getAssigneeUserId().orElse(null);
        return (filter.unassigned() && assignee == null)
                || (filter.me() && context.userId().equals(assignee))
                || (assignee != null && filter.assignees().contains(assignee));
    }

    private OccurrenceView view(ChoreOccurrence occurrence, HouseholdContext context) {
        UUID householdId = occurrence.getHouseholdId();
        Chore chore = chores.findByIdAndHouseholdId(occurrence.getChoreId(), householdId)
                .orElseThrow(NotFoundException::new);
        return view(occurrence, chore, context, MemberRefs.of(directory, householdId), householdTime.now(householdId));
    }

    private static OccurrenceView view(ChoreOccurrence occurrence, Chore chore, HouseholdContext context,
                                       MemberRefs refs, LocalDateTime now) {
        return new OccurrenceView(occurrence.getId(), chore.getId(), chore.getTitle(), chore.getCategory(),
                occurrence.getDueDate(), occurrence.getDueTime(), occurrence.getScheduledDate(),
                refs.ref(occurrence.getAssigneeUserId().orElse(null)), occurrence.getStatus(),
                ChoreSchedule.isOverdue(occurrence.getStatus(), occurrence.getDueDate(), occurrence.getDueTime(), now),
                occurrence.getCompletedByUserId().map(refs::attribution).orElse(null), occurrence.getCompletedAt(),
                ChorePolicy.canComplete(context, occurrence.getAssigneeUserId()));
    }

    private Map<UUID, Chore> choresOf(UUID householdId, List<ChoreOccurrence> found) {
        Set<UUID> ids = found.stream().map(ChoreOccurrence::getChoreId).collect(Collectors.toSet());
        return ids.isEmpty() ? Map.of() : chores.findByHouseholdIdAndIdIn(householdId, ids).stream()
                .collect(Collectors.toMap(Chore::getId, Function.identity()));
    }

    /** Scoped to the household (404 otherwise), then the action rule of API.md §4.3 (403). */
    private ChoreOccurrence loadActionable(HouseholdContext context, UUID occurrenceId) {
        ChoreOccurrence occurrence = occurrences.findByIdAndHouseholdId(occurrenceId, context.requireHouseholdId())
                .orElseThrow(NotFoundException::new);
        if (!ChorePolicy.canComplete(context, occurrence.getAssigneeUserId())) {
            throw new ForbiddenException(ErrorCode.FORBIDDEN_ACTION);
        }
        return occurrence;
    }

    private static void requireRange(LocalDate from, LocalDate to) {
        List<FieldError> errors = Stream.of(
                        to.isBefore(from) ? new FieldError("to", "OUT_OF_RANGE", "'to' must not be before 'from'.") : null,
                        ChronoUnit.DAYS.between(from, to) >= ChoreSchedule.MAX_RANGE_DAYS
                                ? new FieldError("to", "OUT_OF_RANGE", "The range can be at most 14 days.") : null)
                .filter(Objects::nonNull)
                .toList();
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }
}
