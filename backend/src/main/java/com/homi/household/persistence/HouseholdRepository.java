package com.homi.household.persistence;

import com.homi.household.domain.Household;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * The household's own ID is the scope here, so lookups by ID are scoped by definition; callers
 * always pass the ID from {@code HouseholdContext}.
 */
public interface HouseholdRepository extends JpaRepository<Household, UUID> {

    Optional<Household> findByInviteCode(String inviteCode);

    boolean existsByInviteCode(String inviteCode);

    /** Same lock as a join, so nobody can join while the household is being deleted. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from Household h where h.id = :id")
    Optional<Household> findByIdForUpdate(@Param("id") UUID id);

    /** Serialises joins so member count and colour assignment stay correct (PRD A3). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from Household h where h.inviteCode = :inviteCode")
    Optional<Household> findByInviteCodeForUpdate(@Param("inviteCode") String inviteCode);
}
