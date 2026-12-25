-- ADR 0032 / DATABASE.md §4.8: tags read from the photo, the weather city, and trips.
-- Only adds columns with defaults and new tables, so existing wardrobes keep working unchanged.
ALTER TABLE clothing_items
    ADD COLUMN garment_type text,
    ADD COLUMN pattern      text,
    ADD COLUMN warmth       text,
    ADD COLUMN rain_ready   boolean NOT NULL DEFAULT false,
    ADD COLUMN tag_source   text    NOT NULL DEFAULT 'MANUAL',
    ADD COLUMN needs_review boolean NOT NULL DEFAULT false,
    ADD CONSTRAINT ck_clothing_items__garment_type_length CHECK (char_length(garment_type) <= 40),
    ADD CONSTRAINT ck_clothing_items__pattern CHECK (pattern IN (
        'SOLID', 'STRIPED', 'CHECKED', 'PRINTED', 'EMBELLISHED')),
    ADD CONSTRAINT ck_clothing_items__warmth CHECK (warmth IN ('LIGHT', 'MEDIUM', 'WARM')),
    ADD CONSTRAINT ck_clothing_items__tag_source CHECK (tag_source IN ('MANUAL', 'AI', 'PHOTO'));

-- The city a user chose for weather. Never a GPS position (PRD §11.3).
CREATE TABLE weather_cities (
    user_id      uuid             PRIMARY KEY,
    household_id uuid             NOT NULL,
    name         text             NOT NULL,
    region       text,
    latitude     double precision NOT NULL,
    longitude    double precision NOT NULL,
    updated_at   timestamptz      NOT NULL DEFAULT now(),
    CONSTRAINT fk_weather_cities__user_id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_weather_cities__household_id FOREIGN KEY (household_id) REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT ck_weather_cities__name_length CHECK (char_length(name) BETWEEN 1 AND 100),
    CONSTRAINT ck_weather_cities__region_length CHECK (char_length(region) <= 150),
    CONSTRAINT ck_weather_cities__latitude CHECK (latitude BETWEEN -90 AND 90),
    CONSTRAINT ck_weather_cities__longitude CHECK (longitude BETWEEN -180 AND 180)
);

CREATE INDEX ix_weather_cities__household_id ON weather_cities (household_id);

-- The itinerary is worked out on request from the wardrobe and the forecast; only the choices are stored.
CREATE TABLE trips (
    id            uuid             PRIMARY KEY,
    household_id  uuid             NOT NULL,
    user_id       uuid             NOT NULL,
    city_name     text             NOT NULL,
    region        text,
    latitude      double precision NOT NULL,
    longitude     double precision NOT NULL,
    starts_on     date             NOT NULL,
    ends_on       date             NOT NULL,
    bag           text             NOT NULL,
    day_occasions text[]           NOT NULL,
    packed_keys   text[]           NOT NULL DEFAULT '{}',
    created_at    timestamptz      NOT NULL DEFAULT now(),
    updated_at    timestamptz      NOT NULL DEFAULT now(),
    CONSTRAINT fk_trips__household_id FOREIGN KEY (household_id) REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT fk_trips__user_id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_trips__city_name_length CHECK (char_length(city_name) BETWEEN 1 AND 100),
    CONSTRAINT ck_trips__region_length CHECK (char_length(region) <= 150),
    CONSTRAINT ck_trips__latitude CHECK (latitude BETWEEN -90 AND 90),
    CONSTRAINT ck_trips__longitude CHECK (longitude BETWEEN -180 AND 180),
    CONSTRAINT ck_trips__dates CHECK (ends_on >= starts_on AND ends_on - starts_on <= 20),
    CONSTRAINT ck_trips__bag CHECK (bag IN ('DAYPACK', 'BACKPACK', 'SUITCASE')),
    CONSTRAINT ck_trips__day_occasions CHECK (cardinality(day_occasions) = ends_on - starts_on + 1
        AND day_occasions <@ ARRAY['COLLEGE_OFFICE', 'CASUAL', 'PARTY', 'FORMAL', 'ETHNIC_FESTIVE', 'GYM']::text[]),
    CONSTRAINT ck_trips__packed_keys CHECK (cardinality(packed_keys) <= 200)
);

CREATE INDEX ix_trips__user_id ON trips (user_id, starts_on);
CREATE INDEX ix_trips__household_id ON trips (household_id);
