-- DATABASE.md §4.7 shopping_items and shopping_item_sources.
CREATE TABLE shopping_items (
    id                uuid          PRIMARY KEY,
    household_id      uuid          NOT NULL,
    ingredient_id     uuid,
    custom_name       text,
    quantity          numeric(12,3),
    unit              text,
    added_by_user_id  uuid,
    bought            boolean       NOT NULL DEFAULT false,
    bought_at         timestamptz,
    bought_by_user_id uuid,
    created_at        timestamptz   NOT NULL DEFAULT now(),
    updated_at        timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT fk_shopping_items__household_id FOREIGN KEY (household_id) REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT fk_shopping_items__ingredient_id FOREIGN KEY (ingredient_id) REFERENCES ingredients (id) ON DELETE CASCADE,
    CONSTRAINT fk_shopping_items__added_by_user_id FOREIGN KEY (added_by_user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_shopping_items__bought_by_user_id FOREIGN KEY (bought_by_user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_shopping_items__name_source CHECK ((ingredient_id IS NULL) <> (custom_name IS NULL)),
    CONSTRAINT ck_shopping_items__custom_name_length CHECK (char_length(custom_name) BETWEEN 1 AND 60),
    CONSTRAINT ck_shopping_items__quantity_positive CHECK (quantity > 0),
    CONSTRAINT ck_shopping_items__unit CHECK (unit IN (
        'G', 'KG', 'ML', 'L', 'PCS', 'PACKET', 'DOZEN', 'TBSP', 'TSP')),
    CONSTRAINT ck_shopping_items__quantity_and_unit_together CHECK ((quantity IS NULL) = (unit IS NULL)),
    CONSTRAINT ck_shopping_items__bought_at CHECK (bought = (bought_at IS NOT NULL))
);

CREATE INDEX ix_shopping_items__household_id ON shopping_items (household_id);
-- FR-SHOP-03: no duplicate open entries; the application merges quantities instead
CREATE UNIQUE INDEX uq_shopping_items__open_ingredient ON shopping_items (household_id, ingredient_id)
    WHERE bought = false AND ingredient_id IS NOT NULL;
CREATE UNIQUE INDEX uq_shopping_items__open_custom_name ON shopping_items (household_id, lower(custom_name))
    WHERE bought = false AND custom_name IS NOT NULL;

CREATE TABLE shopping_item_sources (
    id               uuid          PRIMARY KEY,
    shopping_item_id uuid          NOT NULL,
    source           text          NOT NULL,
    meal_plan_id     uuid,
    source_key       text,
    quantity         numeric(12,3),
    created_at       timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT fk_shopping_item_sources__shopping_item_id FOREIGN KEY (shopping_item_id) REFERENCES shopping_items (id) ON DELETE CASCADE,
    CONSTRAINT fk_shopping_item_sources__meal_plan_id FOREIGN KEY (meal_plan_id) REFERENCES meal_plans (id) ON DELETE CASCADE,
    -- FR-INT-01: R1/R2 additions are idempotent
    CONSTRAINT uq_shopping_item_sources__source_key UNIQUE (source_key),
    CONSTRAINT ck_shopping_item_sources__source CHECK (source IN ('MANUAL', 'LOW_STOCK', 'RECIPE')),
    CONSTRAINT ck_shopping_item_sources__meal_plan_for_recipe CHECK ((source = 'RECIPE') = (meal_plan_id IS NOT NULL)),
    CONSTRAINT ck_shopping_item_sources__quantity_positive CHECK (quantity > 0)
);

CREATE INDEX ix_shopping_item_sources__shopping_item_id ON shopping_item_sources (shopping_item_id);
CREATE INDEX ix_shopping_item_sources__meal_plan_id ON shopping_item_sources (meal_plan_id)
    WHERE meal_plan_id IS NOT NULL;
