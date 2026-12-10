package com.homi.pantry.persistence;

import java.util.UUID;

import com.homi.pantry.domain.PantryLogEntry;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PantryLogRepository extends JpaRepository<PantryLogEntry, UUID> {

    /** Newest first; served by {@code ix_pantry_log__pantry_item_id_created_at}. */
    Page<PantryLogEntry> findByHouseholdIdAndPantryItemIdOrderByCreatedAtDesc(UUID householdId, UUID pantryItemId,
            Pageable pageable);
}
