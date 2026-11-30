// Thin wrapper around fetch: adds the token, turns errors into ApiError with a French message.

const API_URL = (import.meta.env.VITE_API_URL ?? 'http://localhost:8080').replace(/\/$/, '')
const TOKEN_KEY = 'mijote.token'

export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

export const tokenStore = {
  get: (): string | null => localStorage.getItem(TOKEN_KEY),
  set: (token: string) => localStorage.setItem(TOKEN_KEY, token),
  clear: () => localStorage.removeItem(TOKEN_KEY),
}

let unauthorizedHandler: (() => void) | null = null

/** Called when the API refuses the stored token (expired or invalid). */
export function setUnauthorizedHandler(handler: (() => void) | null) {
  unauthorizedHandler = handler
}

export async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  const headers: Record<string, string> = { Accept: 'application/json' }
  if (body !== undefined) {
    headers['Content-Type'] = 'application/json'
  }
  const token = tokenStore.get()
  if (token) {
    headers.Authorization = `Bearer ${token}`
  }

  let response: Response
  try {
    response = await fetch(API_URL + path, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, "Le serveur ne répond pas. Vérifiez que l'API Mijote est lancée.")
  }

  if (!response.ok) {
    if (response.status === 401 && token) {
      unauthorizedHandler?.()
    }
    throw new ApiError(response.status, await errorMessage(response))
  }
  const text = await response.text()
  return (text ? JSON.parse(text) : undefined) as T
}

// The API answers in English (RFC 9457 problem details); the interface speaks French.
const KNOWN_DETAILS: Record<string, string> = {
  'Wrong email or password': 'E-mail ou mot de passe incorrect.',
  'An account already exists with this email': 'Un compte existe déjà avec cet e-mail.',
  'You cannot rate your own recipe': 'Vous ne pouvez pas noter votre propre recette.',
  'Only the author can change this recipe': "Seul l'auteur peut modifier cette recette.",
  'This recipe is used in a meal plan: make it private instead':
    'Cette recette est utilisée dans un planning : rendez-la privée plutôt que de la supprimer.',
  'No recipe matches your preferences: loosen the diet or the time limit':
    'Aucune recette ne correspond à vos préférences : assouplissez le régime ou le temps maximal.',
  'An ingredient appears twice in the recipe': 'Un ingrédient apparaît deux fois dans la recette.',
}

const BY_STATUS: Record<number, string> = {
  400: 'Certaines informations sont invalides.',
  401: 'Connectez-vous pour continuer.',
  403: "Vous n'avez pas le droit de faire cette action.",
  404: 'Introuvable.',
  409: 'Cette action entre en conflit avec des données existantes.',
}

async function errorMessage(response: Response): Promise<string> {
  let detail: string | undefined
  try {
    const problem = (await response.json()) as { detail?: string }
    detail = problem.detail
  } catch {
    // no JSON body
  }
  if (detail && KNOWN_DETAILS[detail]) {
    return KNOWN_DETAILS[detail]
  }
  return BY_STATUS[response.status] ?? 'Erreur du serveur, réessayez dans un instant.'
}
