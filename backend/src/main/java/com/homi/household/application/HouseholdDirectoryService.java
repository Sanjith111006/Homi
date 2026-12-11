package com.homi.household.application;

import com.homi.accounts.application.HouseholdMembershipReader;
import com.homi.accounts.application.UserDirectory;
import com.homi.common.security.MembershipLookup;
import com.homi.household.domain.Cuisine;
import com.homi.household.domain.Diet;
import com.homi.household.domain.Household;
import com.homi.household.domain.HouseholdMember;
import com.homi.household.persistence.HouseholdMemberRepository;
import com.homi.household.persistence.HouseholdRepository;
import com.homi.household.persistence.PantryStapleStore;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Read-only membership queries: the {@link HouseholdDirectory} for other modules, the
 * authentication filter's {@link MembershipLookup}, and the {@code Me} membership for accounts.
 */
@Service
@Transactional(readOnly = true)
class HouseholdDirectoryService implements HouseholdDirectory, MembershipLookup, HouseholdMembershipReader {

    private final HouseholdRepository households;
    private final HouseholdMemberRepository members;
    private final UserDirectory userDirectory;
    private final PantryStapleStore staples;

    HouseholdDirectoryService(HouseholdRepository households, HouseholdMemberRepository members,
                              UserDirectory userDirectory, PantryStapleStore staples) {
        this.households = households;
        this.members = members;
        this.userDirectory = userDirectory;
        this.staples = staples;
    }

    @Override
    public Optional<HouseholdInfo> findHousehold(UUID householdId) {
        return households.findById(householdId).map(household -> new HouseholdInfo(
                household.getId(), household.getName(), household.getTimezone(),
                household.getDietaryPreference().map(Diet::name).orElse(null),
                household.getPreferredCuisines().stream().map(Cuisine::name).toList(),
                household.getDisabledRules()));
    }

    @Override
    public List<MemberInfo> listMembers(UUID householdId) {
        List<HouseholdMember> current = members.findByHouseholdIdOrderByJoinedAtAsc(householdId);
        Map<UUID, String> names = userDirectory.findNames(current.stream().map(HouseholdMember::getUserId).toList());
        return current.stream()
                .map(member -> new MemberInfo(member.getUserId(), names.getOrDefault(member.getUserId(), ""),
                        member.getRole(), member.getColourIndex()))
                .toList();
    }

    @Override
    public boolean isMember(UUID householdId, UUID userId) {
        return members.existsByHouseholdIdAndUserId(householdId, userId);
    }

    @Override
    public Set<UUID> stapleIngredientIds(UUID householdId) {
        return staples.findIngredientIds(householdId);
    }

    @Override
    public Map<UUID, String> listTimezones() {
        return households.findAll().stream()
                .collect(Collectors.toMap(Household::getId, Household::getTimezone));
    }

    @Override
    public Optional<MembershipLookup.Membership> findMembership(UUID userId) {
        return members.findByUserId(userId)
                .map(member -> new MembershipLookup.Membership(member.getHouseholdId(), member.getRole()));
    }

    @Override
    public Optional<HouseholdMembershipReader.Membership> findForUser(UUID userId) {
        return members.findByUserId(userId).flatMap(member -> households.findById(member.getHouseholdId())
                .map(household -> new HouseholdMembershipReader.Membership(household.getId(), household.getName(),
                        household.getTimezone(), member.getRole(), member.getColourIndex())));
    }
}
