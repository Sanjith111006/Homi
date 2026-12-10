package com.homi.tasks.domain;

import static com.homi.tasks.domain.TaskStatus.DONE;
import static com.homi.tasks.domain.TaskStatus.PENDING;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class StepLockingTest {

    @Test
    void onlyTheFirstOpenStepIsUnlocked_FR_TASK_05() {
        List<TaskStatus> laundry = List.of(DONE, PENDING, PENDING, PENDING);

        assertThat(StepLocking.isLocked(laundry, 0)).isFalse();
        assertThat(StepLocking.isLocked(laundry, 1)).isFalse();
        assertThat(StepLocking.isLocked(laundry, 2)).isTrue();
        assertThat(StepLocking.isLocked(laundry, 3)).isTrue();
        assertThat(StepLocking.firstOpen(laundry)).isEqualTo(1);
    }

    @Test
    void reportsNoOpenStepWhenAllAreDone() {
        assertThat(StepLocking.firstOpen(List.of(DONE, DONE))).isEqualTo(-1);
        assertThat(StepLocking.firstOpen(List.of())).isEqualTo(-1);
    }
}
