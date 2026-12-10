-- DATABASE.md §4.4 chores and chore_occurrences.
CREATE TABLE chores (
    id                       uuid        PRIMARY KEY,
    household_id             uuid        NOT NULL,
    title                    text        NOT NULL,
    category                 text        NOT NULL DEFAULT 'OTHER',
    recurrence_type          text        NOT NULL,
    recurrence_weekdays      smallint,
    recurrence_month_day     smallint,
    recurrence_interval_days smallint,
    start_date               date        NOT NULL,
    due_time                 time,
    assignee_user_id         uuid,
    created_by_user_id       uuid,
    active                   boolean     NOT NULL DEFAULT true,
    version                  integer     NOT NULL DEFAULT 0,
    created_at               timestamptz NOT NULL DEFAULT now(),
    updated_at               timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_chores__household_id FOREIGN KEY (household_id) REFERENCES households (id) ON DELETE CASCADE,
    -- An assignee must be a current member of the same household (DATABASE.md §5.2)
    CONSTRAINT fk_chores__assignee_user_id FOREIGN KEY (household_id, assignee_user_id)
        REFERENCES household_members (household_id, user_id) ON DELETE SET NULL (assignee_user_id),
    CONSTRAINT fk_chores__created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT uq_chores__id_household_id UNIQUE (id, household_id),
    CONSTRAINT ck_chores__title_length CHECK (char_length(title) BETWEEN 1 AND 120),
    CONSTRAINT ck_chores__category CHECK (category IN (
        'CLEANING', 'KITCHEN', 'LAUNDRY', 'PLANTS', 'PETS', 'MAINTENANCE', 'OTHER')),
    CONSTRAINT ck_chores__recurrence_type CHECK (recurrence_type IN ('DAILY', 'WEEKLY', 'MONTHLY', 'EVERY_N_DAYS')),
    CONSTRAINT ck_chores__recurrence_weekdays CHECK (recurrence_weekdays BETWEEN 1 AND 127),
    CONSTRAINT ck_chores__recurrence_month_day CHECK (recurrence_month_day BETWEEN 1 AND 31),
    CONSTRAINT ck_chores__recurrence_interval_days CHECK (recurrence_interval_days BETWEEN 2 AND 365),
    CONSTRAINT ck_chores__recurrence_fields CHECK (
        (recurrence_weekdays IS NOT NULL) = (recurrence_type = 'WEEKLY')
        AND (recurrence_month_day IS NOT NULL) = (recurrence_type = 'MONTHLY')
        AND (recurrence_interval_days IS NOT NULL) = (recurrence_type = 'EVERY_N_DAYS'))
);

CREATE INDEX ix_chores__household_id ON chores (household_id);

CREATE TABLE chore_occurrences (
    id                   uuid        PRIMARY KEY,
    household_id         uuid        NOT NULL,
    chore_id             uuid        NOT NULL,
    scheduled_date       date        NOT NULL,
    due_date             date        NOT NULL,
    due_time             time,
    assignee_user_id     uuid,
    status               text        NOT NULL DEFAULT 'PENDING',
    completed_by_user_id uuid,
    completed_at         timestamptz,
    remind_at            timestamptz,
    reminder_sent_at     timestamptz,
    created_at           timestamptz NOT NULL DEFAULT now(),
    updated_at           timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_chore_occurrences__chore_id FOREIGN KEY (chore_id, household_id)
        REFERENCES chores (id, household_id) ON DELETE CASCADE,
    CONSTRAINT fk_chore_occurrences__assignee_user_id FOREIGN KEY (household_id, assignee_user_id)
        REFERENCES household_members (household_id, user_id) ON DELETE SET NULL (assignee_user_id),
    CONSTRAINT fk_chore_occurrences__completed_by_user_id FOREIGN KEY (completed_by_user_id) REFERENCES users (id) ON DELETE SET NULL,
    -- NFR-REL-01: one occurrence per chore per scheduled date, even if the daily job runs twice
    CONSTRAINT uq_chore_occurrences__chore_id_scheduled_date UNIQUE (chore_id, scheduled_date),
    CONSTRAINT ck_chore_occurrences__status CHECK (status IN ('PENDING', 'DONE', 'MISSED')),
    CONSTRAINT ck_chore_occurrences__completed_at CHECK ((status = 'DONE') = (completed_at IS NOT NULL))
);

CREATE INDEX ix_chore_occurrences__household_id_due_date ON chore_occurrences (household_id, due_date);
CREATE INDEX ix_chore_occurrences__assignee_due_date ON chore_occurrences (assignee_user_id, due_date)
    WHERE status <> 'DONE';
CREATE INDEX ix_chore_occurrences__remind_at_pending ON chore_occurrences (remind_at)
    WHERE reminder_sent_at IS NULL AND status = 'PENDING';
