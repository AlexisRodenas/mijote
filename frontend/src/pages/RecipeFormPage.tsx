import { useMemo, useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { api } from '../api/endpoints'
import type { Cost, Difficulty, Ingredient, RecipeDetail, RecipeRequest, Unit, Visibility } from '../api/types'
import { IngredientPicker } from '../components/IngredientPicker'
import { ErrorBox, Loading } from '../components/Status'
import { parseDecimal } from '../lib/format'
import { COSTS, DIFFICULTIES, UNITS, keysOf } from '../lib/labels'
import { useAsync } from '../lib/useAsync'
import { useIngredients } from '../lib/useIngredients'
import { useTitle } from '../lib/useTitle'

export function RecipeFormPage() {
  const { id } = useParams()
  const editing = id !== undefined
  const catalogue = useIngredients()
  const existing = useAsync(() => (editing ? api.recipe(Number(id)) : Promise.resolve(null)), id ?? 'new')
  useTitle(editing ? 'Modifier la recette' : 'Nouvelle recette')

  const error = catalogue.error ?? existing.error
  if (error) {
    return <ErrorBox error={error} />
  }
  if (!catalogue.data || existing.data === undefined) {
    return <Loading />
  }
  if (existing.data && !existing.data.mine) {
    return <p className="alert alert-warn">Seul l'auteur peut modifier cette recette.</p>
  }
  return <RecipeForm catalogue={catalogue.data} initial={existing.data} />
}

interface Line {
  key: number
  ingredient: Ingredient | null
  quantity: string
  unit: Unit
  optional: boolean
}

/** Stable React keys for ingredient lines, which can be added, removed and reordered. */
let lineKeys = 0
const newKey = () => ++lineKeys

function RecipeForm({ catalogue, initial }: { catalogue: Ingredient[]; initial: RecipeDetail | null }) {
  const navigate = useNavigate()
  const byId = useMemo(() => new Map(catalogue.map(ingredient => [ingredient.id, ingredient])), [catalogue])

  const [title, setTitle] = useState(initial?.title ?? '')
  const [description, setDescription] = useState(initial?.description ?? '')
  const [servings, setServings] = useState(String(initial?.servings ?? 4))
  const [prepMinutes, setPrepMinutes] = useState(String(initial?.prepMinutes ?? 15))
  const [cookMinutes, setCookMinutes] = useState(String(initial?.cookMinutes ?? 20))
  const [difficulty, setDifficulty] = useState<Difficulty>(initial?.difficulty ?? 'EASY')
  const [cost, setCost] = useState<Cost>(initial?.cost ?? 'CHEAP')
  const [visibility, setVisibility] = useState<Visibility>(initial?.visibility ?? 'PUBLIC')
  const [tags, setTags] = useState(initial?.tags.join(', ') ?? '')
  const [lines, setLines] = useState<Line[]>(() =>
    initial
      ? initial.ingredients.map(line => ({
          key: newKey(),
          ingredient: byId.get(line.ingredientId) ?? null,
          quantity: String(line.quantity).replace('.', ','),
          unit: line.unit,
          optional: line.optional,
        }))
      : [0, 1, 2].map(() => ({ key: newKey(), ingredient: null, quantity: '', unit: 'G' as Unit, optional: false })))
  const [steps, setSteps] = useState<string[]>(initial?.steps ?? ['', ''])
  const [problems, setProblems] = useState<string[]>([])
  const [error, setError] = useState<Error | null>(null)
  const [busy, setBusy] = useState(false)

  function changeLine(key: number, changes: Partial<Line>) {
    setLines(current => current.map(line => (line.key === key ? { ...line, ...changes } : line)))
  }

  function moveLine(index: number, offset: number) {
    setLines(current => {
      const next = [...current]
      const [line] = next.splice(index, 1)
      next.splice(index + offset, 0, line)
      return next
    })
  }

  /** Checks the form like the API would, with French messages, and builds the request. */
  function build(): RecipeRequest | string[] {
    const found: string[] = []
    if (!title.trim()) {
      found.push('Donnez un titre à la recette.')
    }
    const people = Number(servings)
    if (!Number.isInteger(people) || people < 1 || people > 20) {
      found.push('Le nombre de portions va de 1 à 20.')
    }
    const prep = Number(prepMinutes)
    const cook = Number(cookMinutes)
    if (![prep, cook].every(minutes => Number.isInteger(minutes) && minutes >= 0 && minutes <= 1440)) {
      found.push('Les temps sont en minutes, de 0 à 1440.')
    }
    const filled = lines.filter(line => line.ingredient || line.quantity.trim())
    if (filled.length === 0) {
      found.push('Ajoutez au moins un ingrédient.')
    }
    filled.forEach((line, index) => {
      if (!line.ingredient) {
        found.push(`Ingrédient ${index + 1} : choisissez-le dans la liste proposée.`)
      }
      if (!(parseDecimal(line.quantity) > 0)) {
        found.push(`Ingrédient ${index + 1} : indiquez une quantité.`)
      }
    })
    const ids = filled.flatMap(line => (line.ingredient ? [line.ingredient.id] : []))
    if (new Set(ids).size !== ids.length) {
      found.push('Un ingrédient apparaît deux fois.')
    }
    const cleanSteps = steps.map(step => step.trim()).filter(Boolean)
    if (cleanSteps.length === 0) {
      found.push('Ajoutez au moins une étape.')
    }
    const tagList = [...new Set(tags.split(',').map(tag => tag.trim().toLowerCase()).filter(Boolean))]
    if (tagList.length > 10) {
      found.push('10 étiquettes au maximum.')
    }
    if (found.length > 0) {
      return found
    }
    return {
      title: title.trim(),
      description: description.trim() || null,
      servings: people,
      prepMinutes: prep,
      cookMinutes: cook,
      difficulty,
      cost,
      visibility,
      ingredients: filled.map(line => ({
        ingredientId: line.ingredient!.id,
        quantity: parseDecimal(line.quantity),
        unit: line.unit,
        optional: line.optional,
      })),
      steps: cleanSteps,
      tags: tagList,
    }
  }

  async function submit(event: FormEvent) {
    event.preventDefault()
    const result = build()
    if (Array.isArray(result)) {
      setProblems(result)
      window.scrollTo({ top: 0, behavior: 'smooth' })
      return
    }
    setProblems([])
    setError(null)
    setBusy(true)
    try {
      const saved = initial ? await api.updateRecipe(initial.id, result) : await api.createRecipe(result)
      navigate(`/recettes/${saved.id}`)
    } catch (failure) {
      setError(failure as Error)
      setBusy(false)
    }
  }

  const chosenIds = lines.flatMap(line => (line.ingredient ? [line.ingredient.id] : []))

  return (
    <form className="recipe-form" onSubmit={submit} noValidate>
      <p className="breadcrumb">
        <Link to={initial ? `/recettes/${initial.id}` : '/recettes'}>← {initial ? 'La recette' : 'Recettes'}</Link>
      </p>
      <h1>{initial ? 'Modifier la recette' : 'Proposer une recette'}</h1>

      {problems.length > 0 && (
        <div className="alert alert-warn" role="alert">
          <ul>{problems.map(problem => <li key={problem}>{problem}</li>)}</ul>
        </div>
      )}
      {error && <ErrorBox error={error} />}

      <section className="card form">
        <div className="field">
          <label htmlFor="title">Titre</label>
          <input id="title" maxLength={120} value={title} onChange={event => setTitle(event.target.value)} />
        </div>
        <div className="field">
          <label htmlFor="description">Description <span className="muted">(facultatif)</span></label>
          <textarea id="description" rows={2} maxLength={1000} value={description}
            onChange={event => setDescription(event.target.value)} />
        </div>
        <div className="form-row">
          <div className="field field-short">
            <label htmlFor="servings">Portions</label>
            <input id="servings" type="number" min={1} max={20} value={servings} onChange={event => setServings(event.target.value)} />
          </div>
          <div className="field field-short">
            <label htmlFor="prep">Préparation (min)</label>
            <input id="prep" type="number" min={0} max={1440} value={prepMinutes} onChange={event => setPrepMinutes(event.target.value)} />
          </div>
          <div className="field field-short">
            <label htmlFor="cook">Cuisson (min)</label>
            <input id="cook" type="number" min={0} max={1440} value={cookMinutes} onChange={event => setCookMinutes(event.target.value)} />
          </div>
          <div className="field">
            <label htmlFor="difficulty">Difficulté</label>
            <select id="difficulty" value={difficulty} onChange={event => setDifficulty(event.target.value as Difficulty)}>
              {keysOf(DIFFICULTIES).map(key => <option key={key} value={key}>{DIFFICULTIES[key]}</option>)}
            </select>
          </div>
          <div className="field">
            <label htmlFor="cost">Coût</label>
            <select id="cost" value={cost} onChange={event => setCost(event.target.value as Cost)}>
              {keysOf(COSTS).map(key => <option key={key} value={key}>{COSTS[key]}</option>)}
            </select>
          </div>
        </div>
      </section>

      <section className="card form">
        <h2>Ingrédients</h2>
        <p className="hint">
          Mettez l'ingrédient principal en premier : Mijote s'en sert pour varier les repas de la semaine.
          Les allergènes et les régimes compatibles sont calculés automatiquement.
        </p>
        <ol className="line-list">
          {lines.map((line, index) => (
            <li key={line.key} className="line">
              <IngredientPicker
                label={`Ingrédient ${index + 1}`}
                hideLabel
                ingredients={catalogue}
                value={line.ingredient}
                excludeIds={chosenIds.filter(id => id !== line.ingredient?.id)}
                // a newly picked ingredient starts in its own unit: pieces for eggs, grams for flour
                onChange={ingredient => changeLine(line.key, { ingredient, unit: ingredient?.baseUnit ?? line.unit })}
              />
              <label className="visually-hidden" htmlFor={`quantity-${line.key}`}>Quantité {index + 1}</label>
              <input id={`quantity-${line.key}`} className="input-short" inputMode="decimal" placeholder="Qté"
                value={line.quantity} onChange={event => changeLine(line.key, { quantity: event.target.value })} />
              <label className="visually-hidden" htmlFor={`unit-${line.key}`}>Unité {index + 1}</label>
              <select id={`unit-${line.key}`} value={line.unit} disabled={!line.ingredient}
                onChange={event => changeLine(line.key, { unit: event.target.value as Unit })}>
                {(line.ingredient?.units ?? [line.unit]).map(unit => <option key={unit} value={unit}>{UNITS[unit]}</option>)}
              </select>
              <label className="check check-inline small">
                <input type="checkbox" checked={line.optional}
                  onChange={event => changeLine(line.key, { optional: event.target.checked })} />
                facultatif
              </label>
              <span className="line-actions">
                <button type="button" className="icon-button" aria-label={`Monter l'ingrédient ${index + 1}`}
                  disabled={index === 0} onClick={() => moveLine(index, -1)}>↑</button>
                <button type="button" className="icon-button" aria-label={`Descendre l'ingrédient ${index + 1}`}
                  disabled={index === lines.length - 1} onClick={() => moveLine(index, 1)}>↓</button>
                <button type="button" className="icon-button" aria-label={`Retirer l'ingrédient ${index + 1}`}
                  onClick={() => setLines(current => current.filter(other => other.key !== line.key))}>×</button>
              </span>
            </li>
          ))}
        </ol>
        <button type="button" className="btn btn-secondary btn-small" disabled={lines.length >= 40}
          onClick={() => setLines(current => [...current, { key: newKey(), ingredient: null, quantity: '', unit: 'G', optional: false }])}>
          Ajouter un ingrédient
        </button>
      </section>

      <section className="card form">
        <h2>Étapes</h2>
        <ol className="step-list">
          {steps.map((step, index) => (
            <li key={index} className="step-edit">
              <label htmlFor={`step-${index}`}>Étape {index + 1}</label>
              <textarea id={`step-${index}`} rows={2} maxLength={2000} value={step}
                onChange={event => setSteps(current => current.map((other, at) => (at === index ? event.target.value : other)))} />
              <button type="button" className="icon-button" aria-label={`Retirer l'étape ${index + 1}`}
                disabled={steps.length === 1}
                onClick={() => setSteps(current => current.filter((_, at) => at !== index))}>×</button>
            </li>
          ))}
        </ol>
        <button type="button" className="btn btn-secondary btn-small" disabled={steps.length >= 30}
          onClick={() => setSteps(current => [...current, ''])}>
          Ajouter une étape
        </button>
      </section>

      <section className="card form">
        <div className="field">
          <label htmlFor="tags">Étiquettes <span className="muted">(séparées par des virgules)</span></label>
          <input id="tags" placeholder="rapide, végétarien, four" value={tags} onChange={event => setTags(event.target.value)} />
        </div>
        <fieldset className="field">
          <legend>Visibilité</legend>
          <label className="check">
            <input type="radio" name="visibility" checked={visibility === 'PUBLIC'} onChange={() => setVisibility('PUBLIC')} />
            <span><strong>Publique</strong><span className="hint">Visible par tous, et proposée dans les plannings.</span></span>
          </label>
          <label className="check">
            <input type="radio" name="visibility" checked={visibility === 'PRIVATE'} onChange={() => setVisibility('PRIVATE')} />
            <span><strong>Privée</strong><span className="hint">Visible par vous seul, et dans vos plannings.</span></span>
          </label>
        </fieldset>
      </section>

      <div className="actions">
        <button className="btn" type="submit" disabled={busy}>{initial ? 'Enregistrer' : 'Publier la recette'}</button>
        <Link className="btn btn-secondary" to={initial ? `/recettes/${initial.id}` : '/recettes'}>Annuler</Link>
      </div>
    </form>
  )
}
