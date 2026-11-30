import { Link, Navigate } from 'react-router'
import { useAuth } from '../auth/context'
import { Loading } from '../components/Status'
import { useTitle } from '../lib/useTitle'

export function HomePage() {
  const { user, ready } = useAuth()
  useTitle('')

  if (!ready) {
    return <Loading />
  }
  if (user) {
    return <Navigate to="/semaine" replace />
  }
  return (
    <section className="hero">
      <h1>Les repas de la semaine, à partir de ce que vous avez déjà.</h1>
      <p className="lead">
        Mijote propose les repas de votre semaine selon vos goûts et votre garde-manger. Il utilise d'abord ce qui
        va périmer, puis écrit la liste de courses de ce qui manque, rangée par rayon.
      </p>
      <div className="actions">
        <Link className="btn" to="/inscription">Créer un compte</Link>
        <Link className="btn btn-secondary" to="/recettes">Voir les recettes</Link>
      </div>
      <ol className="feature-grid">
        <li className="card">
          <h2>1. Vos préférences</h2>
          <p>Taille du foyer, régime, allergènes, aliments refusés et temps de cuisine.</p>
        </li>
        <li className="card">
          <h2>2. Votre garde-manger</h2>
          <p>Ce que vous avez déjà chez vous, avec les dates de péremption.</p>
        </li>
        <li className="card">
          <h2>3. La semaine et les courses</h2>
          <p>Un planning qui vide d'abord vos placards, et la liste de ce qu'il reste à acheter.</p>
        </li>
      </ol>
    </section>
  )
}
