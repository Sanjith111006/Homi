-- DATABASE.md §4.1. password_reset_tokens follows PRD D3 recommendation A (to be confirmed by Person 2).
CREATE TABLE users (
    id                          uuid        PRIMARY KEY,
    name                        text        NOT NULL,
    email                       text        NOT NULL,
    password_hash               text        NOT NULL,
    briefing_time               time        NOT NULL DEFAULT '07:30',
    disabled_notification_types text[]      NOT NULL DEFAULT '{}',
    last_briefing_sent_on       date,
    failed_login_count          smallint    NOT NULL DEFAULT 0,
    failed_login_window_start   timestamptz,
    locked_until                timestamptz,
    password_changed_at         timestamptz NOT NULL DEFAULT now(),
    created_at                  timestamptz NOT NULL DEFAULT now(),
    updated_at                  timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT uq_users__email UNIQUE (email),
    CONSTRAINT ck_users__name_length CHECK (char_length(name) BETWEEN 1 AND 80 AND name = btrim(name)),
    CONSTRAINT ck_users__email_lower_case CHECK (email = lower(email)),
    CONSTRAINT ck_users__email_shape CHECK (char_length(email) BETWEEN 3 AND 254 AND position('@' IN email) > 0),
    CONSTRAINT ck_users__disabled_notification_types CHECK (disabled_notification_types <@ ARRAY[
        'TASK_REMINDER', 'CHORE_DUE', 'CHORE_MISSED', 'EXPIRY_ALERT', 'LOW_STOCK',
        'COOKING_REMINDER', 'MORNING_BRIEFING', 'HOUSEHOLD']::text[]),
    CONSTRAINT ck_users__failed_login_count CHECK (failed_login_count BETWEEN 0 AND 100)
);

CREATE TABLE refresh_tokens (
    id         uuid        PRIMARY KEY,
    user_id    uuid        NOT NULL,
    token_hash text        NOT NULL,
    family_id  uuid        NOT NULL,
    expires_at timestamptz NOT NULL,
    rotated_at timestamptz,
    revoked_at timestamptz,
    created_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_refresh_tokens__user_id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uq_refresh_tokens__token_hash UNIQUE (token_hash),
    CONSTRAINT ck_refresh_tokens__expires_after_created CHECK (expires_at > created_at)
);

CREATE INDEX ix_refresh_tokens__user_id ON refresh_tokens (user_id);

CREATE TABLE password_reset_tokens (
    id         uuid        PRIMARY KEY,
    user_id    uuid        NOT NULL,
    token_hash text        NOT NULL,
    expires_at timestamptz NOT NULL,
    used_at    timestamptz,
    created_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_password_reset_tokens__user_id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uq_password_reset_tokens__token_hash UNIQUE (token_hash),
    CONSTRAINT ck_password_reset_tokens__expires_after_created CHECK (expires_at > created_at)
);
