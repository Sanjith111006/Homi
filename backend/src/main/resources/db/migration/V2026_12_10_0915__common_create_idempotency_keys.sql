-- DATABASE.md §4.12 idempotency_keys (API.md §2.5). Rows are kept 24 hours.
CREATE TABLE idempotency_keys (
    user_id         uuid        NOT NULL,
    idempotency_key uuid        NOT NULL,
    endpoint        text        NOT NULL,
    response_status smallint    NOT NULL,
    response_body   jsonb,
    created_at      timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT pk_idempotency_keys PRIMARY KEY (user_id, idempotency_key),
    CONSTRAINT fk_idempotency_keys__user_id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT ck_idempotency_keys__endpoint_length CHECK (char_length(endpoint) BETWEEN 1 AND 200),
    CONSTRAINT ck_idempotency_keys__response_status CHECK (response_status BETWEEN 100 AND 599)
);
