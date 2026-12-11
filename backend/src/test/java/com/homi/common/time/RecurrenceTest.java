package com.homi.common.time;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RecurrenceTest {

    // 2026-12-10 is a Thursday
    private static final LocalDate THURSDAY = LocalDate.of(2026, 12, 10);

    @Test
    void dailyAndEveryNDaysMoveByAFixedNumberOfDays_FR_TASK_03() {
        assertThat(Recurrence.daily().nextAfter(THURSDAY)).isEqualTo(THURSDAY.plusDays(1));
        assertThat(new Recurrence(RecurrenceType.EVERY_N_DAYS, null, null, 3).nextAfter(THURSDAY))
                .isEqualTo(THURSDAY.plusDays(3));
    }

    @Test
    void weeklyGoesToTheNextChosenWeekday_FR_TASK_03() {
        Recurrence monWed = new Recurrence(RecurrenceType.WEEKLY, Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
                null, null);

        assertThat(monWed.nextAfter(THURSDAY)).isEqualTo(LocalDate.of(2026, 12, 14));
        assertThat(monWed.nextAfter(LocalDate.of(2026, 12, 14))).isEqualTo(LocalDate.of(2026, 12, 16));
    }

    @Test
    void monthlyUsesTheLastDayOfShortMonths_FR_TASK_03() {
        Recurrence on31st = new Recurrence(RecurrenceType.MONTHLY, null, 31, null);

        assertThat(on31st.nextAfter(LocalDate.of(2027, 1, 31))).isEqualTo(LocalDate.of(2027, 2, 28));
        assertThat(on31st.nextAfter(LocalDate.of(2027, 2, 28))).isEqualTo(LocalDate.of(2027, 3, 31));
        assertThat(new Recurrence(RecurrenceType.MONTHLY, null, 15, null).nextAfter(THURSDAY))
                .isEqualTo(LocalDate.of(2026, 12, 15));
    }

    @Test
    void missedOccurrencesDoNotPileUp_FR_TASK_04() {
        LocalDate longAgo = THURSDAY.minusDays(10);

        assertThat(Recurrence.daily().nextOnOrAfter(longAgo, THURSDAY)).isEqualTo(THURSDAY);
        assertThat(new Recurrence(RecurrenceType.EVERY_N_DAYS, null, null, 4).nextOnOrAfter(longAgo, THURSDAY))
                .isEqualTo(THURSDAY.plusDays(2));
    }

    @Test
    void weekdaysRoundTripThroughTheDatabaseBitmask() {
        Recurrence weekend = new Recurrence(RecurrenceType.WEEKLY, Set.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
                null, null);

        assertThat(weekend.weekdayMask()).isEqualTo((short) (32 + 64));
        assertThat(Recurrence.weekdaysFromMask((short) 96)).containsExactlyInAnyOrder(DayOfWeek.SATURDAY,
                DayOfWeek.SUNDAY);
        assertThat(Recurrence.weekdaysFromMask((short) 1)).containsExactly(DayOfWeek.MONDAY);
    }

    @Test
    void reportsTheFieldThatDoesNotMatchTheType() {
        assertThat(new Recurrence(RecurrenceType.WEEKLY, Set.of(), null, null).invalidField()).contains("weekdays");
        assertThat(new Recurrence(RecurrenceType.MONTHLY, null, 32, null).invalidField()).contains("monthDay");
        assertThat(new Recurrence(RecurrenceType.EVERY_N_DAYS, null, null, 1).invalidField()).contains("intervalDays");
        assertThat(new Recurrence(RecurrenceType.DAILY, null, 5, null).invalidField()).contains("monthDay");
        assertThat(Recurrence.daily().invalidField()).isEmpty();
        assertThat(Recurrence.NONE.invalidField()).isEmpty();
    }

    @Test
    void occursOnMatchesTheRuleFromTheStartDate_FR_CHORE_02() {
        LocalDate start = THURSDAY;

        assertThat(Recurrence.daily().occursOn(start.minusDays(1), start)).isFalse();
        assertThat(Recurrence.daily().occursOn(start, start)).isTrue();
        Recurrence everyThree = new Recurrence(RecurrenceType.EVERY_N_DAYS, null, null, 3);
        assertThat(everyThree.occursOn(start.plusDays(3), start)).isTrue();
        assertThat(everyThree.occursOn(start.plusDays(4), start)).isFalse();
        Recurrence fridays = new Recurrence(RecurrenceType.WEEKLY, Set.of(DayOfWeek.FRIDAY), null, null);
        assertThat(fridays.occursOn(start.plusDays(1), start)).isTrue();
        assertThat(fridays.occursOn(start, start)).isFalse();
        Recurrence on31st = new Recurrence(RecurrenceType.MONTHLY, null, 31, null);
        assertThat(on31st.occursOn(LocalDate.of(2027, 2, 28), start)).isTrue();
        assertThat(on31st.occursOn(LocalDate.of(2027, 3, 30), start)).isFalse();
    }
}
