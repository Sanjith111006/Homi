package com.homi.accounts.application;

import com.homi.accounts.domain.User;
import com.homi.accounts.persistence.UserRepository;
import com.homi.common.error.UnauthorizedException;
import com.homi.common.error.ErrorCode;
import com.homi.common.error.ValidationException;
import com.homi.common.security.HouseholdContext;
import java.time.LocalTime;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Current user profile and preferences (API.md §8.2, US-07). */
@Service
public class MeService {

    private static final Logger log = LoggerFactory.getLogger(MeService.class);

    private final UserRepository users;
    private final HouseholdMembershipReader memberships;
    private final HouseholdDeparture householdDeparture;
    private final PasswordEncoder passwordEncoder;

    MeService(UserRepository users, HouseholdMembershipReader memberships, HouseholdDeparture householdDeparture,
              PasswordEncoder passwordEncoder) {
        this.users = users;
        this.memberships = memberships;
        this.householdDeparture = householdDeparture;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public MeView getMe(HouseholdContext context) {
        return toView(load(context.userId()));
    }

    /** Partial update: a {@code null} argument leaves that field unchanged. */
    @Transactional
    public MeView updateMe(HouseholdContext context, String name, LocalTime briefingTime) {
        User user = load(context.userId());
        if (name != null) {
            user.rename(name);
        }
        if (briefingTime != null) {
            user.changeBriefingTime(briefingTime);
        }
        return toView(user);
    }

    /**
     * DR-03, ADR 0013: deletes the account and its personal data. Shared household data stays and
     * shows "Former member". An Owner with other members must transfer ownership first.
     */
    @Transactional
    public void deleteAccount(HouseholdContext context, String password) {
        User user = load(context.userId());
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw ValidationException.ofField("password", "INVALID_VALUE", "Password is incorrect.");
        }
        householdDeparture.leaveForAccountDeletion(user.getId());
        users.delete(user);
        log.info("Account {} deleted", user.getId());
    }

    MeView toView(User user) {
        return new MeView(user.getId(), user.getName(), user.getEmail(), user.getBriefingTime(),
                memberships.findForUser(user.getId()).orElse(null));
    }

    private User load(UUID userId) {
        return users.findById(userId).orElseThrow(() -> new UnauthorizedException(ErrorCode.UNAUTHENTICATED));
    }
}
