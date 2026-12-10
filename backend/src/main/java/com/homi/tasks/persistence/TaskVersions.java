package com.homi.tasks.persistence;

import com.homi.tasks.domain.Task;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Component;

/** Moves a task's optimistic-lock version when only its steps (separate rows) changed. */
@Component
public class TaskVersions {

    private final EntityManager entityManager;

    TaskVersions(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    /** Increments {@code version} now, failing with an optimistic-lock error if it changed meanwhile. */
    public void forceIncrement(Task task) {
        entityManager.lock(task, LockModeType.PESSIMISTIC_FORCE_INCREMENT);
    }
}
