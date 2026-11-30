// Shapes of the JSON exchanged with the Mijote API (see the backend's *Dtos classes).

export type Unit = 'G' | 'KG' | 'PINCH' | 'ML' | 'CL' | 'L' | 'TSP' | 'TBSP' | 'PIECE'

export type Aisle =
  | 'PRODUCE' | 'BAKERY' | 'MEAT' | 'FISH' | 'DAIRY' | 'FROZEN'
  | 'GROCERY' | 'CANNED' | 'SPICES' | 'DRINKS' | 'OTHER'

export type Diet = 'OMNIVORE' | 'PESCATARIAN' | 'VEGETARIAN' | 'VEGAN'

export type Allergen =
  | 'GLUTEN' | 'CRUSTACEANS' | 'EGGS' | 'FISH' | 'PEANUTS' | 'SOY' | 'MILK'
  | 'NUTS' | 'CELERY' | 'MUSTARD' | 'SESAME' | 'SULPHITES' | 'LUPIN' | 'MOLLUSCS'

export type Difficulty = 'EASY' | 'MEDIUM' | 'HARD'
export type Cost = 'CHEAP' | 'MEDIUM' | 'EXPENSIVE'
export type Visibility = 'PUBLIC' | 'PRIVATE'
export type Slot = 'LUNCH' | 'DINNER'

/** ISO date without time, for example "2026-12-07". */
export type IsoDate = string

export interface User {
  id: number
  email: string
  displayName: string
}

export interface AuthResponse {
  token: string
  user: User
}

export interface Ingredient {
  id: number
  name: string
  aisle: Aisle
  category: string
  baseUnit: Unit
  /** Units this ingredient can be measured in (its own dimension, plus others when a conversion exists). */
  units: Unit[]
  staple: boolean
  allergens: Allergen[]
}

export interface RecipeSummary {
  id: number
  title: string
  description: string | null
  servings: number
  totalMinutes: number
  difficulty: Difficulty
  cost: Cost
  tags: string[]
  author: string
  averageRating: number | null
  ratingCount: number
  visibility: Visibility
  mine: boolean
}

export interface RecipeLine {
  ingredientId: number
  name: string
  quantity: number
  unit: Unit
  optional: boolean
  aisle: Aisle
}

export interface RecipeDetail {
  id: number
  title: string
  description: string | null
  servings: number
  prepMinutes: number
  cookMinutes: number
  difficulty: Difficulty
  cost: Cost
  visibility: Visibility
  tags: string[]
  author: string
  mine: boolean
  averageRating: number | null
  ratingCount: number
  ingredients: RecipeLine[]
  steps: string[]
  allergens: Allergen[]
  diets: Diet[]
}

export interface RecipeRequest {
  title: string
  description: string | null
  servings: number
  prepMinutes: number
  cookMinutes: number
  difficulty: Difficulty
  cost: Cost
  visibility: Visibility
  ingredients: { ingredientId: number; quantity: number; unit: Unit; optional: boolean }[]
  steps: string[]
  tags: string[]
}

export interface Rating {
  stars: number
  comment: string | null
  createdAt: string
  author: string
}

export interface Page<T> {
  items: T[]
  page: number
  size: number
  totalItems: number
  totalPages: number
}

export interface RecipeQuery {
  q?: string
  tag?: string
  diet?: Diet
  maxMinutes?: number
  mine?: boolean
  page?: number
  size?: number
}

export interface PantryItem {
  id: number
  ingredientId: number
  name: string
  aisle: Aisle
  quantity: number
  unit: Unit
  expiresOn: IsoDate | null
}

export interface PantryInput {
  quantity: number
  unit: Unit
  expiresOn: IsoDate | null
}

export interface Preferences {
  householdSize: number
  diet: Diet
  /** Null when there is no time limit. */
  maxTotalMinutes: number | null
  preferStock: boolean
  mealsPerWeek: number
  excludedIngredientIds: number[]
  allergens: Allergen[]
}

export interface PlannedMeal {
  id: number
  day: IsoDate
  slot: Slot
  recipeId: number
  title: string
  totalMinutes: number
  servings: number
  /** How many of the recipe's ingredients the pantry already covers, out of `counted`. */
  fromStock: number
  counted: number
}

export interface ShoppingItem {
  id: number
  ingredientId: number
  name: string
  quantity: number
  unit: Unit
  checked: boolean
}

export interface Plan {
  id: number
  weekStart: IsoDate
  preferStock: boolean
  meals: PlannedMeal[]
  shopping: {
    aisles: { aisle: Aisle; items: ShoppingItem[] }[]
    total: number
    checked: number
  }
}

export interface GenerateRequest {
  meals?: number
  preferStock?: boolean
  weekStart?: IsoDate
}
