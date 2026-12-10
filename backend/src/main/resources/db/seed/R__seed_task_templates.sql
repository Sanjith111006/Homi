-- Built-in task templates (FR-TASK-07, DATABASE.md §11.4). Owner: Person 2; reviewed by Person 3.
-- Insert-or-update by code. Never deletes rows.
INSERT INTO task_templates (id, code, name, default_recurrence_type, steps, sort_order)
SELECT gen_random_uuid(), v.code, v.name, v.default_recurrence_type, v.steps::text[], v.sort_order
FROM (VALUES
    ('LAUNDRY',         'Laundry',         'NONE',  '{Wash,Dry,Fold,"Put away"}',                                     1),
    ('MORNING_ROUTINE', 'Morning Routine', 'NONE',  '{"Make bed","Water plants","Prepare breakfast"}',                2),
    ('EVENING_ROUTINE', 'Evening Routine', 'NONE',  '{"Charge devices","Plan tomorrow''s outfit","Tidy kitchen"}',    3),
    ('CHARGE_DEVICES',  'Charge Devices',  'DAILY', '{}',                                                             4)
) AS v(code, name, default_recurrence_type, steps, sort_order)
ON CONFLICT (code) DO UPDATE SET
    name                    = EXCLUDED.name,
    default_recurrence_type = EXCLUDED.default_recurrence_type,
    steps                   = EXCLUDED.steps,
    sort_order              = EXCLUDED.sort_order,
    updated_at              = now();
