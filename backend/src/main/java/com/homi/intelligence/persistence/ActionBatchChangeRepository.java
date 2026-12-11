package com.homi.intelligence.persistence;

import com.homi.intelligence.domain.ActionBatchChange;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Changes are always read through their batch, which is household-scoped (DATABASE.md §7.1 #39). */
public interface ActionBatchChangeRepository extends JpaRepository<ActionBatchChange, UUID> {

    long countByActionBatchId(UUID actionBatchId);

    List<ActionBatchChange> findByActionBatchIdOrderBySeqDesc(UUID actionBatchId);
}
