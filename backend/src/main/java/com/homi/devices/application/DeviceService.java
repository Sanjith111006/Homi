package com.homi.devices.application;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;
import com.homi.common.error.ConflictException;
import com.homi.common.error.ErrorCode;
import com.homi.common.error.FieldError;
import com.homi.common.error.HomiException;
import com.homi.common.error.NotFoundException;
import com.homi.common.error.ValidationException;
import com.homi.common.web.PageResponse;
import com.homi.common.web.UserRef;
import com.homi.devices.domain.Device;
import com.homi.devices.domain.DeviceSchedule;
import com.homi.devices.domain.DeviceStateLogEntry;
import com.homi.devices.domain.DeviceStateSource;
import com.homi.devices.domain.DeviceType;
import com.homi.devices.persistence.DeviceRepository;
import com.homi.devices.persistence.DeviceScheduleRepository;
import com.homi.devices.persistence.DeviceStateLogRepository;
import com.homi.household.application.HouseholdDirectory;
import com.homi.household.application.HouseholdTime;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Simulated smart-home devices and their schedules (PRD D1, ADR 0010; API.md §8.10). MEMBER level:
 * every member of the household sees and controls every device. No real hardware is contacted.
 */
@Service
public class DeviceService {

    private final DeviceRepository devices;
    private final DeviceScheduleRepository schedules;
    private final DeviceStateLogRepository log;
    private final HouseholdDirectory directory;
    private final HouseholdTime householdTime;
    private final Clock clock;

    DeviceService(DeviceRepository devices, DeviceScheduleRepository schedules, DeviceStateLogRepository log,
                  HouseholdDirectory directory, HouseholdTime householdTime, Clock clock) {
        this.devices = devices;
        this.schedules = schedules;
        this.log = log;
        this.directory = directory;
        this.householdTime = householdTime;
        this.clock = clock;
    }

    /** API.md §7.7 {@code Device}; {@code simulated} is always true in the MVP. */
    public record DeviceView(UUID id, String name, DeviceType type, String room, boolean isOn,
                             Instant lastChangedAt, UserRef lastChangedBy, boolean simulated) {
    }

    /** API.md §7.7 {@code DeviceSchedule}; {@code weekdays} in Monday-first order. */
    public record ScheduleView(UUID id, boolean turnOn, LocalTime timeOfDay, List<DayOfWeek> weekdays,
                               boolean active, Instant nextRunAt) {
    }

    /** One entry of {@code GET /devices/{id}/log}. {@code user} is null for a schedule. */
    @Schema(name = "DeviceLogEntry")
    public record LogEntryView(@JsonProperty("isOn") boolean isOn, DeviceStateSource source, @Nullable UserRef user,
                               Instant createdAt) {
    }

    /** Fields of a schedule; on update, null fields are left unchanged. */
    public record ScheduleFields(Boolean turnOn, LocalTime timeOfDay, Set<DayOfWeek> weekdays, Boolean active) {
    }

    @Transactional(readOnly = true)
    public List<DeviceView> list(UUID householdId) {
        Members members = members(householdId);
        return devices.findSorted(householdId).stream().map(device -> view(device, members)).toList();
    }

    @Transactional
    public DeviceView create(UUID householdId, String name, DeviceType type, String room) {
        String cleanName = clean(name, "name");
        String cleanRoom = clean(room, "room");
        requireUnique(householdId, cleanRoom, cleanName, null);
        Device device = devices.save(new Device(householdId, cleanName, type, cleanRoom));
        return view(device, members(householdId));
    }

    /** Rename or move; null fields are left unchanged. */
    @Transactional
    public DeviceView update(UUID householdId, UUID deviceId, String name, String room) {
        Device device = find(householdId, deviceId);
        String newName = name == null ? device.getName() : clean(name, "name");
        String newRoom = room == null ? device.getRoom() : clean(room, "room");
        requireUnique(householdId, newRoom, newName, device.getId());
        device.rename(newName);
        device.moveTo(newRoom);
        return view(device, members(householdId));
    }

    /** Schedules and the log go with it ({@code ON DELETE CASCADE}). */
    @Transactional
    public void delete(UUID householdId, UUID deviceId) {
        devices.delete(find(householdId, deviceId));
    }

    /** US-81: turns the device on or off and logs the change. Setting the current state changes nothing. */
    @Transactional
    public DeviceView setState(UUID householdId, UUID userId, UUID deviceId, boolean on) {
        Device device = find(householdId, deviceId);
        Instant now = clock.instant();
        if (device.switchTo(on, userId, now)) {
            log.save(new DeviceStateLogEntry(device, DeviceStateSource.USER, userId, now));
        }
        return view(device, members(householdId));
    }

    @Transactional(readOnly = true)
    public PageResponse<LogEntryView> log(UUID householdId, UUID deviceId, int page, int size) {
        find(householdId, deviceId);
        Members members = members(householdId);
        return PageResponse.of(
                log.findByHouseholdIdAndDeviceIdOrderByCreatedAtDescIdAsc(householdId, deviceId,
                        PageRequest.of(page, size)),
                entry -> new LogEntryView(entry.isOn(), entry.getSource(),
                        entry.getUserId().map(members::ref).orElse(null), entry.getCreatedAt()));
    }

    @Transactional(readOnly = true)
    public List<ScheduleView> schedules(UUID householdId, UUID deviceId) {
        find(householdId, deviceId);
        return schedules.findByHouseholdIdAndDeviceIdOrderByTimeOfDayAscIdAsc(householdId, deviceId).stream()
                .map(DeviceService::view)
                .toList();
    }

    @Transactional
    public ScheduleView addSchedule(UUID householdId, UUID deviceId, ScheduleFields fields) {
        find(householdId, deviceId);
        if (fields.turnOn() == null) {
            throw ValidationException.ofField("turnOn", "REQUIRED", "This field is required.");
        }
        if (fields.timeOfDay() == null) {
            throw ValidationException.ofField("timeOfDay", "REQUIRED", "This field is required.");
        }
        requireWeekdays(fields.weekdays());
        if (schedules.countByHouseholdIdAndDeviceId(householdId, deviceId) >= DeviceSchedule.MAX_PER_DEVICE) {
            throw new ConflictException(ErrorCode.INVALID_STATE, "A device can have up to 10 schedules.");
        }
        DeviceSchedule schedule = new DeviceSchedule(householdId, deviceId, fields.turnOn(), fields.timeOfDay(),
                fields.weekdays(), fields.active() == null || fields.active(), householdTime.zone(householdId),
                clock.instant());
        return view(schedules.save(schedule));
    }

    @Transactional
    public ScheduleView updateSchedule(UUID householdId, UUID scheduleId, ScheduleFields fields) {
        DeviceSchedule schedule = schedules.findByIdAndHouseholdId(scheduleId, householdId)
                .orElseThrow(NotFoundException::new);
        if (fields.weekdays() != null) {
            requireWeekdays(fields.weekdays());
        }
        schedule.change(
                fields.turnOn() == null ? schedule.isTurnOn() : fields.turnOn(),
                fields.timeOfDay() == null ? schedule.getTimeOfDay() : fields.timeOfDay(),
                fields.weekdays() == null ? schedule.getWeekdays() : fields.weekdays(),
                fields.active() == null ? schedule.isActive() : fields.active(),
                householdTime.zone(householdId), clock.instant());
        return view(schedule);
    }

    @Transactional
    public void deleteSchedule(UUID householdId, UUID scheduleId) {
        schedules.delete(schedules.findByIdAndHouseholdId(scheduleId, householdId)
                .orElseThrow(NotFoundException::new));
    }

    /** Called by the schedule runner, in its transaction: applies one due schedule and moves it on. */
    void runSchedule(DeviceSchedule schedule, Instant now) {
        devices.findByIdAndHouseholdId(schedule.getDeviceId(), schedule.getHouseholdId()).ifPresent(device -> {
            if (device.switchTo(schedule.isTurnOn(), null, now)) {
                log.save(new DeviceStateLogEntry(device, DeviceStateSource.SCHEDULE, null, now));
            }
        });
        schedule.recompute(householdTime.zone(schedule.getHouseholdId()), now);
    }

    /** Local schedule times follow the household timezone (HouseholdTimezoneChanged). */
    void recomputeSchedules(UUID householdId) {
        ZoneId zone = householdTime.zone(householdId);
        Instant now = clock.instant();
        schedules.findByHouseholdIdAndActiveTrue(householdId).forEach(schedule -> schedule.recompute(zone, now));
    }

    private Device find(UUID householdId, UUID deviceId) {
        return devices.findByIdAndHouseholdId(deviceId, householdId).orElseThrow(NotFoundException::new);
    }

    private void requireUnique(UUID householdId, String room, String name, UUID exceptId) {
        // A random ID never matches, so "except" is a no-op for new devices.
        if (devices.existsDuplicate(householdId, room, name, exceptId == null ? new UUID(0, 0) : exceptId)) {
            throw new DuplicateDeviceException();
        }
    }

    private static String clean(String value, String field) {
        String trimmed = value == null ? "" : value.strip();
        if (trimmed.isEmpty()) {
            throw ValidationException.ofField(field, "REQUIRED", "This field is required.");
        }
        if (trimmed.length() > Device.MAX_NAME_LENGTH) {
            throw ValidationException.ofField(field, "TOO_LONG", "Use at most 40 characters.");
        }
        return trimmed;
    }

    private static void requireWeekdays(Set<DayOfWeek> weekdays) {
        if (weekdays == null || weekdays.isEmpty()) {
            throw ValidationException.ofField("weekdays", "REQUIRED", "Pick at least one day.");
        }
    }

    private static DeviceView view(Device device, Members members) {
        return new DeviceView(device.getId(), device.getName(), device.getType(), device.getRoom(), device.isOn(),
                device.getLastChangedAt().orElse(null),
                device.getLastChangedByUserId().map(members::ref).orElse(null), true);
    }

    private static ScheduleView view(DeviceSchedule schedule) {
        return new ScheduleView(schedule.getId(), schedule.isTurnOn(), schedule.getTimeOfDay(),
                schedule.getWeekdays().stream().sorted().toList(), schedule.isActive(),
                schedule.getNextRunAt().orElse(null));
    }

    private Members members(UUID householdId) {
        return new Members(directory.listMembers(householdId).stream()
                .collect(Collectors.toMap(HouseholdDirectory.MemberInfo::userId,
                        member -> UserRef.member(member.userId(), member.name(), member.colourIndex()),
                        (first, second) -> first)));
    }

    /** Current members by ID; anyone else is a "Former member" (DR-03). */
    private record Members(Map<UUID, UserRef> byId) {

        UserRef ref(UUID userId) {
            return byId.getOrDefault(userId, UserRef.former());
        }
    }

    /** {@code 409 DUPLICATE} naming the {@code name} field, as the device form expects. */
    static final class DuplicateDeviceException extends HomiException {

        DuplicateDeviceException() {
            super(ErrorCode.DUPLICATE, "This room already has a device with that name.");
        }

        @Override
        public List<FieldError> fieldErrors() {
            return List.of(new FieldError("name", "DUPLICATE", "This room already has a device with that name."));
        }
    }
}
