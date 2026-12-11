package com.homi.intelligence.application;

import com.homi.household.application.HouseholdDirectory;
import com.homi.intelligence.domain.RuleExecution;
import com.homi.intelligence.domain.RuleId;
import com.homi.intelligence.domain.RuleResult;
import com.homi.intelligence.persistence.RuleExecutionRepository;
import java.time.Clock;
import java.util.UUID;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The common frame of every rule (ARCHITECTURE.md §4.4): checks that the rule is enabled for the
 * household (US-75), runs it, and logs the run in {@code rule_executions} (FR-INT-02).
 */
@Component
public class RuleRunner {

    private static final Logger log = LoggerFactory.getLogger(RuleRunner.class);

    private final HouseholdDirectory directory;
    private final RuleExecutionRepository executions;
    private final TransactionTemplate ownTransaction;
    private final Clock clock;

    RuleRunner(HouseholdDirectory directory, RuleExecutionRepository executions,
               PlatformTransactionManager transactionManager, Clock clock) {
        this.directory = directory;
        this.executions = executions;
        this.ownTransaction = new TransactionTemplate(transactionManager);
        this.ownTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.clock = clock;
    }

    /** A rule is on unless the Owner turned it off; rules never act for a household that no longer exists. */
    public boolean isEnabled(UUID householdId, RuleId rule) {
        return directory.findHousehold(householdId)
                .map(household -> !household.disabledRules().contains(rule.name()))
                .orElse(false);
    }

    /**
     * Runs an in-transaction rule (R1, R2, R3, R5, R9) in the caller's transaction. A failure is
     * not caught: the whole user action rolls back, so it is never half-done (NFR-REL-02).
     */
    public void runInTransaction(RuleId rule, Object event, UUID householdId, UUID actionBatchId,
                                 Supplier<Outcome> action) {
        if (!isEnabled(householdId, rule)) {
            save(householdId, rule, event, actionBatchId, Outcome.disabled());
            return;
        }
        save(householdId, rule, event, actionBatchId, action.get());
    }

    /**
     * Runs an after-commit rule (R4, R6, R7, R10, R11) in its own transaction. A failure is logged
     * and recorded as {@code FAILED}; it never reaches the user's already committed action.
     */
    public void runAfterCommit(RuleId rule, Object event, UUID householdId, UUID actionBatchId,
                               Supplier<Outcome> action) {
        try {
            ownTransaction.executeWithoutResult(status -> runInTransaction(rule, event, householdId, actionBatchId,
                    action));
        } catch (RuntimeException failure) {
            log.error("Rule {} failed for household {} on {}", rule, householdId, eventType(event), failure);
            ownTransaction.executeWithoutResult(status -> save(householdId, rule, event, actionBatchId,
                    new Outcome(RuleResult.FAILED, failure.getClass().getSimpleName())));
        }
    }

    private void save(UUID householdId, RuleId rule, Object event, UUID actionBatchId, Outcome outcome) {
        executions.save(new RuleExecution(householdId, rule, eventType(event), actionBatchIdIfStored(actionBatchId),
                outcome.result(), outcome.details(), clock.instant()));
    }

    /** The log may only reference a batch row that exists; a batch is stored with its first change. */
    private static UUID actionBatchIdIfStored(UUID actionBatchId) {
        boolean notStoredYet = CurrentAction.get()
                .map(action -> action.hasBatch(actionBatchId) && !action.isStored())
                .orElse(false);
        return notStoredYet ? null : actionBatchId;
    }

    private static String eventType(Object event) {
        return event.getClass().getSimpleName();
    }

    /**
     * The result of one rule run.
     *
     * @param details IDs and counts only, never names or other personal data (DATABASE.md §4.10)
     */
    public record Outcome(RuleResult result, String details) {

        public static Outcome applied(String details) {
            return new Outcome(RuleResult.APPLIED, details);
        }

        public static Outcome duplicate(String details) {
            return new Outcome(RuleResult.SKIPPED_DUPLICATE, details);
        }

        static Outcome disabled() {
            return new Outcome(RuleResult.SKIPPED_DISABLED, null);
        }
    }
}
