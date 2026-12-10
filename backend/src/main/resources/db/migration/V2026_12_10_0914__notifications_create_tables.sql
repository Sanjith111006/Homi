-- DATABASE.md §4.11 notifications and push_subscriptions.
CREATE TABLE notifications (
    id           uuid        PRIMARY KEY,
    household_id uuid        NOT NULL,
    user_id      uuid        NOT NULL,
    type         text        NOT NULL,
    title        text        NOT NULL,
    body         text,
    link_path    text,
    dedupe_key   text        NOT NULL,
    read_at      timestamptz,
    push_sent_at timestamptz,
    created_at   timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_notifications__household_id FOREIGN KEY (household_id) REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT fk_notifications__user_id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    -- FR-NOT-06: no duplicate notifications
    CONSTRAINT uq_notifications__dedupe_key UNIQUE (dedupe_key),
    CONSTRAINT ck_notifications__type CHECK (type IN (
        'TASK_REMINDER', 'CHORE_DUE', 'CHORE_MISSED', 'EXPIRY_ALERT', 'LOW_STOCK',
        'COOKING_REMINDER', 'MORNING_BRIEFING', 'HOUSEHOLD')),
    CONSTRAINT ck_notifications__title_length CHECK (char_length(title) BETWEEN 1 AND 100),
    CONSTRAINT ck_notifications__body_length CHECK (char_length(body) <= 300),
    -- Links stay inside the app: start with "/" but not "//" (a protocol-relative link to another site)
    CONSTRAINT ck_notifications__link_path_internal CHECK (link_path LIKE '/%' AND link_path NOT LIKE '//%')
);

CREATE INDEX ix_notifications__user_id_created_at ON notifications (user_id, created_at DESC);
CREATE INDEX ix_notifications__user_id_unread ON notifications (user_id) WHERE read_at IS NULL;

CREATE TABLE push_subscriptions (
    id           uuid        PRIMARY KEY,
    user_id      uuid        NOT NULL,
    fcm_token    text        NOT NULL,
    user_agent   text,
    last_used_at timestamptz,
    created_at   timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_push_subscriptions__user_id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT uq_push_subscriptions__fcm_token UNIQUE (fcm_token),
    CONSTRAINT ck_push_subscriptions__fcm_token_length CHECK (char_length(fcm_token) BETWEEN 1 AND 4096),
    CONSTRAINT ck_push_subscriptions__user_agent_length CHECK (char_length(user_agent) <= 200)
);

CREATE INDEX ix_push_subscriptions__user_id ON push_subscriptions (user_id);
