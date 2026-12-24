package com.homi.accounts.api;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.homi.accounts.application.MeService;
import com.homi.common.security.HouseholdContext;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalTime;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** API.md §8.2 Me. Notification settings belong to the notifications module. */
@RestController
@RequestMapping("/api/v1/me")
class MeController {

    private final MeService meService;
    private final RefreshCookies cookies;

    MeController(MeService meService, RefreshCookies cookies) {
        this.meService = meService;
        this.cookies = cookies;
    }

    @GetMapping
    MeResponse getMe(HouseholdContext context) {
        return MeResponse.from(meService.getMe(context));
    }

    @PatchMapping
    MeResponse updateMe(HouseholdContext context, @Valid @RequestBody UpdateMeRequest request) {
        return MeResponse.from(meService.updateMe(context, request.name(), request.briefingTime()));
    }

    @DeleteMapping
    @ApiResponse(responseCode = "204", description = "Account deleted; the homi_rt cookie is cleared")
    ResponseEntity<Void> deleteMe(HouseholdContext context, @Valid @RequestBody DeleteMeRequest request) {
        meService.deleteAccount(context, request.password());
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookies.clear()).build();
    }

    record DeleteMeRequest(@NotNull String password) {
    }

    /** Absent or {@code null} fields are left unchanged. */
    record UpdateMeRequest(
            @Size(min = 1, max = 80) String name,
            @JsonFormat(pattern = "HH:mm") LocalTime briefingTime) {
    }
}
