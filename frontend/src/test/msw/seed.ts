/**
 * Fictional demo data for the MSW mock API (dev and tests only).
 * Names are fictional and emails use example.com (AGENTS §8.1).
 * Mock login for local development: asha@example.com / homi1234 (a test value, not a real credential).
 */
import type {
  ChoreCategory,
  ClothingCategory,
  ClothingColour, ClothingType,
  Cuisine,
  DeviceType,
  Diet,
  Difficulty,
  IngredientCategory,
  MealType,
  NotificationType,
  Occasion,
  Priority,
  Recurrence,
  Season,
  StorageLocation,
  Unit,
} from '@/api/contract';

export const MOCK_PASSWORD = 'homi1234';
export const MOCK_INVITE_CODE = 'K7P2QX';

export interface SeedIngredient {
  id: string;
  name: string;
  category: IngredientCategory;
  unit: Unit;
  threshold: number;
  aliases?: string[];
}

const ing = (id: string, name: string, category: IngredientCategory, unit: Unit, threshold: number, aliases: string[] = []): SeedIngredient => ({
  id: `ing-${id}`,
  name,
  category,
  unit,
  threshold,
  aliases,
});

export const INGREDIENTS: SeedIngredient[] = [
  ing('onion', 'Onion', 'VEGETABLES', 'PCS', 3, ['pyaz']),
  ing('tomato', 'Tomato', 'VEGETABLES', 'PCS', 3, ['tamatar']),
  ing('potato', 'Potato', 'VEGETABLES', 'PCS', 3, ['aloo']),
  ing('spinach', 'Spinach', 'VEGETABLES', 'G', 100, ['palak']),
  ing('spring-onion', 'Spring onion', 'VEGETABLES', 'G', 50),
  ing('capsicum', 'Capsicum', 'VEGETABLES', 'PCS', 1, ['bell pepper', 'shimla mirch']),
  ing('carrot', 'Carrot', 'VEGETABLES', 'G', 200, ['gajar']),
  ing('green-chilli', 'Green chilli', 'VEGETABLES', 'G', 30, ['hari mirch']),
  ing('ginger', 'Ginger', 'VEGETABLES', 'G', 50, ['adrak']),
  ing('garlic', 'Garlic', 'VEGETABLES', 'G', 50, ['lehsun']),
  ing('coriander', 'Coriander leaves', 'VEGETABLES', 'G', 30, ['dhaniya', 'cilantro']),
  ing('peas', 'Green peas', 'VEGETABLES', 'G', 200, ['matar']),
  ing('mushroom', 'Mushroom', 'VEGETABLES', 'G', 100),
  ing('cauliflower', 'Cauliflower', 'VEGETABLES', 'PCS', 1, ['gobi']),
  ing('lemon', 'Lemon', 'FRUITS', 'PCS', 2, ['nimbu']),
  ing('banana', 'Banana', 'FRUITS', 'PCS', 2, ['kela']),
  ing('apple', 'Apple', 'FRUITS', 'PCS', 2),
  ing('milk', 'Milk', 'DAIRY', 'PACKET', 1, ['doodh']),
  ing('paneer', 'Paneer', 'DAIRY', 'G', 100, ['cottage cheese']),
  ing('curd', 'Curd', 'DAIRY', 'G', 200, ['dahi', 'yogurt']),
  ing('butter', 'Butter', 'DAIRY', 'G', 50),
  ing('cheese', 'Cheese', 'DAIRY', 'G', 50),
  ing('ghee', 'Ghee', 'DAIRY', 'ML', 100),
  ing('cream', 'Fresh cream', 'DAIRY', 'ML', 50, ['malai']),
  ing('eggs', 'Eggs', 'DAIRY', 'PCS', 6, ['anda']),
  ing('rice', 'Rice', 'GRAINS_PULSES', 'G', 500, ['chawal']),
  ing('atta', 'Wheat flour', 'GRAINS_PULSES', 'G', 500, ['atta']),
  ing('toor-dal', 'Toor dal', 'GRAINS_PULSES', 'G', 250, ['arhar dal']),
  ing('moong-dal', 'Moong dal', 'GRAINS_PULSES', 'G', 250),
  ing('rajma', 'Rajma', 'GRAINS_PULSES', 'G', 250, ['kidney beans']),
  ing('poha', 'Poha', 'GRAINS_PULSES', 'G', 200, ['flattened rice']),
  ing('rava', 'Rava', 'GRAINS_PULSES', 'G', 200, ['sooji', 'semolina']),
  ing('pasta', 'Pasta', 'GRAINS_PULSES', 'G', 200),
  ing('noodles', 'Noodles', 'GRAINS_PULSES', 'PACKET', 1),
  ing('oats', 'Oats', 'GRAINS_PULSES', 'G', 200),
  ing('bread', 'Bread', 'BAKERY', 'PACKET', 1),
  ing('turmeric', 'Turmeric', 'SPICES', 'G', 20, ['haldi']),
  ing('cumin', 'Cumin seeds', 'SPICES', 'G', 20, ['jeera']),
  ing('garam-masala', 'Garam masala', 'SPICES', 'G', 20),
  ing('chilli-powder', 'Red chilli powder', 'SPICES', 'G', 20, ['lal mirch']),
  ing('mustard', 'Mustard seeds', 'SPICES', 'G', 20, ['rai']),
  ing('salt', 'Salt', 'SPICES', 'G', 250, ['namak']),
  ing('oil', 'Cooking oil', 'CONDIMENTS', 'ML', 500, ['tel']),
  ing('soy-sauce', 'Soy sauce', 'CONDIMENTS', 'ML', 50),
  ing('vinegar', 'Vinegar', 'CONDIMENTS', 'ML', 50),
  ing('ketchup', 'Tomato ketchup', 'CONDIMENTS', 'ML', 100),
  ing('sugar', 'Sugar', 'CONDIMENTS', 'G', 250, ['cheeni']),
  ing('chicken', 'Chicken', 'MEAT_SEAFOOD', 'G', 250, ['murgh']),
  ing('fish', 'Fish', 'MEAT_SEAFOOD', 'G', 250, ['machli']),
  ing('tea', 'Tea leaves', 'BEVERAGES', 'G', 50, ['chai patti']),
  ing('coffee', 'Coffee', 'BEVERAGES', 'G', 50),
  ing('biscuits', 'Biscuits', 'SNACKS', 'PACKET', 1),
  ing('frozen-peas', 'Frozen peas', 'FROZEN', 'G', 200),
];

/** Default pantry staples (FR-COOK-04). */
export const STAPLE_IDS = ['salt', 'oil', 'turmeric', 'cumin', 'mustard', 'chilli-powder', 'sugar'].map((s) => `ing-${s}`);

export interface SeedPantry {
  ing: string;
  batches: { qty: number; expiresInDays: number | null }[];
  location: StorageLocation | null;
}

export const PANTRY: SeedPantry[] = [
  { ing: 'milk', batches: [{ qty: 2, expiresInDays: 1 }], location: 'FRIDGE' },
  { ing: 'spinach', batches: [{ qty: 200, expiresInDays: 1 }], location: 'FRIDGE' },
  { ing: 'paneer', batches: [{ qty: 250, expiresInDays: 3 }], location: 'FRIDGE' },
  { ing: 'curd', batches: [{ qty: 400, expiresInDays: -1 }], location: 'FRIDGE' },
  { ing: 'butter', batches: [{ qty: 100, expiresInDays: 30 }], location: 'FRIDGE' },
  { ing: 'cheese', batches: [{ qty: 200, expiresInDays: 20 }], location: 'FRIDGE' },
  { ing: 'eggs', batches: [{ qty: 4, expiresInDays: 9 }], location: 'FRIDGE' },
  { ing: 'capsicum', batches: [{ qty: 1, expiresInDays: 4 }], location: 'FRIDGE' },
  { ing: 'green-chilli', batches: [{ qty: 60, expiresInDays: 6 }], location: 'FRIDGE' },
  { ing: 'ginger', batches: [{ qty: 80, expiresInDays: 12 }], location: 'FRIDGE' },
  { ing: 'coriander', batches: [{ qty: 0, expiresInDays: null }], location: 'FRIDGE' },
  { ing: 'peas', batches: [{ qty: 400, expiresInDays: 60 }], location: 'FREEZER' },
  { ing: 'onion', batches: [{ qty: 6, expiresInDays: null }], location: 'SHELF' },
  { ing: 'tomato', batches: [{ qty: 2, expiresInDays: 5 }], location: 'SHELF' },
  { ing: 'potato', batches: [{ qty: 5, expiresInDays: null }], location: 'SHELF' },
  { ing: 'garlic', batches: [{ qty: 100, expiresInDays: null }], location: 'SHELF' },
  { ing: 'banana', batches: [{ qty: 3, expiresInDays: 2 }], location: 'SHELF' },
  { ing: 'bread', batches: [{ qty: 1, expiresInDays: 2 }], location: 'SHELF' },
  { ing: 'rice', batches: [{ qty: 2000, expiresInDays: null }], location: 'SHELF' },
  { ing: 'atta', batches: [{ qty: 1500, expiresInDays: null }], location: 'SHELF' },
  { ing: 'toor-dal', batches: [{ qty: 800, expiresInDays: null }], location: 'SHELF' },
  { ing: 'rajma', batches: [{ qty: 500, expiresInDays: null }], location: 'SHELF' },
  { ing: 'poha', batches: [{ qty: 300, expiresInDays: 90 }], location: 'SHELF' },
  { ing: 'pasta', batches: [{ qty: 500, expiresInDays: 200 }], location: 'SHELF' },
  { ing: 'noodles', batches: [{ qty: 2, expiresInDays: 120 }], location: 'SHELF' },
  { ing: 'soy-sauce', batches: [{ qty: 150, expiresInDays: 180 }], location: 'SHELF' },
  { ing: 'tea', batches: [{ qty: 250, expiresInDays: null }], location: 'SHELF' },
  { ing: 'garam-masala', batches: [{ qty: 80, expiresInDays: null }], location: 'SHELF' },
  { ing: 'oil', batches: [{ qty: 1000, expiresInDays: null }], location: 'SHELF' },
  { ing: 'salt', batches: [{ qty: 800, expiresInDays: null }], location: 'SHELF' },
];

export interface SeedRecipe {
  id: string;
  name: string;
  cuisine: Cuisine;
  diet: Diet;
  mealTypes: MealType[];
  prepMinutes: number;
  difficulty: Difficulty;
  servings: number;
  description: string;
  ingredients: { ing: string; qty: number; essential: boolean }[];
  steps: string[];
}

export const RECIPES: SeedRecipe[] = [
  {
    id: 'rec-paneer-fried-rice',
    name: 'Paneer fried rice',
    cuisine: 'INDO_CHINESE',
    diet: 'VEGETARIAN',
    mealTypes: ['LUNCH', 'DINNER'],
    prepMinutes: 25,
    difficulty: 'EASY',
    servings: 2,
    description: 'Day-old rice tossed with paneer, capsicum and soy sauce on high heat.',
    ingredients: [
      { ing: 'rice', qty: 200, essential: true },
      { ing: 'paneer', qty: 200, essential: true },
      { ing: 'spring-onion', qty: 50, essential: false },
      { ing: 'capsicum', qty: 1, essential: false },
      { ing: 'garlic', qty: 10, essential: false },
      { ing: 'soy-sauce', qty: 15, essential: false },
      { ing: 'oil', qty: 15, essential: false },
    ],
    steps: [
      'Cook the rice and spread it on a plate to cool, or use leftover rice.',
      'Cut the paneer into cubes and shallow fry until golden. Set aside.',
      'Heat oil, add chopped garlic and stir for 30 seconds.',
      'Add sliced capsicum and the white part of the spring onion. Stir fry for 2 minutes on high heat.',
      'Add the rice, soy sauce and salt. Toss well for 3 minutes.',
      'Fold in the paneer and spring onion greens, and serve hot.',
    ],
  },
  {
    id: 'rec-dal-tadka',
    name: 'Dal tadka',
    cuisine: 'INDIAN',
    diet: 'VEGETARIAN',
    mealTypes: ['LUNCH', 'DINNER'],
    prepMinutes: 35,
    difficulty: 'EASY',
    servings: 3,
    description: 'Everyday toor dal finished with a ghee, cumin and garlic tempering.',
    ingredients: [
      { ing: 'toor-dal', qty: 150, essential: true },
      { ing: 'onion', qty: 1, essential: false },
      { ing: 'tomato', qty: 1, essential: false },
      { ing: 'garlic', qty: 10, essential: false },
      { ing: 'cumin', qty: 5, essential: false },
      { ing: 'turmeric', qty: 3, essential: false },
      { ing: 'ghee', qty: 15, essential: false },
    ],
    steps: [
      'Wash the dal and pressure cook with turmeric and 3 cups of water for 3 whistles.',
      'Heat ghee, add cumin and let it splutter.',
      'Add chopped garlic and onion, and cook until golden.',
      'Add tomato and cook until soft.',
      'Pour the tempering over the mashed dal, simmer for 5 minutes and season with salt.',
    ],
  },
  {
    id: 'rec-palak-paneer',
    name: 'Palak paneer',
    cuisine: 'INDIAN',
    diet: 'VEGETARIAN',
    mealTypes: ['LUNCH', 'DINNER'],
    prepMinutes: 40,
    difficulty: 'MEDIUM',
    servings: 3,
    description: 'Paneer in a smooth spinach gravy.',
    ingredients: [
      { ing: 'spinach', qty: 250, essential: true },
      { ing: 'paneer', qty: 200, essential: true },
      { ing: 'onion', qty: 1, essential: false },
      { ing: 'tomato', qty: 1, essential: false },
      { ing: 'ginger', qty: 10, essential: false },
      { ing: 'garlic', qty: 10, essential: false },
      { ing: 'cream', qty: 30, essential: false },
      { ing: 'garam-masala', qty: 5, essential: false },
    ],
    steps: [
      'Blanch the spinach for 2 minutes, cool in cold water and blend to a purée.',
      'Sauté onion, ginger and garlic until soft, then add tomato.',
      'Add the spinach purée and garam masala, and simmer for 5 minutes.',
      'Add paneer cubes and cream, and cook for 2 more minutes.',
    ],
  },
  {
    id: 'rec-aloo-paratha',
    name: 'Aloo paratha',
    cuisine: 'INDIAN',
    diet: 'VEGETARIAN',
    mealTypes: ['BREAKFAST', 'LUNCH'],
    prepMinutes: 45,
    difficulty: 'MEDIUM',
    servings: 4,
    description: 'Whole wheat flatbread stuffed with spiced potato.',
    ingredients: [
      { ing: 'atta', qty: 300, essential: true },
      { ing: 'potato', qty: 3, essential: true },
      { ing: 'green-chilli', qty: 10, essential: false },
      { ing: 'coriander', qty: 20, essential: false },
      { ing: 'butter', qty: 30, essential: false },
    ],
    steps: [
      'Knead the flour into a soft dough and rest it for 15 minutes.',
      'Boil and mash the potatoes with chilli, coriander and salt.',
      'Stuff a ball of dough with the filling and roll it out gently.',
      'Cook on a hot tawa with butter until golden on both sides.',
    ],
  },
  {
    id: 'rec-masala-omelette',
    name: 'Masala omelette',
    cuisine: 'INDIAN',
    diet: 'EGGETARIAN',
    mealTypes: ['BREAKFAST', 'SNACK'],
    prepMinutes: 10,
    difficulty: 'EASY',
    servings: 1,
    description: 'Eggs whisked with onion, tomato and green chilli.',
    ingredients: [
      { ing: 'eggs', qty: 3, essential: true },
      { ing: 'onion', qty: 1, essential: false },
      { ing: 'tomato', qty: 1, essential: false },
      { ing: 'green-chilli', qty: 5, essential: false },
      { ing: 'coriander', qty: 10, essential: false },
    ],
    steps: ['Whisk the eggs with salt.', 'Add finely chopped onion, tomato, chilli and coriander.', 'Cook in a hot greased pan, fold and serve.'],
  },
  {
    id: 'rec-poha',
    name: 'Kanda poha',
    cuisine: 'INDIAN',
    diet: 'VEGAN',
    mealTypes: ['BREAKFAST'],
    prepMinutes: 15,
    difficulty: 'EASY',
    servings: 2,
    description: 'Flattened rice with onion, peas and a squeeze of lemon.',
    ingredients: [
      { ing: 'poha', qty: 200, essential: true },
      { ing: 'onion', qty: 1, essential: false },
      { ing: 'peas', qty: 50, essential: false },
      { ing: 'mustard', qty: 5, essential: false },
      { ing: 'turmeric', qty: 3, essential: false },
      { ing: 'lemon', qty: 1, essential: false },
    ],
    steps: ['Rinse the poha and drain.', 'Temper mustard seeds, add onion and peas.', 'Add turmeric, salt and poha, mix gently and steam for 2 minutes.', 'Finish with lemon juice.'],
  },
  {
    id: 'rec-rajma-chawal',
    name: 'Rajma chawal',
    cuisine: 'INDIAN',
    diet: 'VEGETARIAN',
    mealTypes: ['LUNCH', 'DINNER'],
    prepMinutes: 60,
    difficulty: 'MEDIUM',
    servings: 4,
    description: 'Kidney beans in an onion-tomato gravy, served with rice.',
    ingredients: [
      { ing: 'rajma', qty: 200, essential: true },
      { ing: 'rice', qty: 200, essential: true },
      { ing: 'onion', qty: 2, essential: false },
      { ing: 'tomato', qty: 2, essential: false },
      { ing: 'ginger', qty: 10, essential: false },
      { ing: 'garlic', qty: 10, essential: false },
      { ing: 'garam-masala', qty: 5, essential: false },
    ],
    steps: ['Soak the rajma overnight and pressure cook until soft.', 'Make a masala with onion, ginger, garlic and tomato.', 'Add the rajma and simmer for 20 minutes.', 'Serve with steamed rice.'],
  },
  {
    id: 'rec-hakka-noodles',
    name: 'Veg hakka noodles',
    cuisine: 'INDO_CHINESE',
    diet: 'VEGAN',
    mealTypes: ['LUNCH', 'DINNER', 'SNACK'],
    prepMinutes: 20,
    difficulty: 'EASY',
    servings: 2,
    description: 'Noodles tossed with crunchy vegetables.',
    ingredients: [
      { ing: 'noodles', qty: 1, essential: true },
      { ing: 'capsicum', qty: 1, essential: false },
      { ing: 'carrot', qty: 100, essential: false },
      { ing: 'spring-onion', qty: 30, essential: false },
      { ing: 'soy-sauce', qty: 20, essential: false },
      { ing: 'vinegar', qty: 10, essential: false },
    ],
    steps: ['Boil the noodles until just done and drain.', 'Stir fry the vegetables on high heat.', 'Add noodles, soy sauce and vinegar and toss well.'],
  },
  {
    id: 'rec-chicken-curry',
    name: 'Home-style chicken curry',
    cuisine: 'INDIAN',
    diet: 'NON_VEGETARIAN',
    mealTypes: ['LUNCH', 'DINNER'],
    prepMinutes: 50,
    difficulty: 'MEDIUM',
    servings: 4,
    description: 'Chicken simmered in an onion, tomato and curd gravy.',
    ingredients: [
      { ing: 'chicken', qty: 500, essential: true },
      { ing: 'onion', qty: 2, essential: false },
      { ing: 'tomato', qty: 2, essential: false },
      { ing: 'curd', qty: 100, essential: false },
      { ing: 'ginger', qty: 15, essential: false },
      { ing: 'garlic', qty: 15, essential: false },
      { ing: 'garam-masala', qty: 5, essential: false },
    ],
    steps: ['Marinate the chicken in curd and spices for 30 minutes.', 'Brown the onions, then add ginger, garlic and tomato.', 'Add the chicken and cook covered for 25 minutes.'],
  },
  {
    id: 'rec-upma',
    name: 'Rava upma',
    cuisine: 'INDIAN',
    diet: 'VEGETARIAN',
    mealTypes: ['BREAKFAST'],
    prepMinutes: 20,
    difficulty: 'EASY',
    servings: 2,
    description: 'Roasted semolina cooked with onion and green chilli.',
    ingredients: [
      { ing: 'rava', qty: 200, essential: true },
      { ing: 'onion', qty: 1, essential: false },
      { ing: 'green-chilli', qty: 5, essential: false },
      { ing: 'mustard', qty: 5, essential: false },
    ],
    steps: ['Dry roast the rava until fragrant.', 'Temper mustard seeds, add onion and chilli.', 'Add water and salt, bring to a boil and stir in the rava.'],
  },
  {
    id: 'rec-pasta-arrabbiata',
    name: 'Pasta arrabbiata',
    cuisine: 'ITALIAN',
    diet: 'VEGETARIAN',
    mealTypes: ['LUNCH', 'DINNER'],
    prepMinutes: 25,
    difficulty: 'EASY',
    servings: 2,
    description: 'Pasta in a spicy tomato and garlic sauce.',
    ingredients: [
      { ing: 'pasta', qty: 200, essential: true },
      { ing: 'tomato', qty: 3, essential: true },
      { ing: 'garlic', qty: 15, essential: false },
      { ing: 'cheese', qty: 30, essential: false },
      { ing: 'oil', qty: 20, essential: false },
    ],
    steps: ['Boil the pasta in salted water.', 'Cook garlic in oil, add chopped tomato and chilli flakes and simmer.', 'Toss the pasta in the sauce and top with cheese.'],
  },
  {
    id: 'rec-curd-rice',
    name: 'Curd rice',
    cuisine: 'INDIAN',
    diet: 'VEGETARIAN',
    mealTypes: ['LUNCH'],
    prepMinutes: 15,
    difficulty: 'EASY',
    servings: 2,
    description: 'Soft rice mixed with curd and a mustard tempering.',
    ingredients: [
      { ing: 'rice', qty: 150, essential: true },
      { ing: 'curd', qty: 200, essential: true },
      { ing: 'mustard', qty: 3, essential: false },
      { ing: 'green-chilli', qty: 5, essential: false },
      { ing: 'coriander', qty: 10, essential: false },
    ],
    steps: ['Mash the cooked rice slightly and mix in the curd and salt.', 'Temper mustard seeds and chilli, and pour over.', 'Garnish with coriander.'],
  },
  {
    id: 'rec-masala-chai',
    name: 'Masala chai',
    cuisine: 'INDIAN',
    diet: 'VEGETARIAN',
    mealTypes: ['SNACK', 'BREAKFAST'],
    prepMinutes: 10,
    difficulty: 'EASY',
    servings: 2,
    description: 'Milky tea with ginger.',
    ingredients: [
      { ing: 'tea', qty: 10, essential: true },
      { ing: 'milk', qty: 0.5, essential: true },
      { ing: 'ginger', qty: 5, essential: false },
      { ing: 'sugar', qty: 10, essential: false },
    ],
    steps: ['Boil water with crushed ginger.', 'Add tea leaves and sugar and simmer for 1 minute.', 'Add milk, bring to a boil and strain.'],
  },
];

export interface SeedTask {
  title: string;
  /** Days from today; null = anytime. */
  day: number | null;
  /** Minutes from now (rounded to 5); null = no time. */
  offsetMin?: number | null;
  priority: Priority;
  steps?: { title: string; done: boolean }[];
  done?: boolean;
  recurrence?: Recurrence;
  notes?: string;
  source?: 'MANUAL' | 'TEMPLATE' | 'RULE';
}

export const TASKS: SeedTask[] = [
  { title: 'Book gas cylinder', day: -1, offsetMin: null, priority: 'HIGH' },
  { title: 'Pay electricity bill', day: 0, offsetMin: -120, priority: 'HIGH' },
  { title: 'Call the plumber about the kitchen tap', day: 0, offsetMin: 40, priority: 'MEDIUM' },
  {
    title: 'Laundry',
    day: 0,
    offsetMin: 180,
    priority: 'MEDIUM',
    source: 'TEMPLATE',
    recurrence: { type: 'WEEKLY', weekdays: ['SAT'] },
    steps: [
      { title: 'Wash', done: true },
      { title: 'Dry', done: false },
      { title: 'Fold', done: false },
      { title: 'Put away', done: false },
    ],
  },
  { title: 'Renew bike insurance', day: null, priority: 'LOW', notes: 'Policy number is in the blue folder.' },
  { title: 'Morning walk', day: 0, offsetMin: -300, priority: 'LOW', done: true, recurrence: { type: 'DAILY' } },
  { title: 'Return library books', day: 2, offsetMin: 60, priority: 'MEDIUM' },
];

export const TEMPLATES = [
  { id: 'tpl-laundry', code: 'LAUNDRY', name: 'Laundry', defaultRecurrence: { type: 'WEEKLY', weekdays: ['SAT'] } as Recurrence, steps: ['Wash', 'Dry', 'Fold', 'Put away'] },
  { id: 'tpl-clean-fridge', code: 'CLEAN_FRIDGE', name: 'Clean the fridge', defaultRecurrence: { type: 'MONTHLY', monthDay: 1 } as Recurrence, steps: ['Empty the shelves', 'Throw out expired items', 'Wipe shelves', 'Restock'] },
  { id: 'tpl-meal-prep', code: 'MEAL_PREP', name: 'Weekly meal prep', defaultRecurrence: { type: 'WEEKLY', weekdays: ['SUN'] } as Recurrence, steps: ['Plan meals', 'Chop vegetables', 'Cook base gravies', 'Pack and label'] },
  { id: 'tpl-bills', code: 'BILLS', name: 'Pay monthly bills', defaultRecurrence: { type: 'MONTHLY', monthDay: 5 } as Recurrence, steps: ['Electricity', 'Internet', 'Water', 'Maintenance'] },
];

export interface SeedChore {
  id: string;
  title: string;
  category: ChoreCategory;
  recurrence: Recurrence;
  dueTime: string | null;
  assignee: 'me' | 'ravi' | 'meera' | null;
}

export const CHORES: SeedChore[] = [
  { id: 'chore-trash', title: 'Take out the trash', category: 'CLEANING', recurrence: { type: 'DAILY' }, dueTime: '21:00', assignee: 'me' },
  { id: 'chore-bathroom', title: 'Clean bathroom', category: 'CLEANING', recurrence: { type: 'WEEKLY', weekdays: ['SAT'] }, dueTime: '11:00', assignee: 'ravi' },
  { id: 'chore-plants', title: 'Water the plants', category: 'PLANTS', recurrence: { type: 'EVERY_N_DAYS', intervalDays: 2 }, dueTime: '08:00', assignee: null },
  { id: 'chore-counter', title: 'Wipe kitchen counter', category: 'KITCHEN', recurrence: { type: 'DAILY' }, dueTime: '22:00', assignee: 'meera' },
  { id: 'chore-bedsheets', title: 'Change bedsheets', category: 'LAUNDRY', recurrence: { type: 'WEEKLY', weekdays: ['SUN'] }, dueTime: null, assignee: 'me' },
  { id: 'chore-fan', title: 'Dust ceiling fans', category: 'CLEANING', recurrence: { type: 'MONTHLY', monthDay: 15 }, dueTime: null, assignee: 'ravi' },
];

export interface SeedClothing {
  name: string;
  category: ClothingCategory;
  clothingType?: ClothingType;
  colour: ClothingColour;
  occasions: Occasion[];
  seasons: Season[];
  wornDaysAgo?: number;
}

export const CLOTHES: SeedClothing[] = [
  { name: 'White oxford shirt', category: 'TOP', clothingType: 'OTHER_TOP', colour: 'WHITE', occasions: ['COLLEGE_OFFICE', 'FORMAL'], seasons: ['ALL'] },
  { name: 'Light blue shirt', category: 'TOP', clothingType: 'OTHER_TOP', colour: 'LIGHT_BLUE', occasions: ['COLLEGE_OFFICE', 'CASUAL'], seasons: ['SUMMER', 'MONSOON'], wornDaysAgo: 1 },
  { name: 'Black t-shirt', category: 'TOP', clothingType: 'CASUAL_TEE', colour: 'BLACK', occasions: ['CASUAL', 'GYM'], seasons: ['ALL'] },
  { name: 'Olive kurta', category: 'TOP', clothingType: 'KURTA', colour: 'OLIVE', occasions: ['ETHNIC_FESTIVE', 'CASUAL'], seasons: ['ALL'] },
  { name: 'Navy chinos', category: 'BOTTOM', colour: 'NAVY', occasions: ['COLLEGE_OFFICE', 'CASUAL'], seasons: ['ALL'] },
  { name: 'Blue jeans', category: 'BOTTOM', colour: 'BLUE', occasions: ['CASUAL', 'COLLEGE_OFFICE', 'PARTY'], seasons: ['ALL'] },
  { name: 'Beige trousers', category: 'BOTTOM', colour: 'BEIGE', occasions: ['FORMAL', 'COLLEGE_OFFICE'], seasons: ['SUMMER', 'WINTER'] },
  { name: 'Brown loafers', category: 'FOOTWEAR', colour: 'BROWN', occasions: ['COLLEGE_OFFICE', 'FORMAL'], seasons: ['ALL'] },
  { name: 'White sneakers', category: 'FOOTWEAR', colour: 'WHITE', occasions: ['CASUAL', 'COLLEGE_OFFICE', 'GYM'], seasons: ['ALL'] },
  { name: 'Grey hoodie', category: 'OUTERWEAR', clothingType: 'SWEATER_HOODIE', colour: 'GREY', occasions: ['CASUAL'], seasons: ['WINTER', 'MONSOON'] },
  { name: 'Black watch', category: 'ACCESSORY', clothingType: 'OTHER_ACCESSORY', colour: 'BLACK', occasions: ['COLLEGE_OFFICE', 'FORMAL', 'PARTY'], seasons: ['ALL'] },
];

export const DEVICES: { name: string; type: DeviceType; room: string; isOn: boolean }[] = [
  { name: 'Ceiling light', type: 'LIGHT', room: 'Living room', isOn: true },
  { name: 'Floor lamp', type: 'LIGHT', room: 'Living room', isOn: false },
  { name: 'TV plug', type: 'PLUG', room: 'Living room', isOn: false },
  { name: 'Ceiling fan', type: 'FAN', room: 'Bedroom', isOn: true },
  { name: 'Split AC', type: 'AC', room: 'Bedroom', isOn: false },
  { name: 'Washing machine', type: 'WASHING_MACHINE', room: 'Utility', isOn: false },
  { name: 'Robot vacuum', type: 'ROBOT_VACUUM', room: 'Utility', isOn: false },
];

export const NOTIFICATIONS: { type: NotificationType; title: string; body: string; targetPath: string; minutesAgo: number; read: boolean }[] = [
  { type: 'EXPIRY_ALERT', title: 'Milk and spinach expire tomorrow', body: 'Use them soon. Palak paneer uses spinach.', targetPath: '/kitchen/pantry', minutesAgo: 35, read: false },
  { type: 'TASK_REMINDER', title: 'Pay electricity bill', body: 'Due at the time you set.', targetPath: '/day', minutesAgo: 125, read: false },
  { type: 'MORNING_BRIEFING', title: 'Your morning briefing is ready', body: '5 tasks, 3 chores and 2 items expiring.', targetPath: '/home', minutesAgo: 300, read: true },
  { type: 'LOW_STOCK', title: 'Eggs are running low', body: 'Added to the shopping list.', targetPath: '/kitchen/shopping', minutesAgo: 60 * 26, read: true },
  { type: 'CHORE_MISSED', title: 'Wipe kitchen counter was missed', body: 'Assigned to Meera yesterday.', targetPath: '/homecare', minutesAgo: 60 * 30, read: true },
  { type: 'HOUSEHOLD', title: 'Meera joined your household', body: 'Say hello and share a chore.', targetPath: '/household', minutesAgo: 60 * 24 * 4, read: true },
];

export const RULES: { ruleId: string; name: string; description: string }[] = [
  { ruleId: 'R1', name: 'Restock what runs low', description: 'Adds pantry items to the shopping list when they drop below their limit.' },
  { ruleId: 'R2', name: 'Shop for planned meals', description: 'Adds missing ingredients to the shopping list when you plan a meal.' },
  { ruleId: 'R3', name: 'Schedule cooking', description: 'Creates a cooking task with a reminder 30 minutes before.' },
  { ruleId: 'R4', name: 'Ask to update the pantry', description: 'After cooking, asks how much of each ingredient you used.' },
  { ruleId: 'R5', name: 'Deduct cooked ingredients', description: 'Takes used ingredients out of the pantry, earliest expiry first.' },
  { ruleId: 'R6', name: 'Warn before things expire', description: 'Notifies the household and highlights recipes that use expiring items.' },
  { ruleId: 'R7', name: 'Remind the next step', description: 'Offers a reminder for the next step after you finish one.' },
  { ruleId: 'R8', name: 'Reschedule overdue tasks', description: 'Offers new times when a task is overdue.' },
  { ruleId: 'R9', name: 'Restock after shopping', description: 'Adds what you bought to the pantry when you tap Done shopping.' },
  { ruleId: 'R10', name: 'Iron tomorrow’s outfit', description: 'Offers an ironing task the evening before you wear an outfit.' },
  { ruleId: 'R11', name: 'Follow up missed chores', description: 'Notifies the assignee and owner and offers to reschedule.' },
];
