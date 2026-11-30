import { Link, NavLink, Outlet, useNavigate } from 'react-router'
import { useAuth } from '../auth/context'

export function Layout() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  return (
    <>
      <a href="#contenu" className="skip-link">Aller au contenu</a>
      <header className="site-header">
        <div className="container header-inner">
          <Link to="/" className="brand">
            <img src="/favicon.svg" alt="" width="28" height="28" />
            Mijote
          </Link>
          <nav aria-label="Navigation principale" className="main-nav">
            {user && (
              <>
                <NavLink to="/semaine">Ma semaine</NavLink>
                <NavLink to="/courses">Courses</NavLink>
                <NavLink to="/garde-manger">Garde-manger</NavLink>
              </>
            )}
            <NavLink to="/recettes">Recettes</NavLink>
            {user && <NavLink to="/preferences">Préférences</NavLink>}
          </nav>
          <div className="account">
            {user ? (
              <>
                <span className="muted account-name">{user.displayName}</span>
                <button
                  type="button"
                  className="btn-link"
                  onClick={() => {
                    logout()
                    navigate('/')
                  }}
                >
                  Déconnexion
                </button>
              </>
            ) : (
              <>
                <Link to="/connexion">Connexion</Link>
                <Link to="/inscription" className="btn btn-small">Créer un compte</Link>
              </>
            )}
          </div>
        </div>
      </header>
      <main id="contenu" className="container main">
        <Outlet />
      </main>
      <footer className="container site-footer muted small">
        Mijote · <a href="https://github.com/AlexisRodenas/mijote">code source sur GitHub</a>
      </footer>
    </>
  )
}
