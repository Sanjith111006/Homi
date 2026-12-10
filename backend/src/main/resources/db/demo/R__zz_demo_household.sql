-- Demo household (DR-07, DATABASE.md §11.4). Loaded only in the dev and demo profiles, never in prod.
--
-- Covers journeys J1–J8: items expiring tomorrow and one already expired, a low-stock and an
-- out-of-stock item, tonight's meal plan, a shopping list, a laundry task mid-way, a missed task
-- and a missed chore, a wardrobe with enough items for outfits, and simulated devices.
--
-- Fictional people only; every email is @example.com (DATABASE.md §10).
-- Fixed UUIDs: de000000-0000-4000-8000-<table block><row>.
--
-- Reset semantics: this script deletes and recreates the demo household and its three users.
-- Flyway reruns a repeatable script only when its content changes, so dates are relative to the
-- day it last ran. To refresh the dates on a demo database, change this file (for example the
-- "Refreshed" line below) and redeploy.
-- Refreshed: 2026-12-10
--
-- Login: password_hash holds a value no hash check can match, so the demo users cannot sign in
-- until the accounts module (Person 2) sets a demo password from an environment variable.
-- A real password or hash is never committed.
--
-- Order: Flyway runs repeatable scripts alphabetically by description, whatever their folder.
-- The "zz_" prefix makes this run after R__seed_ingredients and R__seed_recipes, which it needs.

-- Fail clearly instead of with a foreign-key error if the seeds have not run.
DO $$
DECLARE
    missing text[];
BEGIN
    SELECT array_agg(k) INTO missing
    FROM unnest(ARRAY['tomato', 'spinach', 'paneer', 'milk', 'onion', 'potato', 'rice', 'toor_dal', 'eggs',
                      'curd', 'wheat_flour', 'garlic', 'ginger', 'green_chilli', 'coriander_leaves', 'butter',
                      'cumin_seeds', 'salt', 'water', 'sugar', 'cooking_oil', 'turmeric', 'red_chilli_powder']) AS k
    WHERE NOT EXISTS (SELECT 1 FROM ingredients WHERE seed_key = k);
    IF missing IS NOT NULL THEN
        RAISE EXCEPTION 'R__zz_demo_household: ingredient seeds missing (%). It must run after R__seed_ingredients.', missing;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM recipes WHERE seed_key = 'palak_paneer')
       OR NOT EXISTS (SELECT 1 FROM recipes WHERE seed_key = 'dal_tadka') THEN
        RAISE EXCEPTION 'R__zz_demo_household: recipe seeds missing. It must run after R__seed_recipes.';
    END IF;
END
$$;

-- Remove the previous demo data. Everything the household owns cascades; the users' own rows too.
DELETE FROM households WHERE id = 'de000000-0000-4000-8000-000000000001';
DELETE FROM users WHERE id IN (
    'de000000-0000-4000-8000-000000000101',
    'de000000-0000-4000-8000-000000000102',
    'de000000-0000-4000-8000-000000000103');

-- J1: the household and its members --------------------------------------------------------------

INSERT INTO households (id, name, invite_code, timezone, dietary_preference, preferred_cuisines, next_member_colour)
VALUES ('de000000-0000-4000-8000-000000000001', 'The Demo Home', 'DEMK23', 'Asia/Kolkata',
        NULL, '{INDIAN,ITALIAN}', 4);

INSERT INTO users (id, name, email, password_hash, briefing_time) VALUES
    ('de000000-0000-4000-8000-000000000101', 'Asha Demo',  'asha.demo@example.com',  '!demo-login-disabled', '07:00'),
    ('de000000-0000-4000-8000-000000000102', 'Ravi Demo',  'ravi.demo@example.com',  '!demo-login-disabled', '07:30'),
    ('de000000-0000-4000-8000-000000000103', 'Meera Demo', 'meera.demo@example.com', '!demo-login-disabled', '08:00');

INSERT INTO household_members (user_id, household_id, role, colour_index) VALUES
    ('de000000-0000-4000-8000-000000000101', 'de000000-0000-4000-8000-000000000001', 'OWNER',  1),
    ('de000000-0000-4000-8000-000000000102', 'de000000-0000-4000-8000-000000000001', 'MEMBER', 2),
    ('de000000-0000-4000-8000-000000000103', 'de000000-0000-4000-8000-000000000001', 'MEMBER', 3);

INSERT INTO household_pantry_staples (household_id, ingredient_id)
SELECT 'de000000-0000-4000-8000-000000000001', i.id
FROM ingredients AS i
WHERE i.seed_key IN ('salt', 'water', 'sugar', 'cooking_oil', 'turmeric', 'red_chilli_powder');

-- J2 / J3: pantry ----------------------------------------------------------------------------------
-- (item id, ingredient seed key, unit, low-stock threshold, storage, out of stock since)

INSERT INTO pantry_items (id, household_id, ingredient_id, unit, low_stock_threshold, storage_location,
                          out_of_stock_since, updated_by_user_id)
SELECT p.id::uuid, 'de000000-0000-4000-8000-000000000001', i.id, p.unit, p.threshold, p.storage,
       CASE WHEN p.out_of_stock THEN CURRENT_DATE - 2 END, 'de000000-0000-4000-8000-000000000101'
FROM (VALUES
    ('de000000-0000-4000-8000-000000000201', 'tomato',           'G',   500,  'FRIDGE', false),
    ('de000000-0000-4000-8000-000000000202', 'spinach',          'G',   200,  'FRIDGE', false),
    ('de000000-0000-4000-8000-000000000203', 'paneer',           'G',   200,  'FRIDGE', false),
    ('de000000-0000-4000-8000-000000000204', 'milk',             'ML',  500,  'FRIDGE', false),
    ('de000000-0000-4000-8000-000000000205', 'onion',            'G',   500,  'SHELF',  false),
    ('de000000-0000-4000-8000-000000000206', 'potato',           'G',   500,  'SHELF',  false),
    ('de000000-0000-4000-8000-000000000207', 'rice',             'G',   1000, 'SHELF',  false),
    ('de000000-0000-4000-8000-000000000208', 'toor_dal',         'G',   500,  'SHELF',  false),
    ('de000000-0000-4000-8000-000000000209', 'eggs',             'PCS', 6,    'FRIDGE', true),
    ('de000000-0000-4000-8000-000000000210', 'curd',             'G',   200,  'FRIDGE', false),
    ('de000000-0000-4000-8000-000000000211', 'wheat_flour',      'G',   1000, 'SHELF',  false),
    ('de000000-0000-4000-8000-000000000212', 'garlic',           'G',   50,   'SHELF',  false),
    ('de000000-0000-4000-8000-000000000213', 'ginger',           'G',   50,   'FRIDGE', false),
    ('de000000-0000-4000-8000-000000000214', 'green_chilli',     'G',   30,   'FRIDGE', false),
    ('de000000-0000-4000-8000-000000000215', 'coriander_leaves', 'G',   20,   'FRIDGE', false),
    ('de000000-0000-4000-8000-000000000216', 'butter',           'G',   100,  'FRIDGE', false),
    ('de000000-0000-4000-8000-000000000217', 'cumin_seeds',      'G',   50,   'SHELF',  false)
) AS p (id, seed_key, unit, threshold, storage, out_of_stock)
JOIN ingredients AS i ON i.seed_key = p.seed_key;

-- (batch id, item id, quantity, days until expiry; NULL = no expiry)
INSERT INTO pantry_batches (id, household_id, pantry_item_id, quantity, expiry_date)
SELECT b.id::uuid, 'de000000-0000-4000-8000-000000000001', b.item::uuid, b.quantity, CURRENT_DATE + b.days
FROM (VALUES
    ('de000000-0000-4000-8000-000000000301', 'de000000-0000-4000-8000-000000000201', 1000, 1),    -- tomatoes expire tomorrow
    ('de000000-0000-4000-8000-000000000302', 'de000000-0000-4000-8000-000000000202', 250,  1),    -- spinach expires tomorrow
    ('de000000-0000-4000-8000-000000000303', 'de000000-0000-4000-8000-000000000203', 200,  2),
    ('de000000-0000-4000-8000-000000000304', 'de000000-0000-4000-8000-000000000204', 500,  -1),   -- milk already expired
    ('de000000-0000-4000-8000-000000000305', 'de000000-0000-4000-8000-000000000204', 1000, 4),
    ('de000000-0000-4000-8000-000000000306', 'de000000-0000-4000-8000-000000000205', 2000, NULL),
    ('de000000-0000-4000-8000-000000000307', 'de000000-0000-4000-8000-000000000206', 1500, NULL),
    ('de000000-0000-4000-8000-000000000308', 'de000000-0000-4000-8000-000000000207', 5000, NULL),
    ('de000000-0000-4000-8000-000000000309', 'de000000-0000-4000-8000-000000000208', 300,  NULL), -- toor dal below threshold
    ('de000000-0000-4000-8000-000000000310', 'de000000-0000-4000-8000-000000000210', 400,  3),
    ('de000000-0000-4000-8000-000000000311', 'de000000-0000-4000-8000-000000000211', 3000, NULL),
    ('de000000-0000-4000-8000-000000000312', 'de000000-0000-4000-8000-000000000212', 100,  NULL),
    ('de000000-0000-4000-8000-000000000313', 'de000000-0000-4000-8000-000000000213', 100,  10),
    ('de000000-0000-4000-8000-000000000314', 'de000000-0000-4000-8000-000000000214', 50,   5),
    ('de000000-0000-4000-8000-000000000315', 'de000000-0000-4000-8000-000000000215', 50,   2),
    ('de000000-0000-4000-8000-000000000316', 'de000000-0000-4000-8000-000000000216', 100,  20),
    ('de000000-0000-4000-8000-000000000317', 'de000000-0000-4000-8000-000000000217', 100,  NULL)
) AS b (id, item, quantity, days);

INSERT INTO pantry_log (id, household_id, pantry_item_id, change_amount, reason, user_id, created_at) VALUES
    ('de000000-0000-4000-8000-000000000401', 'de000000-0000-4000-8000-000000000001',
     'de000000-0000-4000-8000-000000000201', 1000, 'SHOPPING', 'de000000-0000-4000-8000-000000000102', now() - interval '1 day'),
    ('de000000-0000-4000-8000-000000000402', 'de000000-0000-4000-8000-000000000001',
     'de000000-0000-4000-8000-000000000208', -200, 'COOKED', 'de000000-0000-4000-8000-000000000101', now() - interval '1 day'),
    ('de000000-0000-4000-8000-000000000403', 'de000000-0000-4000-8000-000000000001',
     'de000000-0000-4000-8000-000000000209', -6, 'MANUAL', 'de000000-0000-4000-8000-000000000103', now() - interval '2 days');

-- J2: meal plans (tonight's dinner planned, yesterday's cooked) ------------------------------------

INSERT INTO meal_plans (id, household_id, recipe_id, recipe_name, planned_date, planned_time, servings, status,
                        cooked_at, created_by_user_id)
SELECT m.id::uuid, 'de000000-0000-4000-8000-000000000001', r.id, r.name, CURRENT_DATE + m.days, m.at::time,
       m.servings, m.status,
       CASE WHEN m.status = 'COOKED' THEN ((CURRENT_DATE + m.days) + time '20:30') AT TIME ZONE 'Asia/Kolkata' END,
       'de000000-0000-4000-8000-000000000101'
FROM (VALUES
    ('de000000-0000-4000-8000-000000000501', 'palak_paneer', 0,  '20:00', 3, 'PLANNED'),
    ('de000000-0000-4000-8000-000000000502', 'dal_tadka',    -1, '20:00', 3, 'COOKED')
) AS m (id, seed_key, days, at, servings, status)
JOIN recipes AS r ON r.seed_key = m.seed_key;

INSERT INTO favourite_recipes (user_id, recipe_id)
SELECT 'de000000-0000-4000-8000-000000000101', r.id FROM recipes AS r WHERE r.seed_key IN ('palak_paneer', 'aloo_paratha');

-- J3: shopping list ----------------------------------------------------------------------------------

INSERT INTO shopping_items (id, household_id, ingredient_id, custom_name, quantity, unit, added_by_user_id,
                            bought, bought_at, bought_by_user_id)
SELECT s.id::uuid, 'de000000-0000-4000-8000-000000000001', i.id, s.custom_name, s.quantity, s.unit,
       s.added_by::uuid, s.bought, CASE WHEN s.bought THEN now() - interval '1 day' END,
       CASE WHEN s.bought THEN 'de000000-0000-4000-8000-000000000102'::uuid END
FROM (VALUES
    ('de000000-0000-4000-8000-000000000601', 'eggs',     NULL,        12,   'PCS', NULL,                                   false),
    ('de000000-0000-4000-8000-000000000602', 'toor_dal', NULL,        1000, 'G',   NULL,                                   false),
    ('de000000-0000-4000-8000-000000000603', NULL,       'Dish soap', NULL, NULL,  'de000000-0000-4000-8000-000000000103', false),
    ('de000000-0000-4000-8000-000000000604', 'tomato',   NULL,        1000, 'G',   'de000000-0000-4000-8000-000000000102', true)
) AS s (id, seed_key, custom_name, quantity, unit, added_by, bought)
LEFT JOIN ingredients AS i ON i.seed_key = s.seed_key;

INSERT INTO shopping_item_sources (id, shopping_item_id, source, quantity) VALUES
    ('de000000-0000-4000-8000-000000000611', 'de000000-0000-4000-8000-000000000601', 'LOW_STOCK', 12),
    ('de000000-0000-4000-8000-000000000612', 'de000000-0000-4000-8000-000000000602', 'LOW_STOCK', 1000),
    ('de000000-0000-4000-8000-000000000613', 'de000000-0000-4000-8000-000000000603', 'MANUAL',    NULL),
    ('de000000-0000-4000-8000-000000000614', 'de000000-0000-4000-8000-000000000604', 'MANUAL',    1000);

-- J4 / J6 / J8: tasks --------------------------------------------------------------------------------

INSERT INTO tasks (id, household_id, user_id, title, due_date, due_time, priority, status, completed_at,
                   reminder_offset_minutes, remind_at, recurrence_type, series_id) VALUES
    -- J4: laundry, mid-way (steps below)
    ('de000000-0000-4000-8000-000000000701', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000101',
     'Do the laundry', CURRENT_DATE, '10:00', 'HIGH', 'PENDING', NULL, NULL, NULL, 'NONE', NULL),
    -- J8: missed yesterday
    ('de000000-0000-4000-8000-000000000702', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000102',
     'Pay the electricity bill', CURRENT_DATE - 1, '18:00', 'HIGH', 'PENDING', NULL, NULL, NULL, 'NONE', NULL),
    -- J6: daily morning routine
    ('de000000-0000-4000-8000-000000000703', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000101',
     'Morning yoga', CURRENT_DATE, '06:30', 'MEDIUM', 'PENDING', NULL, 15,
     (CURRENT_DATE + time '06:15') AT TIME ZONE 'Asia/Kolkata', 'DAILY', 'de000000-0000-4000-8000-000000000799'),
    ('de000000-0000-4000-8000-000000000704', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000103',
     'Submit the project report', CURRENT_DATE + 1, NULL, 'MEDIUM', 'PENDING', NULL, NULL, NULL, 'NONE', NULL),
    ('de000000-0000-4000-8000-000000000705', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000103',
     'Return library books', CURRENT_DATE - 2, NULL, 'LOW', 'DONE', now() - interval '2 days', NULL, NULL, 'NONE', NULL);

INSERT INTO tasks (id, household_id, user_id, parent_task_id, step_order, title, status, completed_at) VALUES
    ('de000000-0000-4000-8000-000000000711', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000101',
     'de000000-0000-4000-8000-000000000701', 1, 'Load the washing machine', 'DONE', now() - interval '1 hour'),
    ('de000000-0000-4000-8000-000000000712', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000101',
     'de000000-0000-4000-8000-000000000701', 2, 'Hang the clothes to dry', 'PENDING', NULL),
    ('de000000-0000-4000-8000-000000000713', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000101',
     'de000000-0000-4000-8000-000000000701', 3, 'Fold and put away', 'PENDING', NULL);

-- J5: chores (one missed yesterday) ------------------------------------------------------------------

INSERT INTO chores (id, household_id, title, category, recurrence_type, recurrence_weekdays, recurrence_interval_days,
                    start_date, due_time, assignee_user_id, created_by_user_id) VALUES
    ('de000000-0000-4000-8000-000000000801', 'de000000-0000-4000-8000-000000000001', 'Water the plants', 'PLANTS',
     'DAILY', NULL, NULL, CURRENT_DATE - 7, '08:00',
     'de000000-0000-4000-8000-000000000102', 'de000000-0000-4000-8000-000000000101'),
    -- Weekly on today's weekday (Monday = 1 … Sunday = 64)
    ('de000000-0000-4000-8000-000000000802', 'de000000-0000-4000-8000-000000000001', 'Deep-clean the kitchen', 'KITCHEN',
     'WEEKLY', (1 << (extract(isodow FROM CURRENT_DATE)::int - 1))::smallint, NULL, CURRENT_DATE - 14, '11:00',
     'de000000-0000-4000-8000-000000000101', 'de000000-0000-4000-8000-000000000101'),
    ('de000000-0000-4000-8000-000000000803', 'de000000-0000-4000-8000-000000000001', 'Take out the recycling', 'CLEANING',
     'EVERY_N_DAYS', NULL, 2, CURRENT_DATE - 6, NULL,
     'de000000-0000-4000-8000-000000000103', 'de000000-0000-4000-8000-000000000101');

INSERT INTO chore_occurrences (id, household_id, chore_id, scheduled_date, due_date, due_time, assignee_user_id,
                               status, completed_by_user_id, completed_at) VALUES
    ('de000000-0000-4000-8000-000000000811', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000801',
     CURRENT_DATE - 1, CURRENT_DATE - 1, '08:00', 'de000000-0000-4000-8000-000000000102', 'MISSED', NULL, NULL),
    ('de000000-0000-4000-8000-000000000812', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000801',
     CURRENT_DATE, CURRENT_DATE, '08:00', 'de000000-0000-4000-8000-000000000102', 'PENDING', NULL, NULL),
    ('de000000-0000-4000-8000-000000000813', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000802',
     CURRENT_DATE, CURRENT_DATE, '11:00', 'de000000-0000-4000-8000-000000000101', 'PENDING', NULL, NULL),
    ('de000000-0000-4000-8000-000000000814', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000803',
     CURRENT_DATE, CURRENT_DATE, NULL, 'de000000-0000-4000-8000-000000000103', 'DONE',
     'de000000-0000-4000-8000-000000000103', now() - interval '3 hours');

-- J7: wardrobe ---------------------------------------------------------------------------------------

INSERT INTO clothing_items (id, household_id, user_id, name, category, colour, occasions, seasons, last_worn_on) VALUES
    ('de000000-0000-4000-8000-000000000901', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000101',
     'White cotton shirt', 'TOP', 'WHITE', '{COLLEGE_OFFICE,CASUAL}', '{ALL}', CURRENT_DATE - 5),
    ('de000000-0000-4000-8000-000000000902', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000101',
     'Navy T-shirt', 'TOP', 'NAVY', '{CASUAL,GYM}', '{SUMMER,MONSOON}', CURRENT_DATE - 3),
    ('de000000-0000-4000-8000-000000000903', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000101',
     'Maroon kurta', 'TOP', 'MAROON', '{ETHNIC_FESTIVE}', '{ALL}', NULL),
    ('de000000-0000-4000-8000-000000000904', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000101',
     'Blue jeans', 'BOTTOM', 'BLUE', '{CASUAL,COLLEGE_OFFICE}', '{ALL}', CURRENT_DATE - 3),
    ('de000000-0000-4000-8000-000000000905', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000101',
     'Beige trousers', 'BOTTOM', 'BEIGE', '{COLLEGE_OFFICE,FORMAL}', '{ALL}', CURRENT_DATE - 5),
    ('de000000-0000-4000-8000-000000000906', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000101',
     'Black dress', 'DRESS', 'BLACK', '{PARTY,FORMAL}', '{ALL}', NULL),
    ('de000000-0000-4000-8000-000000000907', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000101',
     'White sneakers', 'FOOTWEAR', 'WHITE', '{CASUAL,COLLEGE_OFFICE,GYM}', '{ALL}', CURRENT_DATE - 3),
    ('de000000-0000-4000-8000-000000000908', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000101',
     'Black formal shoes', 'FOOTWEAR', 'BLACK', '{FORMAL,COLLEGE_OFFICE}', '{ALL}', CURRENT_DATE - 5),
    ('de000000-0000-4000-8000-000000000909', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000101',
     'Grey hoodie', 'OUTERWEAR', 'GREY', '{CASUAL}', '{WINTER,MONSOON}', NULL),
    ('de000000-0000-4000-8000-000000000910', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000102',
     'Olive polo', 'TOP', 'OLIVE', '{CASUAL,COLLEGE_OFFICE}', '{ALL}', NULL),
    ('de000000-0000-4000-8000-000000000911', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000102',
     'Black chinos', 'BOTTOM', 'BLACK', '{CASUAL,COLLEGE_OFFICE}', '{ALL}', NULL),
    ('de000000-0000-4000-8000-000000000912', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000102',
     'Brown loafers', 'FOOTWEAR', 'BROWN', '{CASUAL,COLLEGE_OFFICE}', '{ALL}', NULL);

INSERT INTO outfits (id, household_id, user_id, occasion, saved) VALUES
    ('de000000-0000-4000-8000-000000000951', 'de000000-0000-4000-8000-000000000001',
     'de000000-0000-4000-8000-000000000101', 'CASUAL', true);

INSERT INTO outfit_items (outfit_id, clothing_item_id) VALUES
    ('de000000-0000-4000-8000-000000000951', 'de000000-0000-4000-8000-000000000902'),
    ('de000000-0000-4000-8000-000000000951', 'de000000-0000-4000-8000-000000000904'),
    ('de000000-0000-4000-8000-000000000951', 'de000000-0000-4000-8000-000000000907');

INSERT INTO outfit_wears (outfit_id, worn_on) VALUES
    ('de000000-0000-4000-8000-000000000951', CURRENT_DATE - 3);

-- J6: simulated devices ------------------------------------------------------------------------------

INSERT INTO devices (id, household_id, name, type, room, is_on, last_changed_at, last_changed_by_user_id) VALUES
    ('de000000-0000-4000-8000-000000001001', 'de000000-0000-4000-8000-000000000001', 'Ceiling light', 'LIGHT', 'Living room',
     false, NULL, NULL),
    ('de000000-0000-4000-8000-000000001002', 'de000000-0000-4000-8000-000000000001', 'Fan', 'FAN', 'Bedroom',
     false, NULL, NULL),
    ('de000000-0000-4000-8000-000000001003', 'de000000-0000-4000-8000-000000000001', 'AC', 'AC', 'Bedroom',
     true, now() - interval '1 hour', 'de000000-0000-4000-8000-000000000101'),
    ('de000000-0000-4000-8000-000000001004', 'de000000-0000-4000-8000-000000000001', 'Washing machine', 'WASHING_MACHINE',
     'Utility', false, NULL, NULL),
    ('de000000-0000-4000-8000-000000001005', 'de000000-0000-4000-8000-000000000001', 'Porch light', 'LIGHT', 'Porch',
     false, NULL, NULL);

-- Porch light on at 18:30 and off at 23:00 every day; next_run_at is the next one from now.
INSERT INTO device_schedules (id, household_id, device_id, turn_on, time_of_day, weekdays, next_run_at)
SELECT s.id::uuid, 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000001005', s.turn_on, s.at::time, 127,
       CASE WHEN (CURRENT_DATE + s.at::time) AT TIME ZONE 'Asia/Kolkata' > now()
            THEN (CURRENT_DATE + s.at::time) AT TIME ZONE 'Asia/Kolkata'
            ELSE (CURRENT_DATE + 1 + s.at::time) AT TIME ZONE 'Asia/Kolkata' END
FROM (VALUES
    ('de000000-0000-4000-8000-000000001011', true,  '18:30'),
    ('de000000-0000-4000-8000-000000001012', false, '23:00')
) AS s (id, turn_on, at);

INSERT INTO device_state_log (id, household_id, device_id, is_on, source, user_id, created_at) VALUES
    ('de000000-0000-4000-8000-000000001021', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000001003',
     true, 'USER', 'de000000-0000-4000-8000-000000000101', now() - interval '1 hour');

-- Notifications ----------------------------------------------------------------------------------------

INSERT INTO notifications (id, household_id, user_id, type, title, body, link_path, dedupe_key, created_at) VALUES
    ('de000000-0000-4000-8000-000000001101', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000101',
     'EXPIRY_ALERT', 'Tomato and Spinach expire tomorrow', 'Cook something with them tonight.', '/pantry',
     'demo:expiry:asha', now() - interval '2 hours'),
    ('de000000-0000-4000-8000-000000001102', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000102',
     'CHORE_MISSED', 'You missed "Water the plants" yesterday', NULL, '/chores',
     'demo:chore-missed:ravi', now() - interval '10 hours'),
    ('de000000-0000-4000-8000-000000001103', 'de000000-0000-4000-8000-000000000001', 'de000000-0000-4000-8000-000000000101',
     'LOW_STOCK', 'Toor dal is running low', 'Added to the shopping list.', '/shopping',
     'demo:low-stock:asha', now() - interval '1 day');
