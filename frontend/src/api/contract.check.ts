/**
 * Compile-time drift check between the hand-written types in contract.ts and the generated OpenAPI schema
 * (AGENTS.md §6.1). It has no runtime code. `npm run typecheck` fails here when:
 * - a response field exists on one side only (renamed, added or removed), or
 * - a request body the frontend sends is no longer accepted by the generated request schema.
 * Remove a line once its module's type is re-exported from the generated schema in contract.ts.
 */
import type { components } from './generated/schema';
import type {
  ClothingWrite,
  DeductionLine,
  DeductionPreview,
  IngredientAvailability,
  IngredientRef,
  MealPlan,
  PantryBatch,
  PantryItem,
  PantryLogEntry,
  Recipe,
  RecipeCard,
  RecipeIngredient,
  RecipeWrite,
  ShoppingItem,
  Ingredient,
  ChoreWrite,
  TaskWrite,
} from './contract';

type S = components['schemas'];

/** `true` when A and B have exactly the same field names; otherwise names the fields that differ. */
type SameFields<A, B> = [Exclude<keyof A, keyof B>, Exclude<keyof B, keyof A>] extends [never, never]
  ? true
  : { onlyInFrontend: Exclude<keyof A, keyof B>; onlyInApi: Exclude<keyof B, keyof A> };

/** `true` when every value of A is a valid B (a request the frontend sends is accepted by the API). */
type Accepts<A, B> = [A] extends [B] ? true : { frontendSends: A; apiAccepts: B };

type FieldChecks = {
  IngredientRef: SameFields<IngredientRef, S['IngredientRef']>;
  Ingredient: SameFields<Ingredient, S['Ingredient']>;
  PantryBatch: SameFields<PantryBatch, S['PantryBatch']>;
  PantryItem: SameFields<PantryItem, S['PantryItem']>;
  PantryLogEntry: SameFields<PantryLogEntry, S['PantryLogEntry']>;
  RecipeCard: SameFields<RecipeCard, S['RecipeCard']>;
  Recipe: SameFields<Recipe, S['Recipe']>;
  RecipeIngredient: SameFields<RecipeIngredient, S['RecipeIngredient']>;
  IngredientAvailability: SameFields<IngredientAvailability, S['IngredientAvailability']>;
  MealPlan: SameFields<MealPlan, S['MealPlan']>;
  DeductionLine: SameFields<DeductionLine, S['DeductionLine']>;
  DeductionPreview: SameFields<DeductionPreview, S['DeductionPreview']>;
  ShoppingItem: SameFields<ShoppingItem, S['ShoppingItem']>;
  ShoppingSource: SameFields<ShoppingItem['sources'][number], S['ShoppingItemSource']>;
};

type RequestChecks = {
  TaskCreate: Accepts<Omit<TaskWrite, 'version'>, S['CreateTaskRequest']>;
  ChoreCreate: Accepts<Omit<ChoreWrite, 'version'>, S['CreateChoreRequest']>;
  // The frontend sends `null` for an empty description or name, which clears it on PATCH (API.md §2.3, "null =
  // clear"). The create schemas do not accept null, so it is compared without; the wardrobe PATCH schema does.
  RecipeCreate: Accepts<Omit<RecipeWrite, 'version' | 'description'> & { description?: string }, S['CreateRecipeRequest']>;
  ClothingCreate: Accepts<Omit<ClothingWrite, 'name'> & { name?: string }, S['CreateItemRequest']>;
  ClothingUpdate: Accepts<Partial<ClothingWrite>, S['UpdateClothingItemRequest']>;
};

type AllTrue<T> = { [K in keyof T]: T[K] extends true ? true : T[K] };
/** Hover the error on these lines to see which fields differ. */
export const fieldChecks: AllTrue<FieldChecks> extends Record<keyof FieldChecks, true> ? true : AllTrue<FieldChecks> = true;
export const requestChecks: AllTrue<RequestChecks> extends Record<keyof RequestChecks, true> ? true : AllTrue<RequestChecks> = true;
