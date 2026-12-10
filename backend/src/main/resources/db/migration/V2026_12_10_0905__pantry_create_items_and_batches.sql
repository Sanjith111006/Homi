-- DATABASE.md §4.5 pantry_items and pantry_batches.
CREATE TABLE pantry_items (
    id                  uuid          PRIMARY KEY,
    household_id        uuid          NOT NULL,
    ingredient_id       uuid          NOT NULL,
    unit                text          NOT NULL,
    low_stock_threshold numeric(12,3) NOT NULL DEFAULT 0,
    storage_location    text,
    out_of_stock_since  date,
    updated_by_user_id  uuid,
    created_at          timestamptz   NOT NULL DEFAULT now(),
    updated_at          timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT fk_pantry_items__household_id FOREIGN KEY (household_id) REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT fk_pantry_items__ingredient_id FOREIGN KEY (ingredient_id) REFERENCES ingredients (id) ON DELETE RESTRICT,
    CONSTRAINT fk_pantry_items__updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT uq_pantry_items__id_household_id UNIQUE (id, household_id),
    -- FR-PAN-04: each ingredient appears once per household
    CONSTRAINT uq_pantry_items__household_id_ingredient_id UNIQUE (household_id, ingredient_id),
    CONSTRAINT ck_pantry_items__unit CHECK (unit IN (
        'G', 'KG', 'ML', 'L', 'PCS', 'PACKET', 'DOZEN', 'TBSP', 'TSP')),
    CONSTRAINT ck_pantry_items__low_stock_threshold_non_negative CHECK (low_stock_threshold >= 0),
    CONSTRAINT ck_pantry_items__storage_location CHECK (storage_location IN ('FRIDGE', 'FREEZER', 'SHELF'))
);

CREATE TABLE pantry_batches (
    id                     uuid          PRIMARY KEY,
    household_id           uuid          NOT NULL,
    pantry_item_id         uuid          NOT NULL,
    quantity               numeric(12,3) NOT NULL,
    expiry_date            date,
    expiry_acknowledged_at timestamptz,
    created_at             timestamptz   NOT NULL DEFAULT now(),
    updated_at             timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT fk_pantry_batches__pantry_item_id FOREIGN KEY (pantry_item_id, household_id)
        REFERENCES pantry_items (id, household_id) ON DELETE CASCADE,
    -- FR-PAN-04: same expiry → same batch; at most one "no expiry" batch per item
    CONSTRAINT uq_pantry_batches__pantry_item_id_expiry_date UNIQUE NULLS NOT DISTINCT (pantry_item_id, expiry_date),
    CONSTRAINT ck_pantry_batches__quantity_non_negative CHECK (quantity >= 0)
);

CREATE INDEX ix_pantry_batches__household_id_expiry_date ON pantry_batches (household_id, expiry_date)
    WHERE expiry_date IS NOT NULL;
