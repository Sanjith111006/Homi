package com.homi.homecare.application;

import com.homi.common.security.HouseholdContext;
import java.util.Optional;
import java.util.UUID;

/** Who may do what with chores (PRD §6.2, API.md §4.3, ARCHITECTURE.md §9.5). Pure checks. */
final class ChorePolicy {

    private ChorePolicy() {
    }

    /** Delete: the Owner, or the member who created the chore. */
    static boolean canDelete(HouseholdContext context, Optional<UUID> createdBy) {
        return context.isOwner() || createdBy.map(context.userId()::equals).orElse(false);
    }

    /** Complete, reopen, reschedule an occurrence: the Owner, the assignee, or anyone if unassigned (FR-CHORE-06). */
    static boolean canComplete(HouseholdContext context, Optional<UUID> assignee) {
        return context.isOwner() || assignee.map(context.userId()::equals).orElse(true);
    }
}
