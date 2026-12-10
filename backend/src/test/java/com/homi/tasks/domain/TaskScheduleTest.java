package com.homi.tasks.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.Test;

class TaskScheduleTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 10);

    @Test
    void remindsBeforeTheDueTimeInTheHouseholdTimezone_US_15() {
        assertThat(TaskSchedule.remindAt(DAY, LocalTime.of(20, 0), 15, ZoneId.of("Asia/Kolkata")))
                .contains(Instant.parse("2026-12-10T14:15:00Z"));
        assertThat(TaskSchedule.remindAt(DAY, null, 15, ZoneId.of("Asia/Kolkata"))).isEmpty();
        assertThat(TaskSchedule.remindAt(DAY, LocalTime.NOON, null, ZoneId.of("Asia/Kolkata"))).isEmpty();
    }

    @Test
    void aPendingTaskIsOverdueOnceItsDateOrTimeHasPassed() {
        LocalDateTime now = DAY.atTime(13, 0);

        assertThat(TaskSchedule.isOverdue(TaskStatus.PENDING, DAY.minusDays(1), null, now)).isTrue();
        assertThat(TaskSchedule.isOverdue(TaskStatus.PENDING, DAY, LocalTime.of(12, 59), now)).isTrue();
        assertThat(TaskSchedule.isOverdue(TaskStatus.PENDING, DAY, LocalTime.of(13, 0), now)).isFalse();
        assertThat(TaskSchedule.isOverdue(TaskStatus.PENDING, DAY, null, now)).isFalse();
        assertThat(TaskSchedule.isOverdue(TaskStatus.DONE, DAY.minusDays(1), null, now)).isFalse();
        assertThat(TaskSchedule.isOverdue(TaskStatus.PENDING, null, null, now)).isFalse();
    }

    @Test
    void laterTodayPicksTheNextFreeHalfHourSlot_FR_INT_05() {
        assertThat(TaskSchedule.laterToday(LocalTime.of(13, 30), List.of())).contains(LocalTime.of(14, 0));
        assertThat(TaskSchedule.laterToday(LocalTime.of(13, 10), List.of())).contains(LocalTime.of(13, 30));
        assertThat(TaskSchedule.laterToday(LocalTime.of(13, 30), List.of(LocalTime.of(14, 10))))
                .contains(LocalTime.of(14, 30));
    }

    @Test
    void laterTodayIsEmptyWhenNoSlotEndsBy22_FR_INT_05() {
        assertThat(TaskSchedule.laterToday(LocalTime.of(21, 0), List.of())).contains(LocalTime.of(21, 30));
        assertThat(TaskSchedule.laterToday(LocalTime.of(21, 0), List.of(LocalTime.of(21, 45)))).isEmpty();
        assertThat(TaskSchedule.laterToday(LocalTime.of(21, 30), List.of())).isEmpty();
        assertThat(TaskSchedule.laterToday(LocalTime.of(23, 50), List.of())).isEmpty();
    }
}
