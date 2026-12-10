package com.homi.accounts.persistence;

import com.homi.accounts.domain.User;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Users are not household-owned data, so lookup by ID alone is allowed here (DATABASE.md §8.1). */
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String normalisedEmail);

    boolean existsByEmail(String normalisedEmail);
}
