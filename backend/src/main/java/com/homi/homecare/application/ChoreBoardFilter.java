package com.homi.homecare.application;

import com.homi.homecare.domain.ChoreCategory;
import com.homi.homecare.domain.OccurrenceStatus;
import java.util.Set;
import java.util.UUID;

/**
 * Filters of {@code GET /chore-occurrences} (API.md §8.5). Values within one filter are OR,
 * different filters are AND; an empty filter matches everything (API.md §6.3).
 *
 * @param me         include occurrences assigned to the current user
 * @param unassigned include unassigned occurrences
 */
public record ChoreBoardFilter(boolean me, boolean unassigned, Set<UUID> assignees, Set<OccurrenceStatus> statuses,
                               Set<ChoreCategory> categories) {

    boolean hasAssigneeFilter() {
        return me || unassigned || !assignees.isEmpty();
    }
}
