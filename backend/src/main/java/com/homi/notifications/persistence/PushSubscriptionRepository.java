package com.homi.notifications.persistence;

import com.homi.notifications.domain.PushSubscription;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PushSubscriptionRepository extends JpaRepository<PushSubscription, UUID> {

    Optional<PushSubscription> findByFcmToken(String fcmToken);

    List<PushSubscription> findByUserId(UUID userId);

    boolean existsByUserId(UUID userId);

    @Modifying
    @Query("delete from PushSubscription s where s.lastUsedAt < :before")
    int deleteUnusedSince(@Param("before") Instant before);
}
