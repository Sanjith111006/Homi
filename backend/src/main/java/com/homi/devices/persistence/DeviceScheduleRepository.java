package com.homi.devices.persistence;

import com.homi.devices.domain.DeviceSchedule;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

public interface DeviceScheduleRepository extends JpaRepository<DeviceSchedule, UUID> {

    List<DeviceSchedule> findByHouseholdIdAndDeviceIdOrderByTimeOfDayAscIdAsc(UUID householdId, UUID deviceId);

    Optional<DeviceSchedule> findByIdAndHouseholdId(UUID id, UUID householdId);

    long countByHouseholdIdAndDeviceId(UUID householdId, UUID deviceId);

    List<DeviceSchedule> findByHouseholdIdAndActiveTrue(UUID householdId);

    /**
     * Due schedules, locked and skipping rows another instance holds, so two runs never apply the
     * same schedule twice. Served by {@code ix_device_schedules__next_run_at}.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2"))
    @Query("select s from DeviceSchedule s where s.active = true and s.nextRunAt <= :now order by s.nextRunAt")
    List<DeviceSchedule> claimDue(@Param("now") Instant now, Pageable limit);
}
