package com.homi.household.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.homi.household.domain.Cuisine;
import com.homi.household.domain.Diet;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Request bodies of API.md §8.3. */
final class HouseholdRequests {

    private HouseholdRequests() {
    }

    record CreateHouseholdRequest(@NotBlank @Size(min = 1, max = 60) String name, @Size(max = 64) String timezone) {
    }

    /** 6 characters, case-insensitive (US-04). */
    record JoinHouseholdRequest(@NotBlank @Pattern(regexp = "[A-Za-z0-9]{6}") String inviteCode) {
    }

    /**
     * Absent fields are unchanged. {@code dietaryPreference}: absent → unchanged, {@code null} → cleared.
     * Field-based (not a record) because Jackson fills absent record components with empty Optionals.
     */
    static class UpdateHouseholdRequest {

        @JsonProperty
        @Size(min = 1, max = 60)
        private String name;

        @JsonProperty
        @Size(max = 64)
        private String timezone;

        @JsonProperty
        private Optional<Diet> dietaryPreference;

        @JsonProperty
        @Size(max = 6)
        private List<Cuisine> preferredCuisines;

        @JsonProperty
        @NotNull
        private Integer version;

        String name() {
            return name;
        }

        String timezone() {
            return timezone;
        }

        Optional<Diet> dietaryPreference() {
            return dietaryPreference;
        }

        List<Cuisine> preferredCuisines() {
            return preferredCuisines;
        }

        Integer version() {
            return version;
        }
    }

    record TransferOwnershipRequest(@NotNull UUID userId) {
    }

    record DeleteHouseholdRequest(@NotNull String confirmName) {
    }

    record InviteCodeResponse(String inviteCode) {
    }

    /** 0–50 ingredient IDs; uniqueness and visibility are checked by the service. */
    record ReplaceStaplesRequest(@NotNull List<UUID> ingredientIds) {
    }
}
