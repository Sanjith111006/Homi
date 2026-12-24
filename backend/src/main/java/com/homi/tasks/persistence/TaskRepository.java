package com.homi.tasks.persistence;

import com.homi.tasks.domain.Task;
import com.homi.tasks.domain.TaskStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Tasks are private: every query is scoped by household <b>and</b> user (DATABASE.md §8.3),
 * except the system jobs, which work per household.
 */
public interface TaskRepository extends JpaRepository<Task, UUID> {

    Optional<Task> findByIdAndHouseholdIdAndUserId(UUID id, UUID householdId, UUID userId);

    /** My Day (S8): tasks due on the date, undated tasks, and older pending tasks when asked. */
    @Query("""
            select t from Task t
            where t.householdId = :householdId and t.userId = :userId and t.parentTaskId is null
              and t.status <> com.homi.tasks.domain.TaskStatus.SKIPPED
              and (t.dueDate = :date
                   or t.dueDate is null
                   or (:includeOverdue = true and t.dueDate < :date
                       and t.status = com.homi.tasks.domain.TaskStatus.PENDING))""")
    List<Task> findForMyDay(@Param("householdId") UUID householdId, @Param("userId") UUID userId,
                            @Param("date") LocalDate date, @Param("includeOverdue") boolean includeOverdue);

    List<Task> findByParentTaskIdInOrderByStepOrderAsc(Collection<UUID> parentIds);

    List<Task> findByParentTaskIdOrderByStepOrderAsc(UUID parentId);

    List<Task> findByHouseholdIdAndUserIdAndSeriesIdAndDueDateGreaterThanEqual(UUID householdId, UUID userId,
                                                                               UUID seriesId, LocalDate from);

    List<Task> findByHouseholdIdAndUserIdAndSeriesId(UUID householdId, UUID userId, UUID seriesId);

    boolean existsBySeriesIdAndDueDate(UUID seriesId, LocalDate dueDate);

    /** Other timed tasks of the user on a date, for FR-INT-05 slot finding. */
    List<Task> findByHouseholdIdAndUserIdAndParentTaskIdIsNullAndDueDateAndDueTimeIsNotNullAndStatus(
            UUID householdId, UUID userId, LocalDate dueDate, TaskStatus status);

    /** Daily rollover: pending recurring occurrences of a household whose date has passed. */
    @Query("""
            select t from Task t
            where t.householdId = :householdId and t.parentTaskId is null and t.seriesId is not null
              and t.status = com.homi.tasks.domain.TaskStatus.PENDING and t.dueDate < :today
            order by t.seriesId, t.dueDate""")
    List<Task> findMissedRecurring(@Param("householdId") UUID householdId, @Param("today") LocalDate today);

    @Query("select max(t.dueDate) from Task t where t.seriesId = :seriesId")
    Optional<LocalDate> findLatestDueDate(@Param("seriesId") UUID seriesId);

    /** Tasks with a reminder, for recomputing {@code remind_at} after a timezone change. */
    List<Task> findByHouseholdIdAndRemindAtIsNotNull(UUID householdId);

    Optional<Task> findBySourceKey(String sourceKey);

    /** Pending reminders due now (index {@code ix_tasks__remind_at_pending}), oldest first. */
    @Query("""
            select t from Task t
            where t.remindAt <= :now and t.reminderSentAt is null
              and t.status = com.homi.tasks.domain.TaskStatus.PENDING
            order by t.remindAt""")
    List<Task> findDueReminders(@Param("now") Instant now, Pageable page);

    List<Task> findByHouseholdIdAndMealPlanId(UUID householdId, UUID mealPlanId);

    List<Task> findByHouseholdIdAndUserIdAndMealPlanIdIn(UUID householdId, UUID userId,
                                                         Collection<UUID> mealPlanIds);

    /** Pending top-level tasks of a user due on or before a date, for the query interface. */
    @Query("""
            select t from Task t
            where t.householdId = :householdId and t.userId = :userId and t.parentTaskId is null
              and t.status = com.homi.tasks.domain.TaskStatus.PENDING and t.dueDate <= :date""")
    List<Task> findPendingDueOnOrBefore(@Param("householdId") UUID householdId, @Param("userId") UUID userId,
                                        @Param("date") LocalDate date);

    /** Pending top-level tasks that have steps, for "next unlocked step" (FR-INT-03). */
    @Query("""
            select t from Task t
            where t.householdId = :householdId and t.userId = :userId and t.parentTaskId is null
              and t.status = com.homi.tasks.domain.TaskStatus.PENDING
              and exists (select 1 from Task s where s.parentTaskId = t.id)""")
    List<Task> findPendingWithSteps(@Param("householdId") UUID householdId, @Param("userId") UUID userId);

    /** DATABASE.md §5.1: a member's personal tasks are deleted when they leave the household. */
    @Modifying
    @Query("delete from Task t where t.householdId = :householdId and t.userId = :userId")
    int deleteByHouseholdIdAndUserId(@Param("householdId") UUID householdId, @Param("userId") UUID userId);
}
