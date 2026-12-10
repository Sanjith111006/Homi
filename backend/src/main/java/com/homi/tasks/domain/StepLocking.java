package com.homi.tasks.domain;

import java.util.List;

/**
 * FR-TASK-05: a step is locked until every earlier step is done. Pure logic over the step
 * statuses in order.
 */
public final class StepLocking {

    private StepLocking() {
    }

    public static boolean isLocked(List<TaskStatus> statusesInOrder, int index) {
        if (statusesInOrder.get(index) == TaskStatus.DONE) {
            return false;
        }
        return statusesInOrder.subList(0, index).stream().anyMatch(status -> status != TaskStatus.DONE);
    }

    /** Index of the first step that is not done, or -1 when all are done. */
    public static int firstOpen(List<TaskStatus> statusesInOrder) {
        for (int i = 0; i < statusesInOrder.size(); i++) {
            if (statusesInOrder.get(i) != TaskStatus.DONE) {
                return i;
            }
        }
        return -1;
    }
}
