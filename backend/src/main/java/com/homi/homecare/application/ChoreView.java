package com.homi.homecare.application;

import com.homi.common.time.Recurrence;
import com.homi.common.web.UserRef;
import com.homi.homecare.domain.ChoreCategory;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/** API.md §7.4 {@code Chore}. {@code canDelete} is a convenience flag; the server re-checks. */
public record ChoreView(UUID id, String title, ChoreCategory category, Recurrence recurrence, LocalDate startDate,
                        LocalTime dueTime, UserRef assignee, UserRef createdBy, boolean active, boolean canDelete,
                        int version) {
}
