import type { RecipeIdea } from '@/api/contract';

/** How many of the idea's ingredients the household has, counted like a saved recipe. */
export function haveCount(idea: RecipeIdea): number {
  return idea.ingredients.filter((i) => i.state !== 'MISSING' && i.state !== 'NOT_ENOUGH').length;
}
