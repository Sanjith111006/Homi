-- DATABASE.md §4.6 recipes, recipe_ingredients, favourite_recipes, meal_plans.
CREATE TABLE recipes (
    id                 uuid        PRIMARY KEY,
    household_id       uuid,
    seed_key           text,
    created_by_user_id uuid,
    name               text        NOT NULL,
    description        text,
    cuisine            text        NOT NULL,
    diet               text        NOT NULL,
    meal_types         text[]      NOT NULL,
    prep_minutes       smallint    NOT NULL,
    difficulty         text        NOT NULL,
    servings           smallint    NOT NULL,
    steps              text[]      NOT NULL,
    image_public_id    text,
    image_url          text,
    version            integer     NOT NULL DEFAULT 0,
    created_at         timestamptz NOT NULL DEFAULT now(),
    updated_at         timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_recipes__household_id FOREIGN KEY (household_id) REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT fk_recipes__created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT uq_recipes__seed_key UNIQUE (seed_key),
    -- System recipes are always seeded; custom recipes never have a seed key
    CONSTRAINT ck_recipes__ownership CHECK ((household_id IS NULL) = (seed_key IS NOT NULL)),
    CONSTRAINT ck_recipes__name_length CHECK (char_length(name) BETWEEN 1 AND 100),
    CONSTRAINT ck_recipes__description_length CHECK (char_length(description) <= 500),
    CONSTRAINT ck_recipes__cuisine CHECK (cuisine IN (
        'INDIAN', 'INDO_CHINESE', 'ITALIAN', 'MEXICAN', 'CONTINENTAL', 'OTHER')),
    CONSTRAINT ck_recipes__diet CHECK (diet IN ('VEGETARIAN', 'VEGAN', 'EGGETARIAN', 'NON_VEGETARIAN')),
    CONSTRAINT ck_recipes__meal_types CHECK (cardinality(meal_types) >= 1
        AND meal_types <@ ARRAY['BREAKFAST', 'LUNCH', 'DINNER', 'SNACK']::text[]),
    CONSTRAINT ck_recipes__prep_minutes CHECK (prep_minutes BETWEEN 1 AND 600),
    CONSTRAINT ck_recipes__difficulty CHECK (difficulty IN ('EASY', 'MEDIUM', 'HARD')),
    CONSTRAINT ck_recipes__servings CHECK (servings BETWEEN 1 AND 20),
    CONSTRAINT ck_recipes__steps CHECK (cardinality(steps) BETWEEN 1 AND 30
        AND text_items_length_between(steps, 1, 1000)),
    CONSTRAINT ck_recipes__image_columns_together CHECK ((image_public_id IS NULL) = (image_url IS NULL))
);

CREATE INDEX ix_recipes__household_id ON recipes (household_id) WHERE household_id IS NOT NULL;

CREATE TABLE recipe_ingredients (
    recipe_id     uuid          NOT NULL,
    ingredient_id uuid          NOT NULL,
    quantity      numeric(12,3) NOT NULL,
    unit          text          NOT NULL,
    is_essential  boolean       NOT NULL DEFAULT false,
    CONSTRAINT pk_recipe_ingredients PRIMARY KEY (recipe_id, ingredient_id),
    CONSTRAINT fk_recipe_ingredients__recipe_id FOREIGN KEY (recipe_id) REFERENCES recipes (id) ON DELETE CASCADE,
    CONSTRAINT fk_recipe_ingredients__ingredient_id FOREIGN KEY (ingredient_id) REFERENCES ingredients (id) ON DELETE RESTRICT,
    CONSTRAINT ck_recipe_ingredients__quantity_positive CHECK (quantity > 0),
    CONSTRAINT ck_recipe_ingredients__unit CHECK (unit IN (
        'G', 'KG', 'ML', 'L', 'PCS', 'PACKET', 'DOZEN', 'TBSP', 'TSP'))
);

CREATE INDEX ix_recipe_ingredients__ingredient_id ON recipe_ingredients (ingredient_id);

CREATE TABLE favourite_recipes (
    user_id    uuid        NOT NULL,
    recipe_id  uuid        NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT pk_favourite_recipes PRIMARY KEY (user_id, recipe_id),
    CONSTRAINT fk_favourite_recipes__user_id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_favourite_recipes__recipe_id FOREIGN KEY (recipe_id) REFERENCES recipes (id) ON DELETE CASCADE
);

CREATE TABLE meal_plans (
    id                 uuid        PRIMARY KEY,
    household_id       uuid        NOT NULL,
    recipe_id          uuid,
    recipe_name        text        NOT NULL,
    planned_date       date        NOT NULL,
    planned_time       time        NOT NULL,
    servings           smallint    NOT NULL,
    status             text        NOT NULL DEFAULT 'PLANNED',
    cooked_at          timestamptz,
    created_by_user_id uuid,
    created_at         timestamptz NOT NULL DEFAULT now(),
    updated_at         timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_meal_plans__household_id FOREIGN KEY (household_id) REFERENCES households (id) ON DELETE CASCADE,
    -- A deleted custom recipe must not erase meal history (recipe_name keeps the snapshot)
    CONSTRAINT fk_meal_plans__recipe_id FOREIGN KEY (recipe_id) REFERENCES recipes (id) ON DELETE SET NULL,
    CONSTRAINT fk_meal_plans__created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_meal_plans__recipe_name_length CHECK (char_length(recipe_name) BETWEEN 1 AND 100),
    CONSTRAINT ck_meal_plans__servings CHECK (servings BETWEEN 1 AND 20),
    CONSTRAINT ck_meal_plans__status CHECK (status IN ('PLANNED', 'COOKED', 'CANCELLED')),
    CONSTRAINT ck_meal_plans__cooked_at CHECK ((status = 'COOKED') = (cooked_at IS NOT NULL))
);

CREATE INDEX ix_meal_plans__household_id_planned_date ON meal_plans (household_id, planned_date);
