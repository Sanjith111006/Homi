/**
 * Compile-time check that the API accepts the request bodies written by hand in contract.ts (AGENTS.md §6.1). It has no
 * runtime code. `npm run typecheck` fails here when the generated request schema no longer takes what a form sends.
 */
import type { components } from './generated/schema';
import type { ChoreWrite, ClothingWrite, RecipeWrite, TaskWrite } from './contract';

type S = components['schemas'];

/** `true` when every value of A is a valid B (a request the frontend sends is accepted by the API). */
type Accepts<A, B> = [A] extends [B] ? true : { frontendSends: A; apiAccepts: B };

type RequestChecks = {
  TaskCreate: Accepts<Omit<TaskWrite, 'version'>, S['CreateTaskRequest']>;
  ChoreCreate: Accepts<Omit<ChoreWrite, 'version'>, S['CreateChoreRequest']>;
  RecipeCreate: Accepts<Omit<RecipeWrite, 'version'>, S['CreateRecipeRequest']>;
  RecipeUpdate: Accepts<RecipeWrite & { version: number }, S['UpdateRecipeRequest']>;
  // The form sends `null` for an empty name, which clears it on PATCH (API.md §2.3). The create schema does not list
  // null, so it is compared without.
  ClothingCreate: Accepts<Omit<ClothingWrite, 'name'> & { name?: string }, S['CreateItemRequest']>;
  ClothingUpdate: Accepts<Partial<ClothingWrite>, S['UpdateClothingItemRequest']>;
};

type AllTrue<T> = { [K in keyof T]: T[K] extends true ? true : T[K] };
/** Hover the error on this line to see which request differs. */
export const requestChecks: AllTrue<RequestChecks> extends Record<keyof RequestChecks, true> ? true : AllTrue<RequestChecks> = true;
