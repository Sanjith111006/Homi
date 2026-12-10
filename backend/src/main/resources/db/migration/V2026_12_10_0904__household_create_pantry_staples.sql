-- DATABASE.md §4.2 household_pantry_staples (FR-COOK-04).
CREATE TABLE household_pantry_staples (
    household_id  uuid        NOT NULL,
    ingredient_id uuid        NOT NULL,
    created_at    timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT pk_household_pantry_staples PRIMARY KEY (household_id, ingredient_id),
    CONSTRAINT fk_household_pantry_staples__household_id FOREIGN KEY (household_id) REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT fk_household_pantry_staples__ingredient_id FOREIGN KEY (ingredient_id) REFERENCES ingredients (id) ON DELETE CASCADE
);
