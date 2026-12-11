package com.homi.intelligence.domain;

import com.homi.common.persistence.AssignedIdEntity;
import com.homi.common.web.ActionBatchRecorder.ChangeModule;
import com.homi.common.web.ActionBatchRecorder.ChangeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * DATABASE.md §4.10 {@code action_batch_changes}: one automatic change and what is needed to
 * reverse it. Undo runs the changes of a batch in reverse {@code seq} order.
 */
@Entity
@Table(name = "action_batch_changes")
public class ActionBatchChange extends AssignedIdEntity {

    public static final int MAX_SUMMARY_LENGTH = 200;

    @Column(name = "action_batch_id", nullable = false, updatable = false)
    private UUID actionBatchId;

    @Column(nullable = false, updatable = false)
    private short seq;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private ChangeModule module;

    @Enumerated(EnumType.STRING)
    @Column(name = "change_type", nullable = false, updatable = false)
    private ChangeType changeType;

    @Column(name = "target_table", nullable = false, updatable = false)
    private String targetTable;

    @Column(name = "target_id", nullable = false, updatable = false)
    private UUID targetId;

    /** Only strings, lists and maps of strings, so the JSON round trip needs no type information. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "previous_state", updatable = false)
    private Map<String, Object> previousState;

    @Column(nullable = false, updatable = false)
    private String summary;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ActionBatchChange() {
    }

    public ActionBatchChange(UUID actionBatchId, int seq, ChangeModule module, ChangeType changeType,
                             String targetTable, UUID targetId, Map<String, Object> previousState, String summary,
                             Instant createdAt) {
        super(UUID.randomUUID());
        this.actionBatchId = Objects.requireNonNull(actionBatchId);
        this.seq = (short) seq;
        this.module = Objects.requireNonNull(module);
        this.changeType = Objects.requireNonNull(changeType);
        this.targetTable = Objects.requireNonNull(targetTable);
        this.targetId = Objects.requireNonNull(targetId);
        this.previousState = previousState;
        this.summary = fit(Objects.requireNonNull(summary));
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    private static String fit(String text) {
        return text.length() <= MAX_SUMMARY_LENGTH ? text : text.substring(0, MAX_SUMMARY_LENGTH - 1) + "…";
    }

    public UUID getActionBatchId() {
        return actionBatchId;
    }

    public int getSeq() {
        return seq;
    }

    public ChangeModule getModule() {
        return module;
    }

    public ChangeType getChangeType() {
        return changeType;
    }

    public String getTargetTable() {
        return targetTable;
    }

    public UUID getTargetId() {
        return targetId;
    }

    public Map<String, Object> getPreviousState() {
        return previousState == null ? Map.of() : previousState;
    }

    public String getSummary() {
        return summary;
    }
}
