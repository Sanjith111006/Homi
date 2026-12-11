package com.homi.homecare.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.homi.common.time.Recurrence;
import com.homi.common.time.RecurrenceType;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ChoreScheduleTest {

    // 2026-12-10 is a Thursday
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);

    @Test
    void generatesTodayAndTheNextSixDaysOnly_DATABASE_4_4() {
        assertThat(ChoreSchedule.datesToGenerate(Recurrence.daily(), TODAY.minusDays(30), TODAY))
                .hasSize(7)
                .startsWith(TODAY)
                .endsWith(TODAY.plusDays(6));
    }

    @Test
    void respectsTheStartDateAndTheRule() {
        assertThat(ChoreSchedule.datesToGenerate(Recurrence.daily(), TODAY.plusDays(5), TODAY))
                .containsExactly(TODAY.plusDays(5), TODAY.plusDays(6));
        Recurrence mondays = new Recurrence(RecurrenceType.WEEKLY, Set.of(DayOfWeek.MONDAY), null, null);
        assertThat(ChoreSchedule.datesToGenerate(mondays, TODAY, TODAY)).containsExactly(LocalDate.of(2026, 12, 14));
    }

    @Test
    void anOccurrenceIsMissedAfterItsDueDate_FR_CHORE_03() {
        assertThat(ChoreSchedule.openStatus(TODAY.minusDays(1), TODAY)).isEqualTo(OccurrenceStatus.MISSED);
        assertThat(ChoreSchedule.openStatus(TODAY, TODAY)).isEqualTo(OccurrenceStatus.PENDING);
    }

    @Test
    void missedAndPastDueOccurrencesAreOverdue() {
        var now = TODAY.atTime(13, 30);

        assertThat(ChoreSchedule.isOverdue(OccurrenceStatus.MISSED, TODAY.minusDays(1), null, now)).isTrue();
        assertThat(ChoreSchedule.isOverdue(OccurrenceStatus.PENDING, TODAY, LocalTime.of(9, 0), now)).isTrue();
        assertThat(ChoreSchedule.isOverdue(OccurrenceStatus.PENDING, TODAY, null, now)).isFalse();
        assertThat(ChoreSchedule.isOverdue(OccurrenceStatus.DONE, TODAY.minusDays(1), null, now)).isFalse();
    }

    @Test
    void remindsAtTheDueTimeInTheHouseholdTimezone() {
        assertThat(ChoreSchedule.remindAt(TODAY, LocalTime.of(18, 0), ZoneId.of("Asia/Kolkata")))
                .isEqualTo(Instant.parse("2026-12-10T12:30:00Z"));
        assertThat(ChoreSchedule.remindAt(TODAY, null, ZoneId.of("Asia/Kolkata"))).isNull();
    }
}
