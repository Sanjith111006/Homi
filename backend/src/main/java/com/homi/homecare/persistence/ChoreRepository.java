package com.homi.homecare.persistence;

import com.homi.homecare.domain.Chore;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Chores are shared household data: every query is scoped by household (DATABASE.md §8.3). */
public interface ChoreRepository extends JpaRepository<Chore, UUID> {

    Optional<Chore> findByIdAndHouseholdId(UUID id, UUID householdId);

    List<Chore> findByHouseholdIdOrderByTitleAsc(UUID householdId);

    List<Chore> findByHouseholdIdAndActiveOrderByTitleAsc(UUID householdId, boolean active);

    List<Chore> findByHouseholdIdAndActiveTrue(UUID householdId);

    List<Chore> findByHouseholdIdAndIdIn(UUID householdId, Collection<UUID> ids);
}
