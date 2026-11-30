import { useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { api } from '../api/endpoints'
import type { Diet, RecipeSummary } from '../api/types'
import { useAuth } from '../auth/context'
import { Stars } from '../components/Stars'
import { ErrorBox, Loading } from '../components/Status'
import { formatMinutes } from '../lib/format'
import { COSTS, DIETS, DIFFICULTIES, keysOf } from '../lib/labels'
import { useAsync } from '../lib/useAsync'
import { useTitle } from '../lib/useTitle'

const PAGE_SIZE = 12
const TIME_LIMITS = [20, 30, 45, 60]

export function RecipesPage() {
  useTitle('Recettes')
  const { user } = useAuth()
  const [params, setParams] = useSearchParams()

  const q = params.get('q') ?? ''
  const dietParam = params.get('diet')
  const diet = dietParam && dietParam in DIETS ? (dietParam as Diet) : undefined
  const maxMinutes = Number(params.get('maxMinutes')) || undefined
  const tag = params.get('tag') || undefined
  const mine = params.get('mine') === '1'
  const page = Math.max(0, Number(params.get('page')) || 0)

  const result = useAsync(
    () => api.recipes({ q, diet, maxMinutes, tag, mine, page, size: PAGE_SIZE }),
    params.toString(),
  )
  const [text, setText] = useState(q)

  /** Changes the filters in the address bar (so a search can be shared or bookmarked). */
  function update(changes: Record<string, string | undefined>) {
    const next = new URLSearchParams(params)
    for (const [key, value] of Object.entries(changes)) {
      if (value) {
        next.set(key, value)
      } else {
        next.delete(key)
      }
    }
    if (!('page' in changes)) {
      next.delete('page')
    }
    setParams(next)
  }

  return (
    <>
      <div className="page-head page-head-row">
        <div>
          <h1>Recettes</h1>
          <p className="muted">Les recettes de l'équipe Mijote et celles de la communauté.</p>
        </div>
        {user && <Link className="btn" to="/recettes/nouvelle">Proposer une recette</Link>}
      </div>

      <form
        role="search"
        className="card filters"
        onSubmit={event => {
          event.preventDefault()
          update({ q: text.trim() || undefined })
        }}
      >
        <div className="field grow">
          <label htmlFor="search">Rechercher</label>
          <input id="search" type="search" placeholder="Titre de la recette" value={text}
            onChange={event => setText(event.target.value)} />
        </div>
        <div className="field">
          <label htmlFor="diet">Régime</label>
          <select id="diet" value={diet ?? ''} onChange={event => update({ diet: event.target.value || undefined })}>
            <option value="">Tous</option>
            {keysOf(DIETS).map(key => <option key={key} value={key}>{DIETS[key]}</option>)}
          </select>
        </div>
        <div className="field">
          <label htmlFor="time">Temps total</label>
          <select id="time" value={maxMinutes ?? ''} onChange={event => update({ maxMinutes: event.target.value || undefined })}>
            <option value="">Peu importe</option>
            {TIME_LIMITS.map(minutes => <option key={minutes} value={minutes}>{formatMinutes(minutes)} max</option>)}
          </select>
        </div>
        {user && (
          <label className="check check-inline">
            <input type="checkbox" checked={mine} onChange={event => update({ mine: event.target.checked ? '1' : undefined })} />
            Mes recettes
          </label>
        )}
        <button className="btn" type="submit">Rechercher</button>
      </form>

      {tag && (
        <p className="active-filter">
          Étiquette : <span className="chip">{tag}
            <button type="button" aria-label={`Retirer l'étiquette ${tag}`} onClick={() => update({ tag: undefined })}>×</button>
          </span>
        </p>
      )}

      {result.error && <ErrorBox error={result.error} onRetry={result.reload} />}
      {result.loading && !result.data && <Loading />}
      {result.data && (
        <>
          <p className="muted small" role="status">
            {result.data.totalItems} recette{result.data.totalItems > 1 ? 's' : ''}
          </p>
          {result.data.items.length === 0 ? (
            <div className="card empty"><p>Aucune recette ne correspond à ces critères.</p></div>
          ) : (
            <ul className="recipe-grid">
              {result.data.items.map(recipe => (
                <RecipeCard key={recipe.id} recipe={recipe} onTag={value => update({ tag: value })} />
              ))}
            </ul>
          )}
          {result.data.totalPages > 1 && (
            <nav className="pagination" aria-label="Pages de résultats">
              <button type="button" className="btn btn-secondary btn-small" disabled={page === 0}
                onClick={() => update({ page: page > 1 ? String(page - 1) : undefined })}>Précédente</button>
              <span>Page {page + 1} sur {result.data.totalPages}</span>
              <button type="button" className="btn btn-secondary btn-small" disabled={page + 1 >= result.data.totalPages}
                onClick={() => update({ page: String(page + 1) })}>Suivante</button>
            </nav>
          )}
        </>
      )}
    </>
  )
}

function RecipeCard({ recipe, onTag }: { recipe: RecipeSummary; onTag: (tag: string) => void }) {
  return (
    <li className="card recipe-card">
      <h2><Link to={`/recettes/${recipe.id}`}>{recipe.title}</Link></h2>
      {recipe.description && <p className="muted clamp">{recipe.description}</p>}
      <p className="small">
        {formatMinutes(recipe.totalMinutes)} · {DIFFICULTIES[recipe.difficulty]} · {COSTS[recipe.cost]}
      </p>
      <Stars value={recipe.averageRating} count={recipe.ratingCount} />
      <p className="small muted">
        par {recipe.author}
        {recipe.visibility === 'PRIVATE' && <span className="badge badge-muted">Privée</span>}
      </p>
      {recipe.tags.length > 0 && (
        <ul className="tags">
          {[...recipe.tags].sort((a, b) => a.localeCompare(b, 'fr')).map(tag => (
            <li key={tag}><button type="button" className="chip" onClick={() => onTag(tag)}>{tag}</button></li>
          ))}
        </ul>
      )}
    </li>
  )
}
