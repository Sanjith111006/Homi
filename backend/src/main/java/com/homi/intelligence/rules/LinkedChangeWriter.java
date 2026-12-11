package com.homi.intelligence.rules;

import com.homi.common.web.ActionBatchRecorder;
import com.homi.common.web.ActionBatchRecorder.RecordedChange;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Records a rule's change for the linked-change toast and undo (DESIGN §7.13). An event without
 * an action batch (an action that started none) still runs the rule; there is just nothing to undo.
 */
@Component
class LinkedChangeWriter {

    static final String SHOPPING_PATH = "/kitchen/shopping";
    static final String PANTRY_PATH = "/kitchen/pantry";

    /** DD4: 12-hour times such as "8:00 PM". */
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

    private final ActionBatchRecorder recorder;

    LinkedChangeWriter(ActionBatchRecorder recorder) {
        this.recorder = recorder;
    }

    void record(UUID actionBatchId, RecordedChange change) {
        if (actionBatchId != null) {
            recorder.record(actionBatchId, change);
        }
    }

    static String taskPath(UUID taskId) {
        return "/day/task/" + taskId;
    }

    static String time(LocalTime time) {
        return TIME.format(time);
    }
}
