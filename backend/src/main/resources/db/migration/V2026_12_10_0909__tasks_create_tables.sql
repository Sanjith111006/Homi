-- DATABASE.md §4.3 tasks (top-level tasks and their steps) and task_templates.
CREATE TABLE tasks (
    id                       uuid        PRIMARY KEY,
    household_id             uuid        NOT NULL,
    user_id                  uuid        NOT NULL,
    parent_task_id           uuid,
    step_order               smallint,
    title                    text        NOT NULL,
    notes                    text,
    due_date                 date,
    due_time                 time,
    priority                 text        NOT NULL DEFAULT 'MEDIUM',
    status                   text        NOT NULL DEFAULT 'PENDING',
    completed_at             timestamptz,
    reminder_offset_minutes  smallint,
    remind_at                timestamptz,
    reminder_sent_at         timestamptz,
    recurrence_type          text        NOT NULL DEFAULT 'NONE',
    recurrence_weekdays      smallint,
    recurrence_month_day     smallint,
    recurrence_interval_days smallint,
    series_id                uuid,
    source                   text        NOT NULL DEFAULT 'MANUAL',
    source_key               text,
    meal_plan_id             uuid,
    version                  integer     NOT NULL DEFAULT 0,
    created_at               timestamptz NOT NULL DEFAULT now(),
    updated_at               timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT fk_tasks__household_id FOREIGN KEY (household_id) REFERENCES households (id) ON DELETE CASCADE,
    CONSTRAINT fk_tasks__user_id FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_tasks__parent_task_id FOREIGN KEY (parent_task_id) REFERENCES tasks (id) ON DELETE CASCADE,
    CONSTRAINT fk_tasks__meal_plan_id FOREIGN KEY (meal_plan_id) REFERENCES meal_plans (id) ON DELETE SET NULL,
    CONSTRAINT uq_tasks__parent_task_id_step_order UNIQUE (parent_task_id, step_order),
    -- NFR-REL-01: the scheduler can never create the same occurrence twice
    CONSTRAINT uq_tasks__series_id_due_date UNIQUE (series_id, due_date),
    -- FR-INT-01: rule-created tasks are idempotent
    CONSTRAINT uq_tasks__source_key UNIQUE (source_key),
    CONSTRAINT uq_tasks__meal_plan_id UNIQUE (meal_plan_id),
    CONSTRAINT ck_tasks__step_order CHECK (step_order BETWEEN 1 AND 20),
    CONSTRAINT ck_tasks__title_length CHECK (char_length(title) BETWEEN 1 AND 120),
    CONSTRAINT ck_tasks__notes_length CHECK (char_length(notes) <= 1000),
    CONSTRAINT ck_tasks__priority CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH')),
    CONSTRAINT ck_tasks__status CHECK (status IN ('PENDING', 'DONE', 'SKIPPED')),
    CONSTRAINT ck_tasks__reminder_offset_minutes CHECK (reminder_offset_minutes IN (5, 15, 30, 60)),
    CONSTRAINT ck_tasks__recurrence_type CHECK (recurrence_type IN (
        'NONE', 'DAILY', 'WEEKLY', 'MONTHLY', 'EVERY_N_DAYS')),
    CONSTRAINT ck_tasks__recurrence_weekdays CHECK (recurrence_weekdays BETWEEN 1 AND 127),
    CONSTRAINT ck_tasks__recurrence_month_day CHECK (recurrence_month_day BETWEEN 1 AND 31),
    CONSTRAINT ck_tasks__recurrence_interval_days CHECK (recurrence_interval_days BETWEEN 2 AND 365),
    CONSTRAINT ck_tasks__source CHECK (source IN ('MANUAL', 'TEMPLATE', 'RULE')),
    -- FR-TASK-05: steps are ordered and cannot carry dates, reminders, recurrence or a meal plan
    CONSTRAINT ck_tasks__step_shape CHECK (
        (parent_task_id IS NULL AND step_order IS NULL)
        OR (parent_task_id IS NOT NULL AND step_order IS NOT NULL
            AND due_date IS NULL AND due_time IS NULL AND reminder_offset_minutes IS NULL
            AND series_id IS NULL AND meal_plan_id IS NULL AND recurrence_type = 'NONE')),
    CONSTRAINT ck_tasks__time_needs_date CHECK (due_time IS NULL OR due_date IS NOT NULL),
    CONSTRAINT ck_tasks__reminder_needs_time CHECK (reminder_offset_minutes IS NULL OR due_time IS NOT NULL),
    CONSTRAINT ck_tasks__recurrence_fields CHECK (
        (recurrence_type = 'NONE'
            AND recurrence_weekdays IS NULL AND recurrence_month_day IS NULL
            AND recurrence_interval_days IS NULL AND series_id IS NULL)
        OR (recurrence_type <> 'NONE' AND due_date IS NOT NULL AND series_id IS NOT NULL
            AND (recurrence_weekdays IS NOT NULL) = (recurrence_type = 'WEEKLY')
            AND (recurrence_month_day IS NOT NULL) = (recurrence_type = 'MONTHLY')
            AND (recurrence_interval_days IS NOT NULL) = (recurrence_type = 'EVERY_N_DAYS'))),
    CONSTRAINT ck_tasks__completed_at CHECK ((status = 'DONE') = (completed_at IS NOT NULL))
);

CREATE INDEX ix_tasks__user_id_due_date ON tasks (user_id, due_date) WHERE parent_task_id IS NULL;
CREATE INDEX ix_tasks__remind_at_pending ON tasks (remind_at)
    WHERE reminder_sent_at IS NULL AND status = 'PENDING';

CREATE TABLE task_templates (
    id                      uuid        PRIMARY KEY,
    code                    text        NOT NULL,
    name                    text        NOT NULL,
    default_recurrence_type text        NOT NULL DEFAULT 'NONE',
    steps                   text[]      NOT NULL DEFAULT '{}',
    sort_order              smallint    NOT NULL DEFAULT 0,
    created_at              timestamptz NOT NULL DEFAULT now(),
    updated_at              timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT uq_task_templates__code UNIQUE (code),
    CONSTRAINT ck_task_templates__name_length CHECK (char_length(name) BETWEEN 1 AND 60),
    CONSTRAINT ck_task_templates__default_recurrence_type CHECK (default_recurrence_type IN (
        'NONE', 'DAILY', 'WEEKLY', 'MONTHLY', 'EVERY_N_DAYS')),
    CONSTRAINT ck_task_templates__steps CHECK (cardinality(steps) <= 20
        AND text_items_length_between(steps, 1, 120))
);
