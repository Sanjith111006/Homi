-- Helper used by check constraints on text[] columns that hold ordered text items
-- (recipe steps, template steps). CHECK constraints cannot contain subqueries, so the
-- per-item length rule lives in an IMMUTABLE function.
CREATE FUNCTION text_items_length_between(items text[], min_length integer, max_length integer)
    RETURNS boolean
    LANGUAGE sql
    IMMUTABLE
    STRICT
AS $$
    SELECT array_position(items, NULL) IS NULL
       AND coalesce((SELECT bool_and(char_length(item) BETWEEN min_length AND max_length)
                     FROM unnest(items) AS item), true)
$$;
