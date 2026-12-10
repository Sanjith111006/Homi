package com.homi.household.persistence;

import com.homi.household.domain.HouseholdMember;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HouseholdMemberRepository extends JpaRepository<HouseholdMember, UUID> {

    Optional<HouseholdMember> findByUserId(UUID userId);

    Optional<HouseholdMember> findByHouseholdIdAndUserId(UUID householdId, UUID userId);

    List<HouseholdMember> findByHouseholdIdOrderByJoinedAtAsc(UUID householdId);

    long countByHouseholdId(UUID householdId);

    boolean existsByHouseholdIdAndUserId(UUID householdId, UUID userId);
}
