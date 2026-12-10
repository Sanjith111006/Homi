-- DATABASE.md §4.5 pantry_log (FR-PAN-08). Append-only.
CREATE TABLE pantry_log (
    id              uuid          PRIMARY KEY,
    household_id    uuid          NOT NULL,
    pantry_item_id  uuid          NOT NULL,
    change_amount   numeric(12,3) NOT NULL,
    reason          text          NOT NULL,
    user_id         uuid,
    action_batch_id uuid,
    created_at      timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT fk_pantry_log__pantry_item_id FOREIGN KEY (pantry_item_id, household_id)
        REFERENCES pantry_items (id, household_id) ON DELETE CASCADE,
    CONSTRAINT fk_pantry_log__user_id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_pantry_log__action_batch_id FOREIGN KEY (action_batch_id) REFERENCES action_batches (id) ON DELETE SET NULL,
    CONSTRAINT ck_pantry_log__change_amount_non_zero CHECK (change_amount <> 0),
    CONSTRAINT ck_pantry_log__reason CHECK (reason IN ('MANUAL', 'COOKED', 'SHOPPING', 'DISCARDED', 'UNDO'))
);

CREATE INDEX ix_pantry_log__pantry_item_id_created_at ON pantry_log (pantry_item_id, created_at DESC);
