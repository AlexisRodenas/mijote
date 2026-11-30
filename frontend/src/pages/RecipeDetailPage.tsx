import { useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate, useParams } from 'react-router'
import { ApiError } from '../api/client'
import { api } from '../api/endpoints'
import type { Rating, RecipeDetail } from '../api/types'
import { useAuth } from '../auth/context'
import { StarInput, Stars } from '../components/Stars'
import { ErrorBox, Loading } from '../components/Status'
import { formatMinutes, formatQuantity, scaleQuantity } from '../lib/format'
import { ALLERGENS, COSTS, DIETS, DIFFICULTIES } from '../lib/labels'
import { useAsync } from '../lib/useAsync'
import { useTitle } from '../lib/useTitle'

export function RecipeDetailPage() {
  const recipeId = Number(useParams().id)
  const recipe = useAsync(() => api.recipe(recipeId), `recipe-${recipeId}`)
  const ratings = useAsync(() => api.ratings(recipeId), `ratings-${recipeId}`)
  useTitle(recipe.data?.title ?? 'Recette')

  if (recipe.error) {
    if (recipe.error instanceof ApiError && recipe.error.status === 404) {
      return (
        <section className="narrow">
          <h1>Recette introuvable</h1>
          <p>Cette recette n'existe pas, ou son auteur l'a rendue privée.</p>
          <Link className="btn" to="/recettes">Toutes les recettes</Link>
        </section>
      )
    }
    return <ErrorBox error={recipe.error} onRetry={recipe.reload} />
  }
  if (!recipe.data) {
    return <Loading />
  }

  return (
    <RecipeView
      key={recipe.data.id}
      recipe={recipe.data}
      ratings={ratings.data ?? []}
      onRated={() => {
        recipe.reload()
        ratings.reload()
      }}
    />
  )
}

function RecipeView({ recipe, ratings, onRated }: { recipe: RecipeDetail; ratings: Rating[]; onRated: () => void }) {
  const navigate = useNavigate()
  const [people, setPeople] = useState(recipe.servings)
  const [deleteError, setDeleteError] = useState<Error | null>(null)
  const scale = people / recipe.servings
  const required = recipe.ingredients.filter(line => !line.optional)
  const optional = recipe.ingredients.filter(line => line.optional)

  async function remove() {
    if (!window.confirm(`Supprimer « ${recipe.title} » ?`)) {
      return
    }
    try {
      await api.deleteRecipe(recipe.id)
      navigate('/recettes?mine=1', { replace: true })
    } catch (failure) {
      setDeleteError(failure as Error)
    }
  }

  return (
    <article className="recipe">
      <p className="breadcrumb"><Link to="/recettes">← Recettes</Link></p>
      <header className="recipe-head">
        <h1>{recipe.title}</h1>
        {recipe.description && <p className="lead">{recipe.description}</p>}
        <p className="meta">
          Préparation {formatMinutes(recipe.prepMinutes)}
          {recipe.cookMinutes > 0 && <> · Cuisson {formatMinutes(recipe.cookMinutes)}</>}
          {' · '}{DIFFICULTIES[recipe.difficulty]} · {COSTS[recipe.cost]}
        </p>
        <p className="meta">
          <Stars value={recipe.averageRating} count={recipe.ratingCount} /> · par {recipe.author}
          {recipe.visibility === 'PRIVATE' && <span className="badge badge-muted">Privée</span>}
        </p>
        {recipe.mine && (
          <div className="actions">
            <Link className="btn btn-secondary btn-small" to={`/recettes/${recipe.id}/modifier`}>Modifier</Link>
            <button type="button" className="btn btn-danger btn-small" onClick={remove}>Supprimer</button>
          </div>
        )}
        {deleteError && <ErrorBox error={deleteError} />}
      </header>

      <div className="recipe-body">
        <section className="card">
          <div className="servings">
            <h2>Ingrédients</h2>
            <div className="stepper" role="group" aria-label="Nombre de personnes">
              <button type="button" aria-label="Une personne de moins" disabled={people <= 1}
                onClick={() => setPeople(people - 1)}>−</button>
              <span aria-live="polite">{people} pers.</span>
              <button type="button" aria-label="Une personne de plus" disabled={people >= 20}
                onClick={() => setPeople(people + 1)}>+</button>
            </div>
          </div>
          <ul className="ingredient-list">
            {required.map(line => (
              <li key={line.ingredientId}>
                <span>{line.name}</span>
                <span className="item-qty">{formatQuantity(scaleQuantity(line.quantity, line.unit, scale), line.unit)}</span>
              </li>
            ))}
          </ul>
          {optional.length > 0 && (
            <>
              <h3 className="small-title">Facultatif</h3>
              <ul className="ingredient-list">
                {optional.map(line => (
                  <li key={line.ingredientId}>
                    <span>{line.name}</span>
                    <span className="item-qty">{formatQuantity(scaleQuantity(line.quantity, line.unit, scale), line.unit)}</span>
                  </li>
                ))}
              </ul>
            </>
          )}
          <dl className="facts small">
            <dt>Convient aux régimes</dt>
            <dd>{recipe.diets.map(diet => DIETS[diet]).join(', ') || '—'}</dd>
            <dt>Allergènes</dt>
            <dd>{recipe.allergens.map(allergen => ALLERGENS[allergen]).join(', ') || 'aucun des 14 allergènes majeurs'}</dd>
          </dl>
          {recipe.tags.length > 0 && (
            <ul className="tags">
              {recipe.tags.map(tag => (
                <li key={tag}><Link className="chip" to={`/recettes?tag=${encodeURIComponent(tag)}`}>{tag}</Link></li>
              ))}
            </ul>
          )}
        </section>

        <section className="card">
          <h2>Préparation</h2>
          <ol className="steps">
            {recipe.steps.map((step, index) => <li key={index}>{step}</li>)}
          </ol>
        </section>
      </div>

      <RatingSection recipe={recipe} ratings={ratings} onRated={onRated} />
    </article>
  )
}

function RatingSection({ recipe, ratings, onRated }: { recipe: RecipeDetail; ratings: Rating[]; onRated: () => void }) {
  const { user } = useAuth()
  const location = useLocation()
  const [stars, setStars] = useState(0)
  const [comment, setComment] = useState('')
  const [error, setError] = useState<Error | null>(null)
  const [thanks, setThanks] = useState(false)

  async function submit(event: FormEvent) {
    event.preventDefault()
    setError(null)
    try {
      await api.rate(recipe.id, stars, comment)
      setThanks(true)
      setStars(0)
      setComment('')
      onRated()
    } catch (failure) {
      setError(failure as Error)
    }
  }

  return (
    <section className="card ratings">
      <h2>Avis</h2>
      {!user && (
        <p className="muted">
          <Link to="/connexion" state={{ from: location.pathname }}>Connectez-vous</Link> pour noter cette recette.
        </p>
      )}
      {user && !recipe.mine && (
        <form className="form" onSubmit={submit}>
          {thanks && <p className="alert alert-good" role="status">Merci pour votre avis !</p>}
          {error && <ErrorBox error={error} />}
          <StarInput value={stars} onChange={setStars} />
          <div className="field">
            <label htmlFor="comment">Commentaire <span className="muted">(facultatif)</span></label>
            <textarea id="comment" rows={3} maxLength={1000} value={comment} onChange={event => setComment(event.target.value)} />
          </div>
          <button className="btn" type="submit" disabled={stars === 0}>Publier mon avis</button>
          <p className="hint">Un nouvel avis remplace le précédent.</p>
        </form>
      )}
      {ratings.length === 0 ? (
        <p className="muted">Pas encore d'avis.</p>
      ) : (
        <ul className="rating-list">
          {ratings.map((rating, index) => (
            <li key={index}>
              <p>
                <span aria-hidden="true" className="stars-glyphs">{'★'.repeat(rating.stars)}{'☆'.repeat(5 - rating.stars)}</span>
                <span className="visually-hidden">{rating.stars} sur 5</span>
                {' '}<strong>{rating.author}</strong>
                <span className="muted small"> · {new Date(rating.createdAt).toLocaleDateString('fr-FR')}</span>
              </p>
              {rating.comment && <p>{rating.comment}</p>}
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
