package com.homi.devices.persistence;

import com.homi.devices.domain.Device;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Every query is scoped by household. */
public interface DeviceRepository extends JpaRepository<Device, UUID> {

    /** API.md §8.10: sorted by room, then name, ignoring case. */
    @Query("select d from Device d where d.householdId = :householdId "
            + "order by lower(d.room), lower(d.name), d.id")
    List<Device> findSorted(@Param("householdId") UUID householdId);

    Optional<Device> findByIdAndHouseholdId(UUID id, UUID householdId);

    /** The same name in the same room, case-insensitive ({@code uq_devices__household_id_room_name}). */
    @Query("select case when count(d) > 0 then true else false end from Device d where d.householdId = :householdId "
            + "and lower(d.room) = lower(:room) and lower(d.name) = lower(:name) and d.id <> :exceptId")
    boolean existsDuplicate(@Param("householdId") UUID householdId, @Param("room") String room,
                            @Param("name") String name, @Param("exceptId") UUID exceptId);
}
