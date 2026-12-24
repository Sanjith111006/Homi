package com.homi.household.application;

import com.homi.accounts.application.HouseholdDeparture;
import com.homi.accounts.application.UserDirectory;
import com.homi.common.error.ConflictException;
import com.homi.common.error.ErrorCode;
import com.homi.common.error.NotFoundException;
import com.homi.common.error.ValidationException;
import com.homi.common.security.HouseholdContext;
import com.homi.common.security.HouseholdRole;
import com.homi.household.domain.Cuisine;
import com.homi.household.domain.Household;
import com.homi.household.domain.HouseholdMember;
import com.homi.household.domain.HouseholdRules;
import com.homi.household.domain.InviteCodes;
import com.homi.household.domain.events.HouseholdTimezoneChanged;
import com.homi.household.domain.events.MemberJoined;
import com.homi.household.domain.events.MemberRemoved;
import com.homi.household.persistence.HouseholdMemberRepository;
import com.homi.household.persistence.HouseholdRepository;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.random.RandomGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Household use cases (API.md §8.3; US-03 to US-05, FR-HH-01 to FR-HH-07). Owner-only actions are
 * checked here, whatever the UI shows (ARCHITECTURE.md §9.4).
 *
 * <p>Staples are in {@link PantryStapleService}; the join notification is sent by the notifications
 * module; the rule toggle endpoints belong to intelligence, which saves through
 * {@link HouseholdRuleSettings}.
 */
@Service
public class HouseholdService implements HouseholdDeparture, HouseholdRuleSettings {

    private static final Logger log = LoggerFactory.getLogger(HouseholdService.class);
    private static final int INVITE_CODE_ATTEMPTS = 10;

    private final HouseholdRepository households;
    private final HouseholdMemberRepository members;
    private final UserDirectory userDirectory;
    private final PantryStapleService staples;
    private final ApplicationEventPublisher events;
    private final Clock clock;
    private final RandomGenerator random = new SecureRandom();

    HouseholdService(HouseholdRepository households, HouseholdMemberRepository members, UserDirectory userDirectory,
                     PantryStapleService staples, ApplicationEventPublisher events, Clock clock) {
        this.households = households;
        this.members = members;
        this.userDirectory = userDirectory;
        this.staples = staples;
        this.events = events;
        this.clock = clock;
    }

    /** US-03, FR-HH-02: the creator becomes Owner, and the default staples are added (FR-COOK-04). */
    @Transactional
    public HouseholdView create(HouseholdContext context, String name, String timezone) {
        requireNoHousehold(context);
        String zone = timezone == null ? HouseholdRules.DEFAULT_TIMEZONE : requireValidTimezone(timezone);
        Household household = new Household(name, zone, newUniqueInviteCode());
        // Take the colour before the insert, so a new household starts at version 0
        int ownerColour = household.takeNextColour();
        households.saveAndFlush(household);
        members.save(new HouseholdMember(context.userId(), household.getId(), HouseholdRole.OWNER, ownerColour,
                clock.instant()));
        staples.addDefaults(household.getId());
        log.info("Household {} created by user {}", household.getId(), context.userId());
        return view(household, context.userId());
    }

    /** US-04, FR-HH-03. */
    @Transactional
    public HouseholdView join(HouseholdContext context, String inviteCode) {
        requireNoHousehold(context);
        Household household = households.findByInviteCodeForUpdate(InviteCodes.normalise(inviteCode))
                .orElseThrow(() -> new NotFoundException(ErrorCode.INVITE_CODE_INVALID));
        if (members.countByHouseholdId(household.getId()) >= HouseholdRules.MAX_MEMBERS) {
            throw new ConflictException(ErrorCode.HOUSEHOLD_FULL);
        }
        members.save(new HouseholdMember(context.userId(), household.getId(), HouseholdRole.MEMBER,
                household.takeNextColour(), clock.instant()));
        events.publishEvent(new MemberJoined(household.getId(), context.userId()));
        log.info("User {} joined household {}", context.userId(), household.getId());
        return view(household, context.userId());
    }

    @Transactional(readOnly = true)
    public HouseholdView get(HouseholdContext context) {
        return view(loadHousehold(context.requireHouseholdId()), context.userId());
    }

    /** FR-HH-07, Owner only. Fails with {@code STALE_VERSION} if the household changed since it was read. */
    @Transactional
    public HouseholdView update(HouseholdContext context, UpdateHouseholdCommand command) {
        Household household = loadHousehold(context.requireOwnerHouseholdId());
        if (household.getVersion() != command.version()) {
            throw ConflictException.staleVersion(view(household, context.userId()));
        }
        if (command.name() != null) {
            household.rename(command.name());
        }
        boolean timezoneChanged = command.timezone() != null && !command.timezone().equals(household.getTimezone());
        if (timezoneChanged) {
            household.changeTimezone(requireValidTimezone(command.timezone()));
        }
        if (command.dietaryPreference() != null) {
            household.changeDietaryPreference(command.dietaryPreference().orElse(null));
        }
        if (command.preferredCuisines() != null) {
            household.changePreferredCuisines(requireUnique(command.preferredCuisines()));
        }
        if (timezoneChanged) {
            // After all changes, so listeners see the final settings and the version moves once
            events.publishEvent(new HouseholdTimezoneChanged(household.getId()));
        }
        households.saveAndFlush(household);
        return view(household, context.userId());
    }

    /** US-05, FR-HH-04: the old code stops working immediately. */
    @Transactional
    public String regenerateInviteCode(HouseholdContext context) {
        Household household = loadHousehold(context.requireOwnerHouseholdId());
        household.replaceInviteCode(newUniqueInviteCode());
        return household.getInviteCode();
    }

    /** US-05: the removed member loses access on their next request. */
    @Transactional
    public void removeMember(HouseholdContext context, UUID memberUserId) {
        UUID householdId = context.requireOwnerHouseholdId();
        if (memberUserId.equals(context.userId())) {
            throw new ConflictException(ErrorCode.INVALID_STATE, "You can't remove yourself.");
        }
        HouseholdMember member = members.findByHouseholdIdAndUserId(householdId, memberUserId)
                .orElseThrow(NotFoundException::new);
        remove(member);
        log.info("User {} removed from household {}", memberUserId, householdId);
    }

    /** FR-HH-04: the caller becomes a Member and the target becomes Owner. */
    @Transactional
    public HouseholdView transferOwnership(HouseholdContext context, UUID newOwnerUserId) {
        UUID householdId = context.requireOwnerHouseholdId();
        if (newOwnerUserId.equals(context.userId())) {
            throw new ConflictException(ErrorCode.INVALID_STATE, "You are already the Owner.");
        }
        HouseholdMember newOwner = members.findByHouseholdIdAndUserId(householdId, newOwnerUserId)
                .orElseThrow(NotFoundException::new);
        HouseholdMember currentOwner = members.findByHouseholdIdAndUserId(householdId, context.userId())
                .orElseThrow(NotFoundException::new);
        currentOwner.changeRole(HouseholdRole.MEMBER);
        // Flush the demotion first: uq_household_members__one_owner allows one Owner at a time
        members.saveAndFlush(currentOwner);
        newOwner.changeRole(HouseholdRole.OWNER);
        members.saveAndFlush(newOwner);
        log.info("Ownership of household {} transferred to user {}", householdId, newOwnerUserId);
        return view(loadHousehold(householdId), context.userId());
    }

    /** Members may leave; the Owner must transfer ownership first (API.md §4.3). */
    @Transactional
    public void leave(HouseholdContext context) {
        UUID householdId = context.requireHouseholdId();
        if (context.isOwner()) {
            throw new ConflictException(ErrorCode.OWNER_CANNOT_LEAVE);
        }
        HouseholdMember member = members.findByHouseholdIdAndUserId(householdId, context.userId())
                .orElseThrow(NotFoundException::new);
        remove(member);
    }

    /** FR-HH-06: the typed name must match exactly; all household data is deleted by cascade. */
    @Transactional
    public void delete(HouseholdContext context, String confirmName) {
        Household household = loadHousehold(context.requireOwnerHouseholdId());
        if (!household.getName().equals(confirmName)) {
            throw new ConflictException(ErrorCode.CONFIRMATION_MISMATCH);
        }
        deleteWithMembers(household);
        log.info("Household {} deleted by user {}", household.getId(), context.userId());
    }

    /** API5, DR-03: see {@link HouseholdDeparture}. */
    @Override
    @Transactional
    public void leaveForAccountDeletion(UUID userId) {
        Optional<HouseholdMember> found = members.findByUserId(userId);
        if (found.isEmpty()) {
            return;
        }
        HouseholdMember member = found.get();
        if (!member.isOwner()) {
            remove(member);
            return;
        }
        Household household = households.findByIdForUpdate(member.getHouseholdId()).orElseThrow(NotFoundException::new);
        if (members.countByHouseholdId(household.getId()) > 1) {
            throw new ConflictException(ErrorCode.OWNER_MUST_TRANSFER);
        }
        deleteWithMembers(household);
    }

    @Override
    @Transactional
    public void replaceDisabledRules(UUID householdId, Set<String> disabledRuleIds) {
        loadHousehold(householdId).replaceDisabledRules(disabledRuleIds);
    }

    /** Deletes the membership; listeners delete the member's personal data in the same transaction. */
    private void remove(HouseholdMember member) {
        members.delete(member);
        events.publishEvent(new MemberRemoved(member.getHouseholdId(), member.getUserId()));
    }

    /**
     * Everything else goes by cascade, but members leave first so that {@link MemberRemoved}
     * listeners can clean up outside the database: clothing photos are deleted after commit.
     */
    private void deleteWithMembers(Household household) {
        members.findByHouseholdIdOrderByJoinedAtAsc(household.getId()).forEach(this::remove);
        members.flush();
        households.delete(household);
    }

    private HouseholdView view(Household household, UUID currentUserId) {
        List<HouseholdMember> current = members.findByHouseholdIdOrderByJoinedAtAsc(household.getId());
        Map<UUID, String> names = userDirectory.findNames(current.stream().map(HouseholdMember::getUserId).toList());
        boolean currentUserIsOwner = current.stream()
                .anyMatch(member -> member.getUserId().equals(currentUserId) && member.isOwner());
        List<HouseholdView.Member> memberViews = current.stream()
                .map(member -> new HouseholdView.Member(member.getUserId(),
                        names.getOrDefault(member.getUserId(), ""), member.getRole(), member.getColourIndex(),
                        member.getJoinedAt(), member.getUserId().equals(currentUserId)))
                .toList();
        return new HouseholdView(household.getId(), household.getName(), household.getTimezone(),
                household.getDietaryPreference().orElse(null), household.getPreferredCuisines(),
                currentUserIsOwner ? household.getInviteCode() : null, memberViews, household.getVersion());
    }

    private Household loadHousehold(UUID householdId) {
        return households.findById(householdId).orElseThrow(NotFoundException::new);
    }

    private void requireNoHousehold(HouseholdContext context) {
        if (context.hasHousehold() || members.findByUserId(context.userId()).isPresent()) {
            throw new ConflictException(ErrorCode.ALREADY_IN_HOUSEHOLD);
        }
    }

    private String newUniqueInviteCode() {
        for (int attempt = 0; attempt < INVITE_CODE_ATTEMPTS; attempt++) {
            String code = InviteCodes.generate(random);
            if (!households.existsByInviteCode(code)) {
                return code;
            }
        }
        throw new IllegalStateException("Could not generate a unique invite code");
    }

    private static String requireValidTimezone(String timezone) {
        if (!HouseholdRules.isValidTimezone(timezone)) {
            throw ValidationException.ofField("timezone", "INVALID_VALUE", "Choose a valid timezone.");
        }
        return timezone;
    }

    private static List<Cuisine> requireUnique(List<Cuisine> cuisines) {
        if (cuisines.contains(null) || new HashSet<>(cuisines).size() != cuisines.size()) {
            throw ValidationException.ofField("preferredCuisines", "INVALID_VALUE", "Each cuisine can be chosen once.");
        }
        return cuisines;
    }
}
