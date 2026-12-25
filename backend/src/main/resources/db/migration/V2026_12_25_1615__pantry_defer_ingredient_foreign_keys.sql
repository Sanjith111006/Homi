-- Deleting a household (DR-04) or its last member's account cascades to its custom ingredients and to
-- the pantry items and recipes that use them. ON DELETE RESTRICT is checked at once, before those rows
-- are gone, so the delete failed. Checked at commit instead: an ingredient still in use stays protected.
ALTER TABLE pantry_items
    DROP CONSTRAINT fk_pantry_items__ingredient_id,
    ADD CONSTRAINT fk_pantry_items__ingredient_id FOREIGN KEY (ingredient_id) REFERENCES ingredients (id)
        ON DELETE NO ACTION DEFERRABLE INITIALLY DEFERRED;

ALTER TABLE recipe_ingredients
    DROP CONSTRAINT fk_recipe_ingredients__ingredient_id,
    ADD CONSTRAINT fk_recipe_ingredients__ingredient_id FOREIGN KEY (ingredient_id) REFERENCES ingredients (id)
        ON DELETE NO ACTION DEFERRABLE INITIALLY DEFERRED;
