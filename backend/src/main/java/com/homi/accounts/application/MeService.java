package com.homi.accounts.application;

import com.homi.accounts.domain.User;
import com.homi.accounts.persistence.UserRepository;
import com.homi.common.error.UnauthorizedException;
import com.homi.common.error.ErrorCode;
import com.homi.common.security.HouseholdContext;
import java.time.LocalTime;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Current user profile and preferences (API.md §8.2, US-07). */
@Service
public class MeService {

    private final UserRepository users;
    private final HouseholdMembershipReader memberships;

    MeService(UserRepository users, HouseholdMembershipReader memberships) {
        this.users = users;
        this.memberships = memberships;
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

    MeView toView(User user) {
        return new MeView(user.getId(), user.getName(), user.getEmail(), user.getBriefingTime(),
                memberships.findForUser(user.getId()).orElse(null));
    }

    private User load(UUID userId) {
        return users.findById(userId).orElseThrow(() -> new UnauthorizedException(ErrorCode.UNAUTHENTICATED));
    }
}
