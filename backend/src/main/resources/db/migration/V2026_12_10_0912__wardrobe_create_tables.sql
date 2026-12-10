-- DATABASE.md §4.8. All wardrobe data is private to the owning user.
CREATE TABLE clothing_items (
    id              uuid        PRIMARY KEY,
    household_id    uuid        NOT NULL,
    user_id         uuid        NOT NULL,
    name            text,
    category        text        NOT NULL,
    colour          text        NOT NULL,
    occasions       text[]      NOT NULL,
    seasons         text[]      NOT NULL DEFAULT '{ALL}',
    photo_public_id text,
    photo_url       text,
    last_worn_on    date,
    created_at      timestamptz NOT NULL DEFAULT now(),
    updated_at      timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_clothing_items__household_id FOREIGN KEY (household_id) REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT fk_clothing_items__user_id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_clothing_items__name_length CHECK (char_length(name) <= 60),
    CONSTRAINT ck_clothing_items__category CHECK (category IN (
        'TOP', 'BOTTOM', 'DRESS', 'OUTERWEAR', 'FOOTWEAR', 'ACCESSORY')),
    CONSTRAINT ck_clothing_items__colour CHECK (colour IN (
        'BLACK', 'WHITE', 'GREY', 'NAVY', 'BLUE', 'LIGHT_BLUE', 'GREEN', 'OLIVE',
        'RED', 'MAROON', 'PINK', 'YELLOW', 'ORANGE', 'BROWN', 'BEIGE')),
    CONSTRAINT ck_clothing_items__occasions CHECK (cardinality(occasions) >= 1 AND occasions <@ ARRAY[
        'COLLEGE_OFFICE', 'CASUAL', 'PARTY', 'FORMAL', 'ETHNIC_FESTIVE', 'GYM']::text[]),
    CONSTRAINT ck_clothing_items__seasons CHECK (cardinality(seasons) >= 1 AND seasons <@ ARRAY[
        'SUMMER', 'MONSOON', 'WINTER', 'ALL']::text[]),
    CONSTRAINT ck_clothing_items__photo_columns_together CHECK ((photo_public_id IS NULL) = (photo_url IS NULL))
);

CREATE INDEX ix_clothing_items__user_id ON clothing_items (user_id);

CREATE TABLE outfits (
    id           uuid        PRIMARY KEY,
    household_id uuid        NOT NULL,
    user_id      uuid        NOT NULL,
    occasion     text        NOT NULL,
    saved        boolean     NOT NULL DEFAULT false,
    created_at   timestamptz NOT NULL DEFAULT now(),
    updated_at   timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_outfits__household_id FOREIGN KEY (household_id) REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT fk_outfits__user_id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_outfits__occasion CHECK (occasion IN (
        'COLLEGE_OFFICE', 'CASUAL', 'PARTY', 'FORMAL', 'ETHNIC_FESTIVE', 'GYM'))
);

CREATE INDEX ix_outfits__user_id ON outfits (user_id) WHERE saved = true;

CREATE TABLE outfit_items (
    outfit_id        uuid NOT NULL,
    clothing_item_id uuid NOT NULL,
    CONSTRAINT pk_outfit_items PRIMARY KEY (outfit_id, clothing_item_id),
    CONSTRAINT fk_outfit_items__outfit_id FOREIGN KEY (outfit_id) REFERENCES outfits (id) ON DELETE CASCADE,
    CONSTRAINT fk_outfit_items__clothing_item_id FOREIGN KEY (clothing_item_id) REFERENCES clothing_items (id) ON DELETE CASCADE
);

CREATE INDEX ix_outfit_items__clothing_item_id ON outfit_items (clothing_item_id);

CREATE TABLE outfit_wears (
    outfit_id  uuid        NOT NULL,
    worn_on    date        NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT pk_outfit_wears PRIMARY KEY (outfit_id, worn_on),
    CONSTRAINT fk_outfit_wears__outfit_id FOREIGN KEY (outfit_id) REFERENCES outfits (id) ON DELETE CASCADE
);
