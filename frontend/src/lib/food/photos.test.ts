import { describe, expect, it } from 'vitest';
import { INGREDIENT_PHOTOS, RECIPE_PHOTOS } from './photoManifest';
import { foodSlug, ingredientPhoto, recipePhoto } from './photos';

describe('food photos (ADR 0033)', () => {
  it('has a file for every photo in the manifest', () => {
    const files = new Set(Object.keys(import.meta.glob('/public/food/**/*.webp')));
    const missing = [...INGREDIENT_PHOTOS.map((s) => `ingredients/${s}`), ...RECIPE_PHOTOS.map((s) => `recipes/${s}`)].filter((p) => !files.has(`/public/food/${p}.webp`));
    expect(missing).toEqual([]);
    expect(INGREDIENT_PHOTOS.length).toBeGreaterThan(150);
    expect(RECIPE_PHOTOS.length).toBeGreaterThan(40);
  });

  it('finds an ingredient by name, plural or another common name', () => {
    expect(ingredientPhoto('Tomato')).toBe('/food/ingredients/tomato.webp');
    expect(ingredientPhoto('Tomatoes')).toBe('/food/ingredients/tomato.webp');
    expect(ingredientPhoto('Strawberries')).toBe('/food/ingredients/strawberry.webp');
    expect(ingredientPhoto('Eggplant')).toBe('/food/ingredients/brinjal.webp');
    expect(ingredientPhoto('Dish soap')).toBeNull();
    expect(ingredientPhoto('constructor')).toBeNull();
  });

  it('finds a dish by its name or by the dish inside a longer title', () => {
    expect(recipePhoto('Chicken biryani')).toBe('/food/recipes/chicken_biryani.webp');
    expect(recipePhoto("Mum's chicken biryani")).toBe('/food/recipes/chicken_biryani.webp');
    expect(recipePhoto('Lemongrass curry')).toBeNull();
  });

  it('makes the same slug whatever the accents and punctuation', () => {
    expect(foodSlug('Jalapeño (fresh)')).toBe('jalapeno');
    expect(foodSlug('Hot & sour soup')).toBe('hot_and_sour_soup');
  });
});
