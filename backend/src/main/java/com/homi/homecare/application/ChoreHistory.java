package com.homi.homecare.application;

import com.homi.common.web.PageResponse;
import com.homi.common.web.UserRef;
import java.util.List;

/** API.md §8.5 {@code GET /chores/history}: per-member counts and a page of finished occurrences. */
public record ChoreHistory(List<MemberSummary> summary, PageResponse<OccurrenceView> occurrences) {

    /** FR-CHORE-07: completions and missed chores per member in the window. */
    public record MemberSummary(UserRef member, long done, long missed) {
    }
}
