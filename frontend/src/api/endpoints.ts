import { ApiError, request } from './client'
import type {
  AuthResponse, GenerateRequest, Ingredient, Page, PantryInput, PantryItem, Plan, Preferences,
  Rating, RecipeDetail, RecipeQuery, RecipeRequest, RecipeSummary, Unit, User,
} from './types'

function query(params: object): string {
  const search = new URLSearchParams()
  for (const [key, value] of Object.entries(params)) {
    if (value !== undefined && value !== null && value !== '' && value !== false) {
      search.set(key, String(value))
    }
  }
  const text = search.toString()
  return text ? `?${text}` : ''
}

/** Returns null instead of throwing when the API answers 404. */
async function orNull<T>(promise: Promise<T>): Promise<T | null> {
  try {
    return await promise
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) {
      return null
    }
    throw error
  }
}

export const api = {
  register: (email: string, password: string, displayName: string) =>
    request<AuthResponse>('POST', '/api/auth/register', { email, password, displayName }),
  login: (email: string, password: string) =>
    request<AuthResponse>('POST', '/api/auth/login', { email, password }),
  me: () => request<User>('GET', '/api/me'),

  ingredients: () => request<Ingredient[]>('GET', '/api/ingredients'),

  recipes: (params: RecipeQuery) => request<Page<RecipeSummary>>('GET', `/api/recipes${query(params)}`),
  recipe: (id: number) => request<RecipeDetail>('GET', `/api/recipes/${id}`),
  createRecipe: (recipe: RecipeRequest) => request<RecipeDetail>('POST', '/api/recipes', recipe),
  updateRecipe: (id: number, recipe: RecipeRequest) => request<RecipeDetail>('PUT', `/api/recipes/${id}`, recipe),
  deleteRecipe: (id: number) => request<void>('DELETE', `/api/recipes/${id}`),
  ratings: (id: number) => request<Rating[]>('GET', `/api/recipes/${id}/ratings`),
  rate: (id: number, stars: number, comment: string) =>
    request<void>('PUT', `/api/recipes/${id}/rating`, { stars, comment: comment.trim() || null }),

  pantry: () => request<PantryItem[]>('GET', '/api/pantry'),
  addToPantry: (ingredientId: number, quantity: number, unit: Unit, expiresOn: string | null) =>
    request<PantryItem>('POST', '/api/pantry', { ingredientId, quantity, unit, expiresOn }),
  setPantryItem: (id: number, input: PantryInput) => request<PantryItem>('PUT', `/api/pantry/${id}`, input),
  deletePantryItem: (id: number) => request<void>('DELETE', `/api/pantry/${id}`),

  preferences: () => request<Preferences>('GET', '/api/me/preferences'),
  savePreferences: (preferences: Preferences) => request<Preferences>('PUT', '/api/me/preferences', preferences),

  /** The plan of this week (or next week), or null when none was generated yet. */
  currentPlan: () => orNull(request<Plan>('GET', '/api/plans/current')),
  generatePlan: (options: GenerateRequest) => request<Plan>('POST', '/api/plans', options),
  swapMeal: (planId: number, mealId: number, recipeId: number) =>
    request<Plan>('PUT', `/api/plans/${planId}/meals/${mealId}`, { recipeId }),
  checkItem: (planId: number, itemId: number, checked: boolean) =>
    request<Plan>('PUT', `/api/plans/${planId}/shopping/${itemId}`, { checked }),
}
