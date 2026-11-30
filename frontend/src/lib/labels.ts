import type { Aisle, Allergen, Cost, Diet, Difficulty, Slot, Unit } from '../api/types'

export const AISLES: Record<Aisle, string> = {
  PRODUCE: 'Fruits et légumes',
  BAKERY: 'Boulangerie',
  MEAT: 'Boucherie',
  FISH: 'Poissonnerie',
  DAIRY: 'Crèmerie',
  FROZEN: 'Surgelés',
  GROCERY: 'Épicerie',
  CANNED: 'Conserves',
  SPICES: 'Épices et condiments',
  DRINKS: 'Boissons',
  OTHER: 'Divers',
}

export const DIETS: Record<Diet, string> = {
  OMNIVORE: 'Omnivore',
  PESCATARIAN: 'Pescétarien',
  VEGETARIAN: 'Végétarien',
  VEGAN: 'Vegan',
}

export const ALLERGENS: Record<Allergen, string> = {
  GLUTEN: 'Gluten',
  CRUSTACEANS: 'Crustacés',
  EGGS: 'Œufs',
  FISH: 'Poisson',
  PEANUTS: 'Arachides',
  SOY: 'Soja',
  MILK: 'Lait',
  NUTS: 'Fruits à coque',
  CELERY: 'Céleri',
  MUSTARD: 'Moutarde',
  SESAME: 'Sésame',
  SULPHITES: 'Sulfites',
  LUPIN: 'Lupin',
  MOLLUSCS: 'Mollusques',
}

export const DIFFICULTIES: Record<Difficulty, string> = {
  EASY: 'Facile',
  MEDIUM: 'Moyen',
  HARD: 'Difficile',
}

export const COSTS: Record<Cost, string> = {
  CHEAP: 'Bon marché',
  MEDIUM: 'Prix moyen',
  EXPENSIVE: 'Cher',
}

export const SLOTS: Record<Slot, string> = {
  LUNCH: 'Déjeuner',
  DINNER: 'Dîner',
}

export const UNITS: Record<Unit, string> = {
  G: 'g',
  KG: 'kg',
  PINCH: 'pincée',
  ML: 'ml',
  CL: 'cl',
  L: 'l',
  TSP: 'c. à café',
  TBSP: 'c. à soupe',
  PIECE: 'pièce',
}

/** Typed Object.keys for the label maps above. */
export function keysOf<K extends string>(labels: Record<K, string>): K[] {
  return Object.keys(labels) as K[]
}
