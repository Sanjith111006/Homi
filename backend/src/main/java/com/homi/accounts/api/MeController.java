package com.homi.accounts.api;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.homi.accounts.application.MeService;
import com.homi.common.security.HouseholdContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import java.time.LocalTime;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API.md §8.2 Me. Notification settings belong to the notifications module; {@code DELETE /me}
 * waits for decision API5.
 */
@RestController
@RequestMapping("/api/v1/me")
class MeController {

    private final MeService meService;

    MeController(MeService meService) {
        this.meService = meService;
    }

    @GetMapping
    MeResponse getMe(HouseholdContext context) {
        return MeResponse.from(meService.getMe(context));
    }

    @PatchMapping
    MeResponse updateMe(HouseholdContext context, @Valid @RequestBody UpdateMeRequest request) {
        return MeResponse.from(meService.updateMe(context, request.name(), request.briefingTime()));
    }

    /** Absent or {@code null} fields are left unchanged. */
    record UpdateMeRequest(
            @Size(min = 1, max = 80) String name,
            @JsonFormat(pattern = "HH:mm") LocalTime briefingTime) {
    }
}
