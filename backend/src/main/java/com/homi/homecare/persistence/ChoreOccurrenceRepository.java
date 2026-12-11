package com.homi.homecare.persistence;

import com.homi.homecare.domain.ChoreOccurrence;
import com.homi.homecare.domain.OccurrenceStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Occurrences are shared household data: every query is scoped by household (DATABASE.md §8.3). */
public interface ChoreOccurrenceRepository extends JpaRepository<ChoreOccurrence, UUID> {

    Optional<ChoreOccurrence> findByIdAndHouseholdId(UUID id, UUID householdId);

    List<ChoreOccurrence> findByHouseholdIdAndDueDateBetween(UUID householdId, LocalDate from, LocalDate to);

    List<ChoreOccurrence> findByHouseholdIdAndDueDateAndStatus(UUID householdId, LocalDate dueDate,
                                                               OccurrenceStatus status);

    List<ChoreOccurrence> findByHouseholdIdAndChoreIdAndScheduledDateGreaterThanEqual(UUID householdId,
                                                                                    UUID choreId, LocalDate from);

    List<ChoreOccurrence> findByHouseholdIdAndStatusAndDueDateBefore(UUID householdId, OccurrenceStatus status,
                                                                    LocalDate before);

    List<ChoreOccurrence> findByHouseholdIdAndRemindAtIsNotNull(UUID householdId);

    boolean existsByChoreIdAndScheduledDate(UUID choreId, LocalDate scheduledDate);

    /** Pending "Chore due" reminders due now (index {@code ix_chore_occurrences__remind_at_pending}). */
    @Query("""
            select o from ChoreOccurrence o
            where o.remindAt <= :now and o.reminderSentAt is null
              and o.status = com.homi.homecare.domain.OccurrenceStatus.PENDING
            order by o.remindAt""")
    List<ChoreOccurrence> findDueReminders(@Param("now") Instant now, Pageable page);

    /** S13 history: finished (Done or Missed) occurrences in a date window, newest first. */
    @Query("""
            select o from ChoreOccurrence o
            where o.householdId = :householdId and o.dueDate between :from and :to
              and o.status in :statuses
            order by o.dueDate desc, o.dueTime desc nulls last""")
    Page<ChoreOccurrence> findHistory(@Param("householdId") UUID householdId, @Param("from") LocalDate from,
                                      @Param("to") LocalDate to,
                                      @Param("statuses") Collection<OccurrenceStatus> statuses, Pageable page);

    @Query("""
            select o from ChoreOccurrence o
            where o.householdId = :householdId and o.dueDate between :from and :to
              and o.status in :statuses""")
    List<ChoreOccurrence> findAllInWindow(@Param("householdId") UUID householdId, @Param("from") LocalDate from,
                                          @Param("to") LocalDate to,
                                          @Param("statuses") Collection<OccurrenceStatus> statuses);
}
