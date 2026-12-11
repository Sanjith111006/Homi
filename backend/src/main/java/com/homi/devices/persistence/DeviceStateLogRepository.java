package com.homi.devices.persistence;

import com.homi.devices.domain.DeviceStateLogEntry;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeviceStateLogRepository extends JpaRepository<DeviceStateLogEntry, UUID> {

    /** Newest first; served by {@code ix_device_state_log__device_id_created_at}. */
    Page<DeviceStateLogEntry> findByHouseholdIdAndDeviceIdOrderByCreatedAtDescIdAsc(UUID householdId, UUID deviceId,
                                                                                    Pageable pageable);
}
