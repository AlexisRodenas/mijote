import { useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router'
import { useAuth } from '../auth/context'
import { ErrorBox } from '../components/Status'
import { useTitle } from '../lib/useTitle'

export function AuthPage({ mode }: { mode: 'login' | 'register' }) {
  const isLogin = mode === 'login'
  const { login, register } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const from = (location.state as { from?: string } | null)?.from
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [displayName, setDisplayName] = useState('')
  const [error, setError] = useState<Error | null>(null)
  const [busy, setBusy] = useState(false)
  useTitle(isLogin ? 'Connexion' : 'Créer un compte')

  async function submit(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setError(null)
    try {
      if (isLogin) {
        await login(email, password)
        navigate(from ?? '/semaine', { replace: true })
      } else {
        await register(email, password, displayName)
        navigate('/preferences', { replace: true, state: { welcome: true } })
      }
    } catch (failure) {
      setError(failure as Error)
      setBusy(false)
    }
  }

  return (
    <section className="narrow">
      <h1>{isLogin ? 'Connexion' : 'Créer un compte'}</h1>
      <form className="card form" onSubmit={submit}>
        {error && <ErrorBox error={error} />}
        {!isLogin && (
          <div className="field">
            <label htmlFor="displayName">Votre prénom ou pseudo</label>
            <input id="displayName" required maxLength={80} autoComplete="nickname"
              value={displayName} onChange={event => setDisplayName(event.target.value)} />
            <p className="hint">Il apparaît sur les recettes que vous partagez.</p>
          </div>
        )}
        <div className="field">
          <label htmlFor="email">E-mail</label>
          <input id="email" type="email" required maxLength={254} autoComplete="email"
            value={email} onChange={event => setEmail(event.target.value)} />
        </div>
        <div className="field">
          <label htmlFor="password">Mot de passe</label>
          <input id="password" type="password" required minLength={isLogin ? undefined : 8} maxLength={100}
            autoComplete={isLogin ? 'current-password' : 'new-password'}
            value={password} onChange={event => setPassword(event.target.value)} />
          {!isLogin && <p className="hint">8 caractères minimum.</p>}
        </div>
        <button className="btn" type="submit" disabled={busy}>
          {isLogin ? 'Se connecter' : 'Créer mon compte'}
        </button>
      </form>
      <p className="muted">
        {isLogin
          ? <>Pas encore de compte ? <Link to="/inscription">Créer un compte</Link></>
          : <>Déjà inscrit ? <Link to="/connexion">Se connecter</Link></>}
      </p>
    </section>
  )
}
