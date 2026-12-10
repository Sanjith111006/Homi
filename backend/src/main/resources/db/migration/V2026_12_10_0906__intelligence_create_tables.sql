-- DATABASE.md §4.10. Created before pantry_log, which references action_batches.
CREATE TABLE action_batches (
    id              uuid        PRIMARY KEY,
    household_id    uuid        NOT NULL,
    user_id         uuid,
    trigger         text        NOT NULL,
    undo_expires_at timestamptz NOT NULL,
    undone_at       timestamptz,
    created_at      timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_action_batches__household_id FOREIGN KEY (household_id) REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT fk_action_batches__user_id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_action_batches__trigger CHECK (trigger IN (
        'COOK_THIS', 'COOK_CONFIRMED', 'SHOPPING_COMPLETED', 'PANTRY_ADJUSTED', 'TASK_COMPLETED', 'OUTFIT_WORN')),
    CONSTRAINT ck_action_batches__undo_expires_after_created CHECK (undo_expires_at > created_at)
);

CREATE TABLE action_batch_changes (
    id              uuid        PRIMARY KEY,
    action_batch_id uuid        NOT NULL,
    seq             smallint    NOT NULL,
    module          text        NOT NULL,
    change_type     text        NOT NULL,
    target_table    text        NOT NULL,
    target_id       uuid        NOT NULL,
    previous_state  jsonb,
    summary         text        NOT NULL,
    created_at      timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_action_batch_changes__action_batch_id FOREIGN KEY (action_batch_id) REFERENCES action_batches (id) ON DELETE CASCADE,
    -- Also serves "load changes in order" for undo (DATABASE.md §7.1 #39)
    CONSTRAINT uq_action_batch_changes__action_batch_id_seq UNIQUE (action_batch_id, seq),
    CONSTRAINT ck_action_batch_changes__module CHECK (module IN ('TASKS', 'PANTRY', 'RECIPES', 'SHOPPING', 'WARDROBE')),
    CONSTRAINT ck_action_batch_changes__change_type CHECK (change_type IN ('CREATE', 'UPDATE', 'DELETE')),
    CONSTRAINT ck_action_batch_changes__target_table_length CHECK (char_length(target_table) BETWEEN 1 AND 63),
    CONSTRAINT ck_action_batch_changes__previous_state CHECK ((change_type = 'CREATE') = (previous_state IS NULL)),
    CONSTRAINT ck_action_batch_changes__summary_length CHECK (char_length(summary) BETWEEN 1 AND 200)
);

CREATE TABLE rule_executions (
    id              uuid        PRIMARY KEY,
    household_id    uuid        NOT NULL,
    rule_id         text        NOT NULL,
    event_type      text        NOT NULL,
    action_batch_id uuid,
    result          text        NOT NULL,
    details         text,
    created_at      timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_rule_executions__household_id FOREIGN KEY (household_id) REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT fk_rule_executions__action_batch_id FOREIGN KEY (action_batch_id) REFERENCES action_batches (id) ON DELETE SET NULL,
    CONSTRAINT ck_rule_executions__rule_id CHECK (rule_id IN (
        'R1', 'R2', 'R3', 'R4', 'R5', 'R6', 'R7', 'R8', 'R9', 'R10', 'R11')),
    CONSTRAINT ck_rule_executions__event_type_length CHECK (char_length(event_type) BETWEEN 1 AND 60),
    CONSTRAINT ck_rule_executions__result CHECK (result IN ('APPLIED', 'SKIPPED_DISABLED', 'SKIPPED_DUPLICATE', 'FAILED')),
    CONSTRAINT ck_rule_executions__details_length CHECK (char_length(details) <= 1000)
);

CREATE INDEX ix_rule_executions__household_id_created_at ON rule_executions (household_id, created_at DESC);
