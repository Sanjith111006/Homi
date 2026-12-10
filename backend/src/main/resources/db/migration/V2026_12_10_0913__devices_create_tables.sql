-- DATABASE.md §4.9 simulated devices. Follows PRD D1 recommendation A (to be confirmed by Person 4).
CREATE TABLE devices (
    id                      uuid        PRIMARY KEY,
    household_id            uuid        NOT NULL,
    name                    text        NOT NULL,
    type                    text        NOT NULL,
    room                    text        NOT NULL,
    is_on                   boolean     NOT NULL DEFAULT false,
    last_changed_at         timestamptz,
    last_changed_by_user_id uuid,
    created_at              timestamptz NOT NULL DEFAULT now(),
    updated_at              timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_devices__household_id FOREIGN KEY (household_id) REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT fk_devices__last_changed_by_user_id FOREIGN KEY (last_changed_by_user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT uq_devices__id_household_id UNIQUE (id, household_id),
    CONSTRAINT ck_devices__name_length CHECK (char_length(name) BETWEEN 1 AND 40),
    CONSTRAINT ck_devices__type CHECK (type IN ('LIGHT', 'PLUG', 'FAN', 'AC', 'ROBOT_VACUUM', 'WASHING_MACHINE')),
    CONSTRAINT ck_devices__room_length CHECK (char_length(room) BETWEEN 1 AND 40)
);

CREATE UNIQUE INDEX uq_devices__household_id_room_name ON devices (household_id, lower(room), lower(name));
CREATE INDEX ix_devices__household_id ON devices (household_id);

CREATE TABLE device_schedules (
    id           uuid        PRIMARY KEY,
    household_id uuid        NOT NULL,
    device_id    uuid        NOT NULL,
    turn_on      boolean     NOT NULL,
    time_of_day  time        NOT NULL,
    weekdays     smallint    NOT NULL DEFAULT 127,
    active       boolean     NOT NULL DEFAULT true,
    next_run_at  timestamptz,
    created_at   timestamptz NOT NULL DEFAULT now(),
    updated_at   timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_device_schedules__device_id FOREIGN KEY (device_id, household_id)
        REFERENCES devices (id, household_id) ON DELETE CASCADE,
    CONSTRAINT ck_device_schedules__weekdays CHECK (weekdays BETWEEN 1 AND 127)
);

CREATE INDEX ix_device_schedules__next_run_at ON device_schedules (next_run_at) WHERE active = true;

CREATE TABLE device_state_log (
    id           uuid        PRIMARY KEY,
    household_id uuid        NOT NULL,
    device_id    uuid        NOT NULL,
    is_on        boolean     NOT NULL,
    source       text        NOT NULL,
    user_id      uuid,
    created_at   timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_device_state_log__device_id FOREIGN KEY (device_id, household_id)
        REFERENCES devices (id, household_id) ON DELETE CASCADE,
    CONSTRAINT fk_device_state_log__user_id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_device_state_log__source CHECK (source IN ('USER', 'SCHEDULE'))
);

CREATE INDEX ix_device_state_log__device_id_created_at ON device_state_log (device_id, created_at DESC);
