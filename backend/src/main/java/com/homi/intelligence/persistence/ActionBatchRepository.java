package com.homi.intelligence.persistence;

import com.homi.intelligence.domain.ActionBatch;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Action batches are household data: every lookup is scoped by household (DATABASE.md §8.3). */
public interface ActionBatchRepository extends JpaRepository<ActionBatch, UUID> {

    /** Locks the batch so two concurrent undo requests cannot both reverse it. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from ActionBatch b where b.id = :id and b.householdId = :householdId")
    Optional<ActionBatch> findForUndo(@Param("id") UUID id, @Param("householdId") UUID householdId);
}
