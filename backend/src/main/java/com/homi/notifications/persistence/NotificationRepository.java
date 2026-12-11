package com.homi.notifications.persistence;

import com.homi.notifications.domain.Notification;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Notifications are private: every user-facing query is scoped by the recipient's user ID. */
public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    /**
     * Inserts unless a row with the same {@code dedupe_key} exists (FR-NOT-06, NFR-REL-01). Native
     * {@code ON CONFLICT DO NOTHING} so a duplicate never aborts the caller's transaction.
     *
     * @return 1 if inserted, 0 if it was a duplicate
     */
    @Modifying
    @Query(value = """
            INSERT INTO notifications (id, household_id, user_id, type, title, body, link_path, dedupe_key, created_at)
            VALUES (:id, :householdId, :userId, :type, :title, :body, :linkPath, :dedupeKey, :createdAt)
            ON CONFLICT (dedupe_key) DO NOTHING""", nativeQuery = true)
    int insertIfNew(@Param("id") UUID id, @Param("householdId") UUID householdId, @Param("userId") UUID userId,
                    @Param("type") String type, @Param("title") String title, @Param("body") String body,
                    @Param("linkPath") String linkPath, @Param("dedupeKey") String dedupeKey,
                    @Param("createdAt") Instant createdAt);

    Optional<Notification> findByIdAndUserId(UUID id, UUID userId);

    Page<Notification> findByUserIdOrderByCreatedAtDesc(UUID userId, Pageable page);

    Page<Notification> findByUserIdAndReadAtIsNullOrderByCreatedAtDesc(UUID userId, Pageable page);

    long countByUserIdAndReadAtIsNull(UUID userId);

    @Modifying
    @Query("update Notification n set n.readAt = :now where n.userId = :userId and n.readAt is null")
    int markAllRead(@Param("userId") UUID userId, @Param("now") Instant now);

    @Modifying
    @Query("delete from Notification n where n.householdId = :householdId and n.userId = :userId")
    int deleteByHouseholdIdAndUserId(@Param("householdId") UUID householdId, @Param("userId") UUID userId);

    @Modifying
    @Query("delete from Notification n where n.createdAt < :before")
    int deleteCreatedBefore(@Param("before") Instant before);
}
