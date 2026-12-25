package com.homi.notifications.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalTime;
import org.junit.jupiter.api.Test;

class ReminderTextTest {

    @Test
    void showsThe12HourTime_ADR_0025() {
        assertThat(ReminderText.dueAt(LocalTime.of(20, 0))).isEqualTo("Due at 8:00 PM");
        assertThat(ReminderText.dueAt(LocalTime.of(9, 30))).isEqualTo("Due at 9:30 AM");
        assertThat(ReminderText.dueAt(LocalTime.NOON)).isEqualTo("Due at 12:00 PM");
        assertThat(ReminderText.dueAt(LocalTime.of(0, 5))).isEqualTo("Due at 12:05 AM");
    }
}
