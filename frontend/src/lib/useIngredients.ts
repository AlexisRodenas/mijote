import { api } from '../api/endpoints'
import type { Ingredient } from '../api/types'
import { useAsync } from './useAsync'

// The catalogue is small (about a hundred ingredients) and rarely changes:
// it is loaded once per visit and filtered in the browser, so autocompletion is instant.
let catalogue: Promise<Ingredient[]> | null = null

function loadCatalogue(): Promise<Ingredient[]> {
  if (!catalogue) {
    catalogue = api.ingredients().catch(error => {
      catalogue = null
      throw error
    })
  }
  return catalogue
}

export function useIngredients() {
  return useAsync(loadCatalogue, 'ingredients')
}
