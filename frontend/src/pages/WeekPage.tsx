import { useState, type FormEvent } from 'react'
import { Link } from 'react-router'
import { api } from '../api/endpoints'
import type { Plan, PlannedMeal, Preferences } from '../api/types'
import { ErrorBox, Loading } from '../components/Status'
import { capitalize, formatDay, formatMinutes } from '../lib/format'
import { SLOTS } from '../lib/labels'
import { useAsync } from '../lib/useAsync'
import { useTitle } from '../lib/useTitle'

export function WeekPage() {
  useTitle('Ma semaine')
  const plan = useAsync(api.currentPlan, 'plan')
  const preferences = useAsync(api.preferences, 'preferences')

  if (plan.error) {
    return <ErrorBox error={plan.error} onRetry={plan.reload} />
  }
  if (plan.data === undefined) {
    return <Loading />
  }
  const current = plan.data
  const generateForm = (
    <GenerateForm
      key={preferences.data ? 'loaded' : 'defaults'}
      preferences={preferences.data}
      replaces={current !== null}
      onGenerated={plan.setData}
    />
  )

  return (
    <>
      <div className="page-head">
        <h1>Ma semaine</h1>
        {current && <p className="muted">Semaine du {formatDay(current.weekStart)}</p>}
      </div>
      {current ? (
        <>
          <PlanSummary plan={current} />
          <WeekMeals plan={current} diet={preferences.data?.diet} onChange={plan.setData} />
          <details className="card">
            <summary>Refaire le planning</summary>
            {generateForm}
          </details>
        </>
      ) : (
        <div className="card">
          <h2>Pas encore de planning</h2>
          <p>
            Mijote choisit les repas selon vos préférences et ce qu'il y a dans votre{' '}
            <Link to="/garde-manger">garde-manger</Link>, puis prépare la liste de courses.
          </p>
          {generateForm}
        </div>
      )}
    </>
  )
}

function PlanSummary({ plan }: { plan: Plan }) {
  const { total, checked } = plan.shopping
  const nothingInStock = plan.meals.every(meal => meal.fromStock === 0)
  return (
    <div className="card summary">
      <p>
        <strong>{plan.meals.length} repas</strong> prévus ·{' '}
        {total === 0
          ? 'rien à acheter'
          : <><strong>{total - checked}</strong> article{total - checked > 1 ? 's' : ''} à acheter</>}
      </p>
      <div className="actions">
        <Link className="btn" to="/courses">Liste de courses</Link>
        <Link className="btn btn-secondary" to="/garde-manger">Garde-manger</Link>
      </div>
      {nothingInStock && (
        <p className="hint">
          Aucun repas n'utilise votre stock : ajoutez ce que vous avez déjà dans le garde-manger, puis refaites le planning.
        </p>
      )}
    </div>
  )
}

function WeekMeals({ plan, diet, onChange }: {
  plan: Plan
  diet: Preferences['diet'] | undefined
  onChange: (plan: Plan) => void
}) {
  const [swapping, setSwapping] = useState<number | null>(null)
  const days: { day: string; meals: PlannedMeal[] }[] = []
  for (const meal of plan.meals) {
    const last = days.at(-1)
    if (last && last.day === meal.day) {
      last.meals.push(meal)
    } else {
      days.push({ day: meal.day, meals: [meal] })
    }
  }

  return (
    <ol className="week">
      {days.map(({ day, meals }) => (
        <li key={day} className="card day">
          <h2 className="day-name">{capitalize(formatDay(day))}</h2>
          <ul className="meals">
            {meals.map(meal => (
              <li key={meal.id} className="meal">
                <div className="meal-row">
                  <span className="slot">{SLOTS[meal.slot]}</span>
                  <div className="meal-main">
                    <Link to={`/recettes/${meal.recipeId}`} className="meal-title">{meal.title}</Link>
                    <span className="muted small">{formatMinutes(meal.totalMinutes)} · {meal.servings} pers.</span>
                  </div>
                  <StockBadge meal={meal} />
                  <button
                    type="button"
                    className="btn-link"
                    aria-expanded={swapping === meal.id}
                    onClick={() => setSwapping(swapping === meal.id ? null : meal.id)}
                  >
                    {swapping === meal.id ? 'Annuler' : 'Remplacer'}
                  </button>
                </div>
                {swapping === meal.id && (
                  <SwapPanel
                    planId={plan.id}
                    meal={meal}
                    diet={diet}
                    onSwapped={updated => {
                      setSwapping(null)
                      onChange(updated)
                    }}
                  />
                )}
              </li>
            ))}
          </ul>
        </li>
      ))}
    </ol>
  )
}

function StockBadge({ meal }: { meal: PlannedMeal }) {
  if (meal.counted === 0) {
    return <span />
  }
  const title = `${meal.fromStock} ingrédient${meal.fromStock > 1 ? 's' : ''} sur ${meal.counted} déjà dans le garde-manger`
  if (meal.fromStock === meal.counted) {
    return <span className="badge badge-good" title={title}>Tout en stock</span>
  }
  return (
    <span className={`badge ${meal.fromStock > 0 ? 'badge-accent' : 'badge-muted'}`} title={title}>
      {meal.fromStock}/{meal.counted} en stock
    </span>
  )
}

function SwapPanel({ planId, meal, diet, onSwapped }: {
  planId: number
  meal: PlannedMeal
  diet: Preferences['diet'] | undefined
  onSwapped: (plan: Plan) => void
}) {
  const [text, setText] = useState('')
  const [query, setQuery] = useState('')
  const [error, setError] = useState<Error | null>(null)
  const results = useAsync(() => api.recipes({ q: query, diet, size: 8 }), `${query}|${diet ?? ''}`)

  async function pick(recipeId: number) {
    setError(null)
    try {
      onSwapped(await api.swapMeal(planId, meal.id, recipeId))
    } catch (failure) {
      setError(failure as Error)
    }
  }

  return (
    <div className="swap-panel">
      <form
        role="search"
        className="inline-form"
        onSubmit={event => {
          event.preventDefault()
          setQuery(text.trim())
        }}
      >
        <label htmlFor={`swap-${meal.id}`} className="visually-hidden">Chercher une recette</label>
        <input id={`swap-${meal.id}`} type="search" placeholder="Chercher une autre recette"
          value={text} onChange={event => setText(event.target.value)} />
        <button className="btn btn-secondary btn-small" type="submit">Chercher</button>
      </form>
      {error && <ErrorBox error={error} />}
      {results.error && <ErrorBox error={results.error} onRetry={results.reload} />}
      {results.loading && <Loading />}
      {results.data && (
        <ul className="swap-results">
          {results.data.items.filter(recipe => recipe.id !== meal.recipeId).map(recipe => (
            <li key={recipe.id}>
              <span>{recipe.title} <span className="muted small">{formatMinutes(recipe.totalMinutes)}</span></span>
              <button type="button" className="btn btn-small" onClick={() => pick(recipe.id)}>Choisir</button>
            </li>
          ))}
          {results.data.items.length === 0 && <li className="muted">Aucune recette trouvée.</li>}
        </ul>
      )}
    </div>
  )
}

function GenerateForm({ preferences, replaces, onGenerated }: {
  preferences: Preferences | undefined
  replaces: boolean
  onGenerated: (plan: Plan) => void
}) {
  const [meals, setMeals] = useState(String(preferences?.mealsPerWeek ?? 7))
  const [preferStock, setPreferStock] = useState(preferences?.preferStock ?? true)
  const [error, setError] = useState<Error | null>(null)
  const [busy, setBusy] = useState(false)

  async function submit(event: FormEvent) {
    event.preventDefault()
    if (replaces && !window.confirm('Remplacer le planning et la liste de courses de la semaine ?')) {
      return
    }
    setBusy(true)
    setError(null)
    try {
      onGenerated(await api.generatePlan({ meals: Number(meals), preferStock }))
    } catch (failure) {
      setError(failure as Error)
    } finally {
      setBusy(false)
    }
  }

  return (
    <form className="form generate-form" onSubmit={submit}>
      {error && <ErrorBox error={error} />}
      <div className="field field-short">
        <label htmlFor="meals">Nombre de repas</label>
        <input id="meals" type="number" min={1} max={14} required
          value={meals} onChange={event => setMeals(event.target.value)} />
        <p className="hint">Jusqu'à 7 : un dîner par jour. Au-delà, Mijote ajoute des déjeuners.</p>
      </div>
      <label className="check">
        <input type="checkbox" checked={preferStock} onChange={event => setPreferStock(event.target.checked)} />
        <span>
          <strong>Utiliser d'abord mon garde-manger</strong>
          <span className="hint">
            Privilégie les recettes que votre stock couvre et les produits qui périment bientôt.
            Sinon, Mijote privilégie la variété et les recettes les mieux notées.
          </span>
        </span>
      </label>
      <button className="btn" type="submit" disabled={busy}>
        {busy ? 'Préparation…' : replaces ? 'Refaire la semaine' : 'Préparer ma semaine'}
      </button>
    </form>
  )
}
