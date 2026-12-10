-- DATABASE.md §4.5 ingredients: system catalogue (household_id null) and custom ingredients.
CREATE TABLE ingredients (
    id                uuid          PRIMARY KEY,
    household_id      uuid,
    seed_key          text,
    name              text          NOT NULL,
    aliases           text[]        NOT NULL DEFAULT '{}',
    category          text          NOT NULL DEFAULT 'OTHER',
    canonical_unit    text          NOT NULL,
    default_threshold numeric(12,3) NOT NULL DEFAULT 0,
    created_at        timestamptz   NOT NULL DEFAULT now(),
    updated_at        timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT fk_ingredients__household_id FOREIGN KEY (household_id) REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT uq_ingredients__seed_key UNIQUE (seed_key),
    CONSTRAINT ck_ingredients__seed_key_for_system CHECK ((household_id IS NULL) = (seed_key IS NOT NULL)),
    CONSTRAINT ck_ingredients__name_length CHECK (char_length(name) BETWEEN 1 AND 60),
    CONSTRAINT ck_ingredients__category CHECK (category IN (
        'VEGETABLES', 'FRUITS', 'DAIRY', 'GRAINS_PULSES', 'SPICES', 'MEAT_SEAFOOD',
        'BAKERY', 'SNACKS', 'BEVERAGES', 'CONDIMENTS', 'FROZEN', 'OTHER')),
    CONSTRAINT ck_ingredients__canonical_unit CHECK (canonical_unit IN (
        'G', 'KG', 'ML', 'L', 'PCS', 'PACKET', 'DOZEN', 'TBSP', 'TSP')),
    CONSTRAINT ck_ingredients__default_threshold_non_negative CHECK (default_threshold >= 0)
);

CREATE UNIQUE INDEX uq_ingredients__system_name ON ingredients (lower(name)) WHERE household_id IS NULL;
CREATE UNIQUE INDEX uq_ingredients__household_id_name ON ingredients (household_id, lower(name)) WHERE household_id IS NOT NULL;
