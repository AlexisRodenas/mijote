import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { setUnauthorizedHandler, tokenStore } from '../api/client'
import { api } from '../api/endpoints'
import type { AuthResponse, User } from '../api/types'
import { AuthContext, type Auth } from './context'

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null)
  const [ready, setReady] = useState(() => tokenStore.get() === null)

  const logout = useCallback(() => {
    tokenStore.clear()
    setUser(null)
  }, [])

  // An expired token signs the user out wherever the 401 happens.
  useEffect(() => {
    setUnauthorizedHandler(logout)
    return () => setUnauthorizedHandler(null)
  }, [logout])

  // A token kept from a previous visit: check it and load the user.
  useEffect(() => {
    if (!tokenStore.get()) {
      return
    }
    api.me()
      .then(setUser)
      .catch(() => tokenStore.clear())
      .finally(() => setReady(true))
  }, [])

  const signIn = useCallback((response: AuthResponse) => {
    tokenStore.set(response.token)
    setUser(response.user)
  }, [])

  const value = useMemo<Auth>(() => ({
    user,
    ready,
    login: async (email, password) => signIn(await api.login(email, password)),
    register: async (email, password, displayName) => signIn(await api.register(email, password, displayName)),
    logout,
  }), [user, ready, signIn, logout])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
