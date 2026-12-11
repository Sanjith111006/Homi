/**
 * TEMPORARY mirror of the API contract in docs/API.md §7 and DATABASE.md §2.5.
 *
 * AGENTS.md §6.1 says API types must come from `src/api/generated/` (openapi-typescript).
 * The backend's OpenAPI spec does not exist yet, so these types are transcribed from API.md
 * to let the frontend be built against MSW mocks first (TEAM.md §3.1).
 * When `npm run generate:api` works, replace this file with re-exports of the generated types
 * and fix any differences on the side that is wrong (usually the backend contract).
 */

// ---- DATABASE.md §2.5 shared enumerations ----
export type Role = 'OWNER' | 'MEMBER';
export type Diet = 'VEGETARIAN' | 'VEGAN' | 'EGGETARIAN' | 'NON_VEGETARIAN';
export type Cuisine = 'INDIAN' | 'INDO_CHINESE' | 'ITALIAN' | 'MEXICAN' | 'CONTINENTAL' | 'OTHER';
export type MealType = 'BREAKFAST' | 'LUNCH' | 'DINNER' | 'SNACK';
export type Difficulty = 'EASY' | 'MEDIUM' | 'HARD';
export type Priority = 'LOW' | 'MEDIUM' | 'HIGH';
export type RecurrenceType = 'NONE' | 'DAILY' | 'WEEKLY' | 'MONTHLY' | 'EVERY_N_DAYS';
export type ChoreCategory = 'CLEANING' | 'KITCHEN' | 'LAUNDRY' | 'PLANTS' | 'PETS' | 'MAINTENANCE' | 'OTHER';
export type IngredientCategory =
  | 'VEGETABLES'
  | 'FRUITS'
  | 'DAIRY'
  | 'GRAINS_PULSES'
  | 'SPICES'
  | 'MEAT_SEAFOOD'
  | 'BAKERY'
  | 'SNACKS'
  | 'BEVERAGES'
  | 'CONDIMENTS'
  | 'FROZEN'
  | 'OTHER';
export type Unit = 'G' | 'KG' | 'ML' | 'L' | 'PCS' | 'PACKET' | 'DOZEN' | 'TBSP' | 'TSP';
export type StorageLocation = 'FRIDGE' | 'FREEZER' | 'SHELF';
export type ClothingCategory = 'TOP' | 'BOTTOM' | 'DRESS' | 'OUTERWEAR' | 'FOOTWEAR' | 'ACCESSORY';
export type ClothingColour =
  | 'BLACK'
  | 'WHITE'
  | 'GREY'
  | 'NAVY'
  | 'BLUE'
  | 'LIGHT_BLUE'
  | 'GREEN'
  | 'OLIVE'
  | 'RED'
  | 'MAROON'
  | 'PINK'
  | 'YELLOW'
  | 'ORANGE'
  | 'BROWN'
  | 'BEIGE';
export type Occasion = 'COLLEGE_OFFICE' | 'CASUAL' | 'PARTY' | 'FORMAL' | 'ETHNIC_FESTIVE' | 'GYM';
export type Season = 'SUMMER' | 'MONSOON' | 'WINTER' | 'ALL';
export type DeviceType = 'LIGHT' | 'PLUG' | 'FAN' | 'AC' | 'ROBOT_VACUUM' | 'WASHING_MACHINE';
export type RuleId = 'R1' | 'R2' | 'R3' | 'R4' | 'R5' | 'R6' | 'R7' | 'R8' | 'R9' | 'R10' | 'R11';
export type NotificationType =
  | 'TASK_REMINDER'
  | 'CHORE_DUE'
  | 'CHORE_MISSED'
  | 'EXPIRY_ALERT'
  | 'LOW_STOCK'
  | 'COOKING_REMINDER'
  | 'MORNING_BRIEFING'
  | 'HOUSEHOLD';
export type Weekday = 'MON' | 'TUE' | 'WED' | 'THU' | 'FRI' | 'SAT' | 'SUN';

/** ISO local date, `YYYY-MM-DD`. */
export type LocalDate = string;
/** Local time, `HH:mm` (24-hour on the wire). */
export type LocalTime = string;
/** ISO 8601 instant in UTC. */
export type Instant = string;

// ---- §3.2 Token response ----
/** API.md §3.2. The refresh token is only ever a cookie. */
export interface TokenResponse {
  accessToken: string;
  accessTokenExpiresAt: Instant;
  user: Me;
}

// ---- §6.1 Page envelope ----
export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
}

// ---- §5.2 Problem details ----
export interface FieldError {
  field: string;
  code: string;
  message: string;
}
export interface ProblemDetails {
  type: string;
  title: string;
  status: number;
  detail: string;
  instance: string;
  code: string;
  requestId: string;
  fieldErrors?: FieldError[];
  current?: unknown;
  retryAfterSeconds?: number;
}

// ---- §7.1 Common value objects ----
export interface Quantity {
  amount: number;
  unit: Unit;
}
/** API.md §7.1: `id`, `name` and `colourIndex` are null with `formerMember: true` once the user has left (DR-03). */
export interface UserRef {
  id: string | null;
  name: string | null;
  colourIndex: number | null;
  formerMember: boolean;
}
export interface IngredientRef {
  id: string;
  name: string;
  category: IngredientCategory;
  canonicalUnit: Unit;
  isCustom: boolean;
}
export interface Recurrence {
  type: RecurrenceType;
  /** The API sends unused fields as null. */
  weekdays?: Weekday[] | null;
  monthDay?: number | null;
  intervalDays?: number | null;
}

// ---- §7.2 Action results ----
export type ChangeModule = 'TASKS' | 'PANTRY' | 'RECIPES' | 'SHOPPING' | 'WARDROBE';
export interface LinkedChange {
  module: ChangeModule;
  kind: 'CREATED' | 'UPDATED' | 'DELETED';
  summary: string;
  targetId: string;
  targetPath: string;
}
export interface LinkedChanges {
  actionBatchId: string;
  undoExpiresAt: Instant;
  changes: LinkedChange[];
}
export type SuggestionType = 'NEXT_STEP_REMINDER' | 'RESCHEDULE' | 'IRON_OUTFIT' | 'UPDATE_PANTRY';
export interface Suggestion {
  type: SuggestionType;
  message: string;
  acceptAction: { method: 'GET' | 'POST' | 'PATCH' | 'PUT' | 'DELETE'; path: string; body?: unknown };
}
export type WarningCode = 'PUSH_UNAVAILABLE' | 'IMAGE_UPLOAD_FAILED' | 'WEATHER_UNAVAILABLE' | 'UNIT_NEEDS_CHECK';
export interface ApiWarning {
  code: WarningCode;
  message: string;
}
export interface ActionResult<T> {
  data: T;
  linkedChanges: LinkedChanges | null;
  suggestions: Suggestion[];
  warnings: ApiWarning[];
}

// ---- §7.3 Account and household ----
export interface HouseholdSummary {
  id: string;
  name: string;
  timezone: string;
}
export interface Me {
  id: string;
  name: string;
  email: string;
  briefingTime: LocalTime;
  household: HouseholdSummary | null;
  role: Role | null;
  colourIndex: number | null;
}
export interface HouseholdMember {
  userId: string;
  name: string;
  role: Role;
  colourIndex: number;
  joinedAt: Instant;
  isCurrentUser: boolean;
}
export interface Household {
  id: string;
  name: string;
  timezone: string;
  dietaryPreference: Diet | null;
  preferredCuisines: Cuisine[];
  inviteCode?: string;
  members: HouseholdMember[];
  version: number;
}

// ---- §7.4 Tasks and chores ----
export type TaskStatus = 'PENDING' | 'DONE' | 'SKIPPED';
export interface TaskStep {
  id: string;
  title: string;
  order: number;
  status: 'PENDING' | 'DONE';
  locked: boolean;
  completedAt: Instant | null;
}
export interface Task {
  id: string;
  title: string;
  notes: string | null;
  dueDate: LocalDate | null;
  dueTime: LocalTime | null;
  priority: Priority;
  reminderOffsetMinutes: number | null;
  recurrence: Recurrence;
  status: TaskStatus;
  completedAt: Instant | null;
  isOverdue: boolean;
  source: 'MANUAL' | 'TEMPLATE' | 'RULE';
  mealPlanId: string | null;
  steps: TaskStep[];
  stepProgress: { done: number; total: number };
  version: number;
}
export interface TaskWrite {
  title: string;
  notes?: string | null;
  dueDate?: LocalDate | null;
  dueTime?: LocalTime | null;
  priority?: Priority;
  reminderOffsetMinutes?: number | null;
  recurrence?: Recurrence;
  steps?: { id?: string; title: string }[];
  version?: number;
}
export interface TaskTemplate {
  id: string;
  code: string;
  name: string;
  defaultRecurrence: Recurrence;
  steps: string[];
}
export interface RescheduleOptions {
  laterToday: { dueDate: LocalDate; dueTime: LocalTime } | null;
  tomorrow: { dueDate: LocalDate; dueTime: LocalTime | null };
}
export interface Chore {
  id: string;
  title: string;
  category: ChoreCategory;
  recurrence: Recurrence;
  startDate: LocalDate;
  dueTime: LocalTime | null;
  assignee: UserRef | null;
  createdBy: UserRef;
  active: boolean;
  canDelete: boolean;
  version: number;
}
export interface ChoreWrite {
  title: string;
  category?: ChoreCategory;
  recurrence: Recurrence;
  startDate?: LocalDate;
  dueTime?: LocalTime | null;
  assigneeUserId?: string | null;
  active?: boolean;
  version?: number;
}
export type ChoreOccurrenceStatus = 'PENDING' | 'DONE' | 'MISSED';
export interface ChoreOccurrence {
  id: string;
  choreId: string;
  title: string;
  category: ChoreCategory;
  dueDate: LocalDate;
  dueTime: LocalTime | null;
  scheduledDate: LocalDate;
  assignee: UserRef | null;
  status: ChoreOccurrenceStatus;
  isOverdue: boolean;
  completedBy: UserRef | null;
  completedAt: Instant | null;
  canComplete: boolean;
}
export interface ChoreHistory {
  summary: { member: UserRef; done: number; missed: number }[];
  occurrences: Page<ChoreOccurrence>;
}

// ---- §7.5 Pantry ----
export interface Ingredient {
  id: string;
  name: string;
  aliases: string[];
  category: IngredientCategory;
  canonicalUnit: Unit;
  defaultThreshold: number | null;
  isCustom: boolean;
}
export type PantryStatus = 'EXPIRING_SOON' | 'EXPIRED' | 'LOW_STOCK' | 'OUT_OF_STOCK';
export interface PantryBatch {
  id: string;
  quantity: number;
  expiryDate: LocalDate | null;
  status: 'OK' | 'EXPIRING_SOON' | 'EXPIRED' | 'EXPIRED_KEPT';
}
export interface PantryItem {
  id: string;
  ingredient: IngredientRef;
  unit: Unit;
  totalQuantity: number;
  lowStockThreshold: number;
  storageLocation: StorageLocation | null;
  status: PantryStatus[];
  nearestExpiryDate: LocalDate | null;
  batches: PantryBatch[];
  updatedBy: UserRef | null;
  updatedAt: Instant;
}
export interface PantryLogEntry {
  id: string;
  changeAmount: number;
  unit: Unit;
  reason: string;
  user: UserRef | null;
  createdAt: Instant;
}

// ---- §7.6 Recipes, meal plans, shopping ----
export interface RecipeCard {
  id: string;
  name: string;
  cuisine: Cuisine;
  diet: Diet;
  mealTypes: MealType[];
  prepMinutes: number;
  difficulty: Difficulty;
  imageUrl: string | null;
  isCustom: boolean;
  isFavourite: boolean;
  matchScore: number;
  missingEssential: string[];
  usesExpiringItems: boolean;
  availableCount: number;
  requiredCount: number;
}
export type AvailabilityState = 'AVAILABLE' | 'NOT_ENOUGH' | 'MISSING' | 'CHECK_QUANTITY' | 'STAPLE';
export interface IngredientAvailability {
  ingredient: IngredientRef;
  needed: Quantity;
  have: Quantity | null;
  state: AvailabilityState;
  isEssential: boolean;
}
export interface RecipeIngredient {
  ingredient: IngredientRef;
  quantity: number;
  unit: Unit;
  isEssential: boolean;
}
export interface Recipe extends RecipeCard {
  description: string | null;
  servings: number;
  steps: string[];
  ingredients: RecipeIngredient[];
  availability: IngredientAvailability[];
  createdBy: UserRef | null;
  canEdit: boolean;
  version: number;
}
export interface RecipeWrite {
  name: string;
  description?: string | null;
  cuisine: Cuisine;
  diet: Diet;
  mealTypes: MealType[];
  prepMinutes: number;
  difficulty: Difficulty;
  servings: number;
  steps: string[];
  ingredients: { ingredientId: string; quantity: number; unit: Unit; isEssential: boolean }[];
  version?: number;
}
export type MealPlanStatus = 'PLANNED' | 'COOKED' | 'CANCELLED';
export interface MealPlan {
  id: string;
  recipeId: string | null;
  recipeName: string;
  plannedDate: LocalDate;
  plannedTime: LocalTime | null;
  servings: number;
  status: MealPlanStatus;
  cookingTaskId: string | null;
  createdBy: UserRef | null;
  cookedAt: Instant | null;
}
export interface DeductionLine {
  pantryItemId: string | null;
  ingredient: IngredientRef;
  deduct: Quantity;
  currentlyHave: Quantity | null;
  remainingAfter: Quantity | null;
  state: AvailabilityState;
}
export interface DeductionPreview {
  mealPlanId: string;
  lines: DeductionLine[];
}
export type ShoppingSource = 'MANUAL' | 'LOW_STOCK' | 'RECIPE';
export interface ShoppingItem {
  id: string;
  ingredient: IngredientRef | null;
  customName: string | null;
  quantity: Quantity | null;
  category: IngredientCategory;
  bought: boolean;
  sources: { source: ShoppingSource; mealPlanId: string | null; recipeName: string | null; isAutomatic: boolean }[];
  addedBy: UserRef | null;
  createdAt: Instant;
}

// ---- §7.7 Wardrobe, devices, intelligence, notifications ----
export interface ClothingItem {
  id: string;
  name: string | null;
  category: ClothingCategory;
  colour: ClothingColour;
  occasions: Occasion[];
  seasons: Season[];
  photoUrl: string | null;
  thumbnailUrl: string | null;
  lastWornOn: LocalDate | null;
  createdAt: Instant;
}
export interface ClothingWrite {
  name?: string | null;
  category: ClothingCategory;
  colour: ClothingColour;
  occasions: Occasion[];
  seasons: Season[];
}
export interface OutfitSuggestion {
  items: ClothingItem[];
  occasion: Occasion;
  score: number;
  reason: string;
}
export interface Outfit {
  id: string;
  items: ClothingItem[];
  occasion: Occasion;
  saved: boolean;
  lastWornOn: LocalDate | null;
  createdAt: Instant;
}
export interface OutfitSuggestionsResponse {
  suggestions: OutfitSuggestion[];
  missingCategories: ClothingCategory[];
  weather: { condition: string; temperatureC: number; source: string } | null;
}
export interface Device {
  id: string;
  name: string;
  type: DeviceType;
  room: string;
  isOn: boolean;
  lastChangedAt: Instant | null;
  lastChangedBy: UserRef | null;
  simulated: boolean;
}
export interface DeviceSchedule {
  id: string;
  turnOn: boolean;
  timeOfDay: LocalTime;
  weekdays: Weekday[];
  active: boolean;
  nextRunAt: Instant | null;
}
export interface DeviceLogEntry {
  isOn: boolean;
  source: 'USER' | 'SCHEDULE';
  user: UserRef | null;
  createdAt: Instant;
}
export type WhatsNextKind = 'TASK' | 'STEP' | 'CHORE' | 'EXPIRING_ITEM' | 'GROCERY_RUN';
export type Severity = 'DANGER' | 'ATTENTION' | 'INFO';
export interface WhatsNextItem {
  rank: number;
  kind: WhatsNextKind;
  title: string;
  reason: string;
  reasonSeverity: Severity;
  targetId: string;
  targetPath: string;
  quickAction: 'COMPLETE_TASK' | 'COMPLETE_CHORE' | 'OPEN';
}
export interface BriefingItem {
  id: string;
  title: string;
  dueTime: LocalTime | null;
}
export interface Briefing {
  date: LocalDate;
  generatedAt: Instant;
  tasksToday: { count: number; items: BriefingItem[] };
  choresToday: { count: number; items: BriefingItem[] };
  expiringSoon: { pantryItemId: string; name: string; expiryDate: LocalDate }[];
  lowStockCount: number;
  mealSuggestion: RecipeCard | null;
  outfitSuggestion: OutfitSuggestion | null;
  missedYesterday: ChoreOccurrence[];
}
export interface RuleSetting {
  ruleId: RuleId;
  name: string;
  description: string;
  enabled: boolean;
}
export interface AppNotification {
  id: string;
  type: NotificationType;
  title: string;
  body: string;
  targetPath: string;
  read: boolean;
  createdAt: Instant;
}
export interface NotificationSettings {
  pushPermissionRegistered: boolean;
  types: { type: NotificationType; enabled: boolean }[];
}
