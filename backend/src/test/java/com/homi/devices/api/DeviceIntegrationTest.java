package com.homi.devices.api;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.homi.devices.application.DeviceScheduleRunner;
import com.homi.support.IntegrationTest;
import com.homi.support.TestApi.Household;
import com.homi.support.TestApi.Session;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * API.md §8.10 Smart Home (simulated, PRD D1). The clock starts on Thursday 10 December 2026 at
 * 13:30 in Asia/Kolkata (08:00 UTC).
 */
class DeviceIntegrationTest extends IntegrationTest {

    @Autowired
    private DeviceScheduleRunner runner;

    private Household household;
    private Session owner;
    private Session member;

    @BeforeEach
    void createHousehold() throws Exception {
        household = api.ownerWithHousehold("Asha", "Rao family");
        owner = household.owner();
        member = api.memberOf(household, "Ravi");
    }

    @Test
    void devicesAreSharedSortedAndUniquePerRoom_US_80() throws Exception {
        createDevice(owner, "Lamp", "LIGHT", "Living room");
        createDevice(member, "Fan", "FAN", "Bedroom");
        createDevice(owner, "AC", "AC", "Living room");

        mvc.perform(get("/api/v1/devices").with(member.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].name").value("Fan"))
                .andExpect(jsonPath("$[1].name").value("AC"))
                .andExpect(jsonPath("$[2].name").value("Lamp"))
                .andExpect(jsonPath("$[2].isOn").value(false))
                .andExpect(jsonPath("$[2].simulated").value(true))
                .andExpect(jsonPath("$[2].lastChangedBy").value(nullValue()));

        mvc.perform(api.asJson(post("/api/v1/devices"), member,
                        Map.of("name", " lamp ", "type", "PLUG", "room", "LIVING ROOM")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("name"));
        mvc.perform(api.asJson(post("/api/v1/devices"), member, Map.of("name", "", "type", "PLUG", "room", "Hall")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void otherHouseholdsCannotSeeOrControlDevices() throws Exception {
        String lamp = createDevice(owner, "Lamp", "LIGHT", "Hall");
        Session stranger = api.ownerWithHousehold("Kiran", "Other home").owner();

        mvc.perform(get("/api/v1/devices").with(stranger.auth())).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(api.asJson(post("/api/v1/devices/" + lamp + "/state"), stranger, Map.of("isOn", true)))
                .andExpect(status().isNotFound());
        mvc.perform(api.asJson(patch("/api/v1/devices/" + lamp), stranger, Map.of("name", "Mine")))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/devices/" + lamp + "/log").with(stranger.auth())).andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/devices/" + lamp).with(stranger.auth())).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/devices")).andExpect(status().isUnauthorized());
    }

    @Test
    void turningOnAndOffIsLogged_US_81() throws Exception {
        String lamp = createDevice(owner, "Lamp", "LIGHT", "Hall");

        mvc.perform(api.asJson(post("/api/v1/devices/" + lamp + "/state"), member, Map.of("isOn", true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isOn").value(true))
                .andExpect(jsonPath("$.lastChangedBy.name").value("Ravi"))
                .andExpect(jsonPath("$.lastChangedAt").value("2026-12-10T08:00:00Z"));
        // Setting the same state again is not a change.
        mvc.perform(api.asJson(post("/api/v1/devices/" + lamp + "/state"), owner, Map.of("isOn", true)))
                .andExpect(jsonPath("$.lastChangedBy.name").value("Ravi"));

        mvc.perform(get("/api/v1/devices/" + lamp + "/log").with(owner.auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].isOn").value(true))
                .andExpect(jsonPath("$.items[0].source").value("USER"))
                .andExpect(jsonPath("$.items[0].user.name").value("Ravi"));

        mvc.perform(api.asJson(patch("/api/v1/devices/" + lamp), owner, Map.of("room", "Porch")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.room").value("Porch"))
                .andExpect(jsonPath("$.name").value("Lamp"));
        mvc.perform(delete("/api/v1/devices/" + lamp).with(owner.auth())).andExpect(status().isNoContent());
    }

    @Test
    void aDeviceHasAtMostTenSchedules_US_82() throws Exception {
        String fan = createDevice(owner, "Fan", "FAN", "Bedroom");

        mvc.perform(api.asJson(post("/api/v1/devices/" + fan + "/schedules"), owner,
                        Map.of("turnOn", true, "timeOfDay", "19:00", "weekdays", List.of())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("weekdays"));
        for (int i = 0; i < 10; i++) {
            mvc.perform(api.asJson(post("/api/v1/devices/" + fan + "/schedules"), owner,
                            Map.of("turnOn", true, "timeOfDay", "19:0" + i, "weekdays", List.of("MON"))))
                    .andExpect(status().isCreated());
        }
        mvc.perform(api.asJson(post("/api/v1/devices/" + fan + "/schedules"), owner,
                        Map.of("turnOn", true, "timeOfDay", "20:00", "weekdays", List.of("MON"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATE"));
        mvc.perform(get("/api/v1/devices/" + fan + "/schedules").with(member.auth()))
                .andExpect(jsonPath("$", hasSize(10)))
                .andExpect(jsonPath("$[0].timeOfDay").value("19:00"))
                .andExpect(jsonPath("$[0].weekdays[0]").value("MON"))
                .andExpect(jsonPath("$[0].nextRunAt").value("2026-12-14T13:30:00Z"));
    }

    @Test
    void dueSchedulesSwitchTheDeviceOnceEvenWhenTheJobRunsTwice() throws Exception {
        String lamp = createDevice(owner, "Lamp", "LIGHT", "Hall");
        String schedule = api.read(mvc.perform(api.asJson(post("/api/v1/devices/" + lamp + "/schedules"), owner,
                                Map.of("turnOn", true, "timeOfDay", "14:00",
                                        "weekdays", List.of("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN"))))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.active").value(true))
                        .andExpect(jsonPath("$.nextRunAt").value("2026-12-10T08:30:00Z"))
                        .andReturn().getResponse())
                .get("id").asText();

        clock.set(Instant.parse("2026-12-10T08:31:00Z"));
        runner.run();
        runner.run();
        // The clock moved past the 15-minute access token, so both members refresh their session.
        Session current = api.refreshed(owner);
        Session currentMember = api.refreshed(member);

        mvc.perform(get("/api/v1/devices").with(current.auth()))
                .andExpect(jsonPath("$[0].isOn").value(true))
                .andExpect(jsonPath("$[0].lastChangedBy").value(nullValue()));
        mvc.perform(get("/api/v1/devices/" + lamp + "/log").with(current.auth()))
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].source").value("SCHEDULE"))
                .andExpect(jsonPath("$.items[0].user").value(nullValue()));
        mvc.perform(get("/api/v1/devices/" + lamp + "/schedules").with(current.auth()))
                .andExpect(jsonPath("$[0].nextRunAt").value("2026-12-11T08:30:00Z"));

        mvc.perform(api.asJson(patch("/api/v1/device-schedules/" + schedule), current, Map.of("active", false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.nextRunAt").value(nullValue()));
        mvc.perform(delete("/api/v1/device-schedules/" + schedule).with(currentMember.auth()))
                .andExpect(status().isNoContent());
    }

    private String createDevice(Session session, String name, String type, String room) throws Exception {
        return api.read(mvc.perform(api.asJson(post("/api/v1/devices"), session,
                                Map.of("name", name, "type", type, "room", room)))
                        .andExpect(status().isCreated())
                        .andReturn().getResponse())
                .get("id").asText();
    }
}
