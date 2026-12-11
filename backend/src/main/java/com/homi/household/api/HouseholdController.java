package com.homi.household.api;

import com.homi.common.security.HouseholdContext;
import com.homi.household.api.HouseholdRequests.CreateHouseholdRequest;
import com.homi.household.api.HouseholdRequests.DeleteHouseholdRequest;
import com.homi.household.api.HouseholdRequests.InviteCodeResponse;
import com.homi.household.api.HouseholdRequests.JoinHouseholdRequest;
import com.homi.household.api.HouseholdRequests.ReplaceStaplesRequest;
import com.homi.household.api.HouseholdRequests.TransferOwnershipRequest;
import com.homi.household.api.HouseholdRequests.UpdateHouseholdRequest;
import com.homi.household.application.HouseholdService;
import com.homi.household.application.PantryStapleService;
import com.homi.household.application.UpdateHouseholdCommand;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** API.md §8.3 Household. Rule toggles ({@code /household/rules}) belong to the intelligence module. */
@RestController
class HouseholdController {

    private final HouseholdService householdService;
    private final PantryStapleService stapleService;

    HouseholdController(HouseholdService householdService, PantryStapleService stapleService) {
        this.householdService = householdService;
        this.stapleService = stapleService;
    }

    @PostMapping("/api/v1/households")
    @ResponseStatus(HttpStatus.CREATED)
    HouseholdResponse create(HouseholdContext context, @Valid @RequestBody CreateHouseholdRequest request) {
        return HouseholdResponse.from(householdService.create(context, request.name(), request.timezone()));
    }

    @PostMapping("/api/v1/households/join")
    HouseholdResponse join(HouseholdContext context, @Valid @RequestBody JoinHouseholdRequest request) {
        return HouseholdResponse.from(householdService.join(context, request.inviteCode()));
    }

    @GetMapping("/api/v1/household")
    HouseholdResponse get(HouseholdContext context) {
        return HouseholdResponse.from(householdService.get(context));
    }

    @PatchMapping("/api/v1/household")
    HouseholdResponse update(HouseholdContext context, @Valid @RequestBody UpdateHouseholdRequest request) {
        UpdateHouseholdCommand command = new UpdateHouseholdCommand(request.name(), request.timezone(),
                request.dietaryPreference(), request.preferredCuisines(), request.version());
        return HouseholdResponse.from(householdService.update(context, command));
    }

    @PostMapping("/api/v1/household/invite-code/regenerate")
    InviteCodeResponse regenerateInviteCode(HouseholdContext context) {
        return new InviteCodeResponse(householdService.regenerateInviteCode(context));
    }

    @DeleteMapping("/api/v1/household/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeMember(HouseholdContext context, @PathVariable UUID userId) {
        householdService.removeMember(context, userId);
    }

    @PostMapping("/api/v1/household/transfer-ownership")
    HouseholdResponse transferOwnership(HouseholdContext context,
                                        @Valid @RequestBody TransferOwnershipRequest request) {
        return HouseholdResponse.from(householdService.transferOwnership(context, request.userId()));
    }

    @PostMapping("/api/v1/household/leave")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void leave(HouseholdContext context) {
        householdService.leave(context);
    }

    @DeleteMapping("/api/v1/household")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(HouseholdContext context, @Valid @RequestBody DeleteHouseholdRequest request) {
        householdService.delete(context, request.confirmName());
    }

    /** FR-COOK-04: any member may read the staples. */
    @GetMapping("/api/v1/household/pantry-staples")
    List<StapleResponse> pantryStaples(HouseholdContext context) {
        return stapleService.list(context).stream().map(StapleResponse::from).toList();
    }

    /** Owner only: replaces the whole list. */
    @PutMapping("/api/v1/household/pantry-staples")
    List<StapleResponse> replacePantryStaples(HouseholdContext context,
                                              @Valid @RequestBody ReplaceStaplesRequest request) {
        return stapleService.replace(context, request.ingredientIds()).stream().map(StapleResponse::from).toList();
    }
}
