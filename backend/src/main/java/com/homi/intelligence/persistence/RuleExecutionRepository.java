package com.homi.intelligence.persistence;

import com.homi.intelligence.domain.RuleExecution;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** The rule execution log (FR-INT-02), scoped by household. */
public interface RuleExecutionRepository extends JpaRepository<RuleExecution, UUID> {

    List<RuleExecution> findByHouseholdIdOrderByCreatedAtDesc(UUID householdId);
}
