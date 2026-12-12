package com.homi.devices.api;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.homi.common.error.ValidationException;
import com.homi.common.security.HouseholdContext;
import com.homi.common.web.PageResponse;
import com.homi.common.web.RecurrenceDto.Weekday;
import com.homi.common.web.UserRef;
import com.homi.devices.application.DeviceService;
import com.homi.devices.application.DeviceService.DeviceView;
import com.homi.devices.application.DeviceService.LogEntryView;
import com.homi.devices.application.DeviceService.ScheduleFields;
import com.homi.devices.application.DeviceService.ScheduleView;
import com.homi.devices.domain.DeviceType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** API.md §8.10 Smart Home (simulated, PRD D1). All endpoints are MEMBER level. */
@RestController
@RequestMapping("/api/v1")
class DeviceController {

    static final int MAX_PAGE_SIZE = 100;

    private final DeviceService devices;

    DeviceController(DeviceService devices) {
        this.devices = devices;
    }

    @GetMapping("/devices")
    List<DeviceResponse> list(HouseholdContext context) {
        return devices.list(context.requireHouseholdId()).stream().map(DeviceResponse::from).toList();
    }

    @PostMapping("/devices")
    @ResponseStatus(HttpStatus.CREATED)
    DeviceResponse create(HouseholdContext context, @Valid @RequestBody CreateDeviceRequest request) {
        return DeviceResponse.from(devices.create(context.requireHouseholdId(), request.name(), request.type(),
                request.room()));
    }

    @PatchMapping("/devices/{id}")
    DeviceResponse update(HouseholdContext context, @PathVariable UUID id,
                          @Valid @RequestBody UpdateDeviceRequest request) {
        return DeviceResponse.from(devices.update(context.requireHouseholdId(), id, request.name(), request.room()));
    }

    @DeleteMapping("/devices/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(HouseholdContext context, @PathVariable UUID id) {
        devices.delete(context.requireHouseholdId(), id);
    }

    @PostMapping("/devices/{id}/state")
    DeviceResponse setState(HouseholdContext context, @PathVariable UUID id,
                            @Valid @RequestBody StateRequest request) {
        return DeviceResponse.from(devices.setState(context.requireHouseholdId(), context.userId(), id,
                request.isOn()));
    }

    @GetMapping("/devices/{id}/log")
    PageResponse<LogEntryView> log(HouseholdContext context, @PathVariable UUID id,
                                   @RequestParam(defaultValue = "0") int page,
                                   @RequestParam(defaultValue = "50") int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw ValidationException.ofField(page < 0 ? "page" : "size", "OUT_OF_RANGE",
                    "This value is out of range.");
        }
        return devices.log(context.requireHouseholdId(), id, page, size);
    }

    @GetMapping("/devices/{id}/schedules")
    List<ScheduleResponse> schedules(HouseholdContext context, @PathVariable UUID id) {
        return devices.schedules(context.requireHouseholdId(), id).stream().map(ScheduleResponse::from).toList();
    }

    @PostMapping("/devices/{id}/schedules")
    @ResponseStatus(HttpStatus.CREATED)
    ScheduleResponse addSchedule(HouseholdContext context, @PathVariable UUID id,
                                 @Valid @RequestBody ScheduleRequest request) {
        return ScheduleResponse.from(devices.addSchedule(context.requireHouseholdId(), id, request.toFields()));
    }

    @PatchMapping("/device-schedules/{id}")
    ScheduleResponse updateSchedule(HouseholdContext context, @PathVariable UUID id,
                                    @Valid @RequestBody ScheduleRequest request) {
        return ScheduleResponse.from(devices.updateSchedule(context.requireHouseholdId(), id, request.toFields()));
    }

    @DeleteMapping("/device-schedules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteSchedule(HouseholdContext context, @PathVariable UUID id) {
        devices.deleteSchedule(context.requireHouseholdId(), id);
    }

    record CreateDeviceRequest(@NotBlank @Size(max = 40) String name, @NotNull DeviceType type,
                               @NotBlank @Size(max = 40) String room) {
    }

    record UpdateDeviceRequest(@Size(min = 1, max = 40) String name, @Size(min = 1, max = 40) String room) {
    }

    @Schema(name = "DeviceStateRequest")
    record StateRequest(@JsonProperty("isOn") @NotNull Boolean isOn) {
    }

    /** Create needs {@code turnOn}, {@code timeOfDay} and {@code weekdays}; the service checks them. */
    @Schema(name = "DeviceScheduleRequest")
    record ScheduleRequest(Boolean turnOn, @JsonFormat(pattern = "HH:mm") LocalTime timeOfDay,
                           @Size(max = 7) List<Weekday> weekdays, Boolean active) {

        ScheduleFields toFields() {
            Set<DayOfWeek> days = weekdays == null ? null
                    : weekdays.stream().map(day -> DayOfWeek.of(day.ordinal() + 1)).collect(Collectors.toSet());
            return new ScheduleFields(turnOn, timeOfDay, days, active);
        }
    }

    /** API.md §7.7 {@code Device}. */
    @Schema(name = "Device")
    record DeviceResponse(UUID id, String name, DeviceType type, String room, @JsonProperty("isOn") boolean isOn,
                          @Nullable Instant lastChangedAt, @Nullable UserRef lastChangedBy, boolean simulated) {

        static DeviceResponse from(DeviceView view) {
            return new DeviceResponse(view.id(), view.name(), view.type(), view.room(), view.isOn(),
                    view.lastChangedAt(), view.lastChangedBy(), view.simulated());
        }
    }

    /** API.md §7.7 {@code DeviceSchedule}: {@code timeOfDay} as {@code HH:mm}, weekdays {@code MON}…{@code SUN}. */
    @Schema(name = "DeviceSchedule")
    record ScheduleResponse(UUID id, boolean turnOn, @JsonFormat(pattern = "HH:mm") LocalTime timeOfDay,
                            List<Weekday> weekdays, boolean active, @Nullable Instant nextRunAt) {

        static ScheduleResponse from(ScheduleView view) {
            return new ScheduleResponse(view.id(), view.turnOn(), view.timeOfDay(),
                    view.weekdays().stream().map(day -> Weekday.values()[day.getValue() - 1]).toList(),
                    view.active(), view.nextRunAt());
        }
    }
}
