-- DATABASE.md §4.2. household_pantry_staples is created after ingredients (§11.3 step 4).
CREATE TABLE households (
    id                 uuid        PRIMARY KEY,
    name               text        NOT NULL,
    invite_code        text        NOT NULL,
    timezone           text        NOT NULL DEFAULT 'Asia/Kolkata',
    dietary_preference text,
    preferred_cuisines text[]      NOT NULL DEFAULT '{}',
    disabled_rules     text[]      NOT NULL DEFAULT '{}',
    next_member_colour smallint    NOT NULL DEFAULT 1,
    version            integer     NOT NULL DEFAULT 0,
    created_at         timestamptz NOT NULL DEFAULT now(),
    updated_at         timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT uq_households__invite_code UNIQUE (invite_code),
    CONSTRAINT ck_households__name_length CHECK (char_length(name) BETWEEN 1 AND 60),
    -- FR-HH-02: 6 chars, uppercase letters and digits, without the ambiguous 0 O 1 I
    CONSTRAINT ck_households__invite_code_format CHECK (invite_code ~ '^[A-HJ-NP-Z2-9]{6}$'),
    CONSTRAINT ck_households__timezone_length CHECK (char_length(timezone) BETWEEN 1 AND 64),
    CONSTRAINT ck_households__dietary_preference CHECK (dietary_preference IN (
        'VEGETARIAN', 'VEGAN', 'EGGETARIAN', 'NON_VEGETARIAN')),
    CONSTRAINT ck_households__preferred_cuisines CHECK (preferred_cuisines <@ ARRAY[
        'INDIAN', 'INDO_CHINESE', 'ITALIAN', 'MEXICAN', 'CONTINENTAL', 'OTHER']::text[]),
    CONSTRAINT ck_households__disabled_rules CHECK (disabled_rules <@ ARRAY[
        'R1', 'R2', 'R3', 'R4', 'R5', 'R6', 'R7', 'R8', 'R9', 'R10', 'R11']::text[]),
    CONSTRAINT ck_households__next_member_colour CHECK (next_member_colour BETWEEN 1 AND 10)
);

CREATE TABLE household_members (
    user_id      uuid        PRIMARY KEY,
    household_id uuid        NOT NULL,
    role         text        NOT NULL DEFAULT 'MEMBER',
    colour_index smallint    NOT NULL,
    joined_at    timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_household_members__user_id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_household_members__household_id FOREIGN KEY (household_id) REFERENCES households (id) ON DELETE CASCADE,
    -- Target of the composite assignee foreign keys (DATABASE.md §5.2)
    CONSTRAINT uq_household_members__household_id_user_id UNIQUE (household_id, user_id),
    CONSTRAINT ck_household_members__role CHECK (role IN ('OWNER', 'MEMBER')),
    CONSTRAINT ck_household_members__colour_index CHECK (colour_index BETWEEN 1 AND 10)
);

CREATE UNIQUE INDEX uq_household_members__one_owner ON household_members (household_id) WHERE role = 'OWNER';
