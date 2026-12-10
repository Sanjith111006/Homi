package com.homi.accounts.application;

import com.homi.accounts.domain.User;
import com.homi.accounts.persistence.UserRepository;
import com.homi.common.security.UserAccountLookup;
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implements {@link UserDirectory} for other modules and the authentication filter's user check. */
@Service
@Transactional(readOnly = true)
class UserDirectoryService implements UserDirectory, UserAccountLookup {

    private final UserRepository users;

    UserDirectoryService(UserRepository users) {
        this.users = users;
    }

    @Override
    public Map<UUID, String> findNames(Collection<UUID> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return users.findAllById(userIds).stream().collect(Collectors.toMap(User::getId, User::getName));
    }

    @Override
    public boolean exists(UUID userId) {
        return users.existsById(userId);
    }
}
