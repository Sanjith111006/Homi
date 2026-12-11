package com.homi.intelligence.domain;

/** DATABASE.md §4.10 {@code rule_executions.result} (FR-INT-02). */
public enum RuleResult {
    APPLIED,
    SKIPPED_DISABLED,
    /** The rule's idempotency key was already used, so nothing changed (FR-INT-01). */
    SKIPPED_DUPLICATE,
    FAILED
}
