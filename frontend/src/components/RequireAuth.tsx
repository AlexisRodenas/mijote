import { Navigate, Outlet, useLocation } from 'react-router'
import { useAuth } from '../auth/context'
import { Loading } from './Status'

/** Pages behind this route need an account: visitors are sent to the login page, then back. */
export function RequireAuth() {
  const { user, ready } = useAuth()
  const location = useLocation()

  if (!ready) {
    return <Loading />
  }
  if (!user) {
    return <Navigate to="/connexion" replace state={{ from: location.pathname + location.search }} />
  }
  return <Outlet />
}
