package com.homi.accounts.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Request bodies of API.md §8.1. Password rules are checked by the service (API.md §3.5). */
final class AuthRequests {

    private AuthRequests() {
    }

    record SignupRequest(
            @NotBlank @Size(min = 1, max = 80) String name,
            @NotBlank @Size(max = 254) @Email String email,
            @NotNull String password) {
    }

    record LoginRequest(@NotBlank @Size(max = 254) String email, @NotNull String password) {
    }

    record ChangePasswordRequest(@NotNull String currentPassword, @NotNull String newPassword) {
    }
}
