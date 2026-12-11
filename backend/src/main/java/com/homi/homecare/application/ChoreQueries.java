package com.homi.homecare.application;

import com.homi.homecare.domain.Chore;
import com.homi.homecare.domain.ChoreOccurrence;
import com.homi.homecare.domain.ChoreSchedule;
import com.homi.homecare.domain.OccurrenceStatus;
import com.homi.homecare.persistence.ChoreOccurrenceRepository;
import com.homi.homecare.persistence.ChoreRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implements {@link ChoreQueryService}. */
@Service
@Transactional(readOnly = true)
class ChoreQueries implements ChoreQueryService {

    /** Missed chores stay overdue for one more day (FR-CHORE-03), so look back one day. */
    private static final int OVERDUE_LOOKBACK_DAYS = 1;

    private final ChoreOccurrenceRepository occurrences;
    private final ChoreRepository chores;

    ChoreQueries(ChoreOccurrenceRepository occurrences, ChoreRepository chores) {
        this.occurrences = occurrences;
        this.chores = chores;
    }

    @Override
    public List<ChoreSummary> findDueToday(UUID householdId, UUID userId, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        return find(householdId, userId, today, today,
                occurrence -> occurrence.getStatus() == OccurrenceStatus.PENDING);
    }

    @Override
    public List<ChoreSummary> findOverdue(UUID householdId, UUID userId, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        return find(householdId, userId, today.minusDays(OVERDUE_LOOKBACK_DAYS), today, occurrence ->
                ChoreSchedule.isOverdue(occurrence.getStatus(), occurrence.getDueDate(), occurrence.getDueTime(), now));
    }

    @Override
    public List<ChoreSummary> findMissedOn(UUID householdId, UUID userId, LocalDate date) {
        return find(householdId, userId, date, date,
                occurrence -> occurrence.getStatus() == OccurrenceStatus.MISSED);
    }

    private List<ChoreSummary> find(UUID householdId, UUID userId, LocalDate from, LocalDate to,
                                    Predicate<ChoreOccurrence> condition) {
        List<ChoreOccurrence> found = occurrences.findByHouseholdIdAndDueDateBetween(householdId, from, to).stream()
                .filter(occurrence -> occurrence.getAssigneeUserId().map(userId::equals).orElse(false))
                .filter(condition)
                .toList();
        Set<UUID> choreIds = found.stream().map(ChoreOccurrence::getChoreId).collect(Collectors.toSet());
        Map<UUID, Chore> byId = choreIds.isEmpty() ? Map.of()
                : chores.findByHouseholdIdAndIdIn(householdId, choreIds).stream()
                        .collect(Collectors.toMap(Chore::getId, Function.identity()));
        return found.stream()
                .sorted(Comparator.comparing(ChoreOccurrence::getDueDate)
                        .thenComparing(ChoreOccurrence::getDueTime, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(occurrence -> new ChoreSummary(occurrence.getId(), occurrence.getChoreId(),
                        byId.get(occurrence.getChoreId()).getTitle(), occurrence.getDueDate(),
                        occurrence.getDueTime(), occurrence.getStatus().name()))
                .toList();
    }
}
