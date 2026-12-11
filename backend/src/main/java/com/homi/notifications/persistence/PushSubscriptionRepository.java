package com.homi.notifications.persistence;

import com.homi.notifications.domain.PushSubscription;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PushSubscriptionRepository extends JpaRepository<PushSubscription, UUID> {

    Optional<PushSubscription> findByFcmToken(String fcmToken);

    List<PushSubscription> findByUserId(UUID userId);

    boolean existsByUserId(UUID userId);
}
