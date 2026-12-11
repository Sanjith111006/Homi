package com.homi.homecare.application;

import com.homi.common.error.ConflictException;
import com.homi.common.error.ErrorCode;
import com.homi.common.error.FieldError;
import com.homi.common.error.ForbiddenException;
import com.homi.common.error.NotFoundException;
import com.homi.common.error.ValidationException;
import com.homi.common.security.HouseholdContext;
import com.homi.common.time.Recurrence;
import com.homi.household.application.HouseholdDirectory;
import com.homi.household.application.HouseholdTime;
import com.homi.homecare.domain.Chore;
import com.homi.homecare.domain.ChoreCategory;
import com.homi.homecare.persistence.ChoreRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Chore management (API.md §8.5; US-20, US-21, US-24, FR-CHORE-01, FR-CHORE-08). */
@Service
public class ChoreService {

    private final ChoreRepository chores;
    private final ChoreOccurrences occurrences;
    private final HouseholdDirectory directory;
    private final HouseholdTime householdTime;

    ChoreService(ChoreRepository chores, ChoreOccurrences occurrences, HouseholdDirectory directory,
                 HouseholdTime householdTime) {
        this.chores = chores;
        this.occurrences = occurrences;
        this.directory = directory;
        this.householdTime = householdTime;
    }

    /** Management list, sorted by title; optionally only active or paused chores. */
    @Transactional(readOnly = true)
    public List<ChoreView> list(HouseholdContext context, Boolean active) {
        UUID householdId = context.requireHouseholdId();
        List<Chore> found = active == null ? chores.findByHouseholdIdOrderByTitleAsc(householdId)
                : chores.findByHouseholdIdAndActiveOrderByTitleAsc(householdId, active);
        MemberRefs refs = MemberRefs.of(directory, householdId);
        return found.stream().map(chore -> view(chore, context, refs)).toList();
    }

    /** Any member may create a chore; occurrences for the next 7 days are generated at once. */
    @Transactional
    public ChoreView create(HouseholdContext context, ChoreChanges changes) {
        UUID householdId = context.requireHouseholdId();
        LocalDate today = householdTime.today(householdId);
        MemberRefs refs = MemberRefs.of(directory, householdId);
        UUID assignee = changes.assigneeUserId() == null ? null : changes.assigneeUserId().orElse(null);
        validate(changes.recurrence(), assignee, refs);

        Chore chore = new Chore(householdId, context.userId(), changes.title());
        chore.changeCategory(changes.category() == null ? ChoreCategory.OTHER : changes.category());
        chore.changeRecurrence(changes.recurrence());
        chore.changeStartDate(changes.startDate() == null ? today : changes.startDate());
        chore.changeDueTime(changes.dueTime() == null ? null : changes.dueTime().orElse(null));
        chore.assignTo(assignee);
        chore.setActive(changes.active() == null || changes.active());
        chores.saveAndFlush(chore);
        occurrences.generate(chore, today, householdTime.zone(householdId));
        return view(chore, context, refs);
    }

    @Transactional(readOnly = true)
    public ChoreView get(HouseholdContext context, UUID choreId) {
        Chore chore = load(context, choreId);
        return view(chore, context, MemberRefs.of(directory, chore.getHouseholdId()));
    }

    /** Edit, reassign, pause or resume; future pending occurrences are regenerated. */
    @Transactional
    public ChoreView update(HouseholdContext context, UUID choreId, ChoreChanges changes, int version) {
        Chore chore = load(context, choreId);
        MemberRefs refs = MemberRefs.of(directory, chore.getHouseholdId());
        if (chore.getVersion() != version) {
            throw ConflictException.staleVersion(view(chore, context, refs));
        }
        Recurrence recurrence = changes.recurrence() == null ? chore.getRecurrence() : changes.recurrence();
        UUID assignee = changes.assigneeUserId() == null
                ? chore.getAssigneeUserId().orElse(null) : changes.assigneeUserId().orElse(null);
        validate(recurrence, changes.assigneeUserId() == null ? null : assignee, refs);

        if (changes.title() != null) {
            chore.rename(changes.title());
        }
        if (changes.category() != null) {
            chore.changeCategory(changes.category());
        }
        chore.changeRecurrence(recurrence);
        if (changes.startDate() != null) {
            chore.changeStartDate(changes.startDate());
        }
        if (changes.dueTime() != null) {
            chore.changeDueTime(changes.dueTime().orElse(null));
        }
        chore.assignTo(assignee);
        if (changes.active() != null) {
            chore.setActive(changes.active());
        }
        chores.saveAndFlush(chore);
        ZoneId zone = householdTime.zone(chore.getHouseholdId());
        occurrences.regenerate(chore, householdTime.today(chore.getHouseholdId()), zone);
        return view(chore, context, refs);
    }

    /** API.md §4.3: the Owner or the chore's creator; others get {@code 403 FORBIDDEN_ACTION}. */
    @Transactional
    public void delete(HouseholdContext context, UUID choreId) {
        Chore chore = load(context, choreId);
        if (!ChorePolicy.canDelete(context, chore.getCreatedByUserId())) {
            throw new ForbiddenException(ErrorCode.FORBIDDEN_ACTION);
        }
        chores.delete(chore);
    }

    private ChoreView view(Chore chore, HouseholdContext context, MemberRefs refs) {
        return new ChoreView(chore.getId(), chore.getTitle(), chore.getCategory(), chore.getRecurrence(),
                chore.getStartDate(), chore.getDueTime(), refs.ref(chore.getAssigneeUserId().orElse(null)),
                refs.attribution(chore.getCreatedByUserId().orElse(null)), chore.isActive(),
                ChorePolicy.canDelete(context, chore.getCreatedByUserId()), chore.getVersion());
    }

    private Chore load(HouseholdContext context, UUID choreId) {
        return chores.findByIdAndHouseholdId(choreId, context.requireHouseholdId())
                .orElseThrow(NotFoundException::new);
    }

    /** Chores always repeat; an assignee must be a current member (API.md §7.4). */
    private static void validate(Recurrence recurrence, UUID newAssignee, MemberRefs refs) {
        List<FieldError> errors = new ArrayList<>();
        if (recurrence == null) {
            errors.add(new FieldError("recurrence", "REQUIRED", "Choose how often this chore repeats."));
        } else if (!recurrence.isRecurring()) {
            errors.add(new FieldError("recurrence.type", "INVALID_VALUE", "A chore must repeat."));
        } else {
            recurrence.invalidField().ifPresent(field -> errors.add(new FieldError("recurrence." + field,
                    "INVALID_VALUE", "This value doesn't match the repeat type.")));
        }
        if (newAssignee != null && !refs.isMember(newAssignee)) {
            errors.add(new FieldError("assigneeUserId", "INVALID_VALUE", "Choose a current household member."));
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

}
