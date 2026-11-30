import { createContext, useContext } from 'react'
import type { User } from '../api/types'

export interface Auth {
  /** The signed-in user, or null. */
  user: User | null
  /** False while a stored token is being checked at start-up. */
  ready: boolean
  login: (email: string, password: string) => Promise<void>
  register: (email: string, password: string, displayName: string) => Promise<void>
  logout: () => void
}

export const AuthContext = createContext<Auth | null>(null)

export function useAuth(): Auth {
  const auth = useContext(AuthContext)
  if (!auth) {
    throw new Error('useAuth must be used inside <AuthProvider>')
  }
  return auth
}
