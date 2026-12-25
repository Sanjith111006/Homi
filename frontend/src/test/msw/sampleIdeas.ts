import type { RecipeIdea } from '@/api/contract';

type SampleIdea = Omit<RecipeIdea, 'ingredients'> & { ingredients: Omit<RecipeIdea['ingredients'][number], 'ingredient' | 'state'>[] };

const line = (name: string, quantity: number, unit: SampleIdea['ingredients'][number]['unit'], isEssential = false) => ({ name, quantity, unit, isEssential });

/** What the mock API answers to `POST /recipes/ideas`. Lemongrass isn't in the catalogue on purpose. */
export const SAMPLE_IDEAS: SampleIdea[] = [
  {
    name: 'Tomato shakshuka',
    description: 'Eggs poached in a spiced tomato and capsicum sauce.',
    cuisine: 'OTHER',
    diet: 'EGGETARIAN',
    mealTypes: ['BREAKFAST', 'LUNCH', 'DINNER'],
    prepMinutes: 30,
    difficulty: 'EASY',
    servings: 2,
    steps: ['Soften the onion and capsicum in oil for 6 minutes on medium heat.', 'Add the tomatoes and cook for 10 minutes until thick.', 'Make 4 wells, add the eggs, cover and cook for 6 minutes.'],
    ingredients: [line('Eggs', 4, 'PCS', true), line('Tomato', 400, 'G', true), line('Onion', 100, 'G'), line('Capsicum', 100, 'G')],
  },
  {
    name: 'Paneer and spinach wraps',
    description: 'Warm tortillas filled with spiced paneer and wilted spinach.',
    cuisine: 'INDIAN',
    diet: 'VEGETARIAN',
    mealTypes: ['LUNCH', 'SNACK', 'DINNER'],
    prepMinutes: 25,
    difficulty: 'EASY',
    servings: 2,
    steps: ['Fry the paneer in oil for 4 minutes on medium-high heat until golden.', 'Stir in the spinach for 2 minutes until it wilts.', 'Fill the tortillas, roll them and toast for 1 minute on each side.'],
    ingredients: [line('Paneer', 200, 'G', true), line('Spinach', 150, 'G', true), line('Flour tortillas', 4, 'PCS'), line('Onion', 80, 'G')],
  },
  {
    name: 'Coconut lemongrass vegetable curry',
    description: 'A light coconut curry with crunchy vegetables.',
    cuisine: 'OTHER',
    diet: 'VEGAN',
    mealTypes: ['LUNCH', 'DINNER'],
    prepMinutes: 35,
    difficulty: 'MEDIUM',
    servings: 3,
    steps: ['Fry the lemongrass in oil for 2 minutes on low heat.', 'Add the vegetables and coconut milk and simmer for 15 minutes.', 'Season and serve with rice.'],
    ingredients: [line('Coconut milk', 400, 'ML', true), line('Lemongrass', 2, 'PCS'), line('Carrot', 150, 'G'), line('French beans', 150, 'G')],
  },
  {
    name: 'Banana oat bites',
    description: 'Soft baked bites with banana, oats and almonds.',
    cuisine: 'OTHER',
    diet: 'VEGAN',
    mealTypes: ['BREAKFAST', 'SNACK'],
    prepMinutes: 25,
    difficulty: 'EASY',
    servings: 4,
    steps: ['Mash the bananas and mix in the oats and chopped almonds.', 'Shape 12 bites and bake for 15 minutes at 180 °C.'],
    ingredients: [line('Banana', 2, 'PCS', true), line('Oats', 150, 'G', true), line('Almonds', 40, 'G')],
  },
  {
    name: 'Peanut noodle salad',
    description: 'Cold noodles with cucumber, carrot and a peanut dressing.',
    cuisine: 'OTHER',
    diet: 'VEGAN',
    mealTypes: ['LUNCH', 'DINNER', 'SNACK'],
    prepMinutes: 20,
    difficulty: 'EASY',
    servings: 2,
    steps: ['Cook the noodles for 4 minutes, then rinse them cold.', 'Whisk the peanut butter, soy sauce and a little water.', 'Toss everything with the sliced vegetables.'],
    ingredients: [line('Hakka noodles', 200, 'G', true), line('Peanut butter', 3, 'TBSP', true), line('Cucumber', 100, 'G'), line('Carrot', 80, 'G')],
  },
];
