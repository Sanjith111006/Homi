package com.homi.intelligence.domain;

import com.homi.common.persistence.AssignedIdEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** DATABASE.md §4.10 {@code rule_executions}: the log of every rule run (FR-INT-02). Details hold IDs only. */
@Entity
@Table(name = "rule_executions")
public class RuleExecution extends AssignedIdEntity {

    public static final int MAX_EVENT_TYPE_LENGTH = 60;
    public static final int MAX_DETAILS_LENGTH = 1000;

    @Column(name = "household_id", nullable = false, updatable = false)
    private UUID householdId;

    @Enumerated(EnumType.STRING)
    @Column(name = "rule_id", nullable = false, updatable = false)
    private RuleId ruleId;

    @Column(name = "event_type", nullable = false, updatable = false)
    private String eventType;

    @Column(name = "action_batch_id", updatable = false)
    private UUID actionBatchId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private RuleResult result;

    @Column(updatable = false)
    private String details;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected RuleExecution() {
    }

    public RuleExecution(UUID householdId, RuleId ruleId, String eventType, UUID actionBatchId, RuleResult result,
                         String details, Instant createdAt) {
        super(UUID.randomUUID());
        this.householdId = Objects.requireNonNull(householdId);
        this.ruleId = Objects.requireNonNull(ruleId);
        this.eventType = cut(Objects.requireNonNull(eventType), MAX_EVENT_TYPE_LENGTH);
        this.actionBatchId = actionBatchId;
        this.result = Objects.requireNonNull(result);
        this.details = details == null ? null : cut(details, MAX_DETAILS_LENGTH);
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    private static String cut(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max);
    }

    public UUID getHouseholdId() {
        return householdId;
    }

    public RuleId getRuleId() {
        return ruleId;
    }

    public String getEventType() {
        return eventType;
    }

    public UUID getActionBatchId() {
        return actionBatchId;
    }

    public RuleResult getResult() {
        return result;
    }

    public String getDetails() {
        return details;
    }
}
