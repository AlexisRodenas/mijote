import { Link } from 'react-router'
import { useTitle } from '../lib/useTitle'

export function NotFoundPage() {
  useTitle('Page introuvable')
  return (
    <section className="narrow">
      <h1>Page introuvable</h1>
      <p>Cette page n'existe pas ou a été déplacée.</p>
      <Link className="btn" to="/">Retour à l'accueil</Link>
    </section>
  )
}
