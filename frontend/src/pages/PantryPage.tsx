import { useState, type FormEvent } from 'react'
import { api } from '../api/endpoints'
import type { Ingredient, PantryItem, Unit } from '../api/types'
import { IngredientPicker } from '../components/IngredientPicker'
import { ErrorBox, Loading } from '../components/Status'
import { daysUntil, expiry, formatQuantity, parseDecimal } from '../lib/format'
import { UNITS } from '../lib/labels'
import { useAsync } from '../lib/useAsync'
import { useIngredients } from '../lib/useIngredients'
import { useTitle } from '../lib/useTitle'

/** Days before expiry from which the planner uses an ingredient first (MealPlanner.EXPIRES_SOON_DAYS). */
const SOON = 4

export function PantryPage() {
  useTitle('Garde-manger')
  const items = useAsync(api.pantry, 'pantry')
  const catalogue = useIngredients()

  if (items.error || catalogue.error) {
    const error = (items.error ?? catalogue.error) as Error
    return <ErrorBox error={error} onRetry={() => { items.reload(); catalogue.reload() }} />
  }
  if (!items.data || !catalogue.data) {
    return <Loading />
  }

  const units = new Map(catalogue.data.map(ingredient => [ingredient.id, ingredient.units]))
  const expiresSoon = (item: PantryItem) => item.expiresOn !== null && daysUntil(item.expiresOn) <= SOON
  const soon = items.data.filter(expiresSoon).sort((a, b) => (a.expiresOn ?? '').localeCompare(b.expiresOn ?? ''))
  const others = items.data.filter(item => !expiresSoon(item))

  return (
    <>
      <div className="page-head">
        <h1>Garde-manger</h1>
        <p className="muted">
          Ce que vous avez déjà. Mijote s'en sert pour choisir les repas et raccourcir la liste de courses.
        </p>
      </div>
      <AddForm catalogue={catalogue.data} onAdded={items.reload} />
      {items.data.length === 0 && (
        <div className="card empty"><p>Votre garde-manger est vide. Ajoutez ce que vous avez dans vos placards.</p></div>
      )}
      {soon.length > 0 && (
        <section>
          <h2>À utiliser vite</h2>
          <ul className="pantry-list card">
            {soon.map(item => (
              <PantryRow key={item.id} item={item} units={units.get(item.ingredientId) ?? [item.unit]} onChanged={items.reload} />
            ))}
          </ul>
        </section>
      )}
      {others.length > 0 && (
        <section>
          <h2>{soon.length > 0 ? 'Le reste du stock' : 'En stock'}</h2>
          <ul className="pantry-list card">
            {others.map(item => (
              <PantryRow key={item.id} item={item} units={units.get(item.ingredientId) ?? [item.unit]} onChanged={items.reload} />
            ))}
          </ul>
        </section>
      )}
    </>
  )
}

function AddForm({ catalogue, onAdded }: { catalogue: Ingredient[]; onAdded: () => void }) {
  const [ingredient, setIngredient] = useState<Ingredient | null>(null)
  const [quantity, setQuantity] = useState('')
  const [unit, setUnit] = useState<Unit>('G')
  const [expiresOn, setExpiresOn] = useState('')
  const [pickerKey, setPickerKey] = useState(0)
  const [problem, setProblem] = useState<string | null>(null)
  const [error, setError] = useState<Error | null>(null)
  const [busy, setBusy] = useState(false)

  async function submit(event: FormEvent) {
    event.preventDefault()
    const amount = parseDecimal(quantity)
    if (!ingredient) {
      setProblem('Choisissez un ingrédient dans la liste.')
      return
    }
    if (!(amount > 0)) {
      setProblem('Indiquez une quantité.')
      return
    }
    setProblem(null)
    setError(null)
    setBusy(true)
    try {
      await api.addToPantry(ingredient.id, amount, unit, expiresOn || null)
      setIngredient(null)
      setQuantity('')
      setExpiresOn('')
      setPickerKey(key => key + 1)
      onAdded()
    } catch (failure) {
      setError(failure as Error)
    } finally {
      setBusy(false)
    }
  }

  return (
    <form className="card form add-form" onSubmit={submit} aria-label="Ajouter au garde-manger">
      <h2 className="card-title">Ajouter</h2>
      {problem && <p className="alert alert-warn" role="alert">{problem}</p>}
      {error && <ErrorBox error={error} />}
      <div className="form-row">
        <div className="field grow">
          <IngredientPicker
            key={pickerKey}
            label="Ingrédient"
            ingredients={catalogue}
            value={ingredient}
            onChange={picked => {
              setIngredient(picked)
              if (picked) {
                setUnit(picked.baseUnit)
              }
            }}
          />
        </div>
        <div className="field field-short">
          <label htmlFor="add-quantity">Quantité</label>
          <input id="add-quantity" inputMode="decimal" value={quantity} onChange={event => setQuantity(event.target.value)} />
        </div>
        <div className="field field-short">
          <label htmlFor="add-unit">Unité</label>
          <select id="add-unit" value={unit} disabled={!ingredient} onChange={event => setUnit(event.target.value as Unit)}>
            {(ingredient?.units ?? [unit]).map(option => <option key={option} value={option}>{UNITS[option]}</option>)}
          </select>
        </div>
        <div className="field">
          <label htmlFor="add-expiry">Périme le <span className="muted">(facultatif)</span></label>
          <input id="add-expiry" type="date" value={expiresOn} onChange={event => setExpiresOn(event.target.value)} />
        </div>
        <button className="btn" type="submit" disabled={busy}>Ajouter</button>
      </div>
      <p className="hint">Si l'ingrédient est déjà en stock, les quantités s'additionnent, même dans une autre unité.</p>
    </form>
  )
}

function PantryRow({ item, units, onChanged }: { item: PantryItem; units: Unit[]; onChanged: () => void }) {
  const [editing, setEditing] = useState(false)
  const [quantity, setQuantity] = useState(String(item.quantity).replace('.', ','))
  const [unit, setUnit] = useState<Unit>(item.unit)
  const [expiresOn, setExpiresOn] = useState(item.expiresOn ?? '')
  const [error, setError] = useState<Error | null>(null)
  const status = expiry(item.expiresOn)

  async function run(action: () => Promise<unknown>) {
    setError(null)
    try {
      await action()
      setEditing(false)
      onChanged()
    } catch (failure) {
      setError(failure as Error)
    }
  }

  if (editing) {
    return (
      <li className="pantry-row editing">
        <form
          className="form-row"
          onSubmit={event => {
            event.preventDefault()
            const amount = parseDecimal(quantity)
            if (amount >= 0) {
              run(() => api.setPantryItem(item.id, { quantity: amount, unit, expiresOn: expiresOn || null }))
            }
          }}
        >
          <strong className="grow">{item.name}</strong>
          <label className="visually-hidden" htmlFor={`qty-${item.id}`}>Quantité</label>
          <input id={`qty-${item.id}`} className="input-short" inputMode="decimal" value={quantity}
            onChange={event => setQuantity(event.target.value)} />
          <label className="visually-hidden" htmlFor={`unit-${item.id}`}>Unité</label>
          <select id={`unit-${item.id}`} value={unit} onChange={event => setUnit(event.target.value as Unit)}>
            {units.map(option => <option key={option} value={option}>{UNITS[option]}</option>)}
          </select>
          <label className="visually-hidden" htmlFor={`exp-${item.id}`}>Périme le</label>
          <input id={`exp-${item.id}`} type="date" value={expiresOn} onChange={event => setExpiresOn(event.target.value)} />
          <button className="btn btn-small" type="submit">Enregistrer</button>
          <button className="btn-link" type="button" onClick={() => setEditing(false)}>Annuler</button>
        </form>
        {error && <ErrorBox error={error} />}
      </li>
    )
  }

  return (
    <li className="pantry-row">
      <span className="item-name grow">{item.name}</span>
      <span className="item-qty">{formatQuantity(item.quantity, item.unit)}</span>
      <span className="pantry-expiry">
        {status && <span className={`badge badge-${status.tone}`}>{status.label}</span>}
      </span>
      <span className="row-actions">
        <button type="button" className="btn-link" onClick={() => setEditing(true)}>Modifier</button>
        <button type="button" className="btn-link danger" onClick={() => run(() => api.deletePantryItem(item.id))}>
          Retirer<span className="visually-hidden"> {item.name}</span>
        </button>
      </span>
      {error && <ErrorBox error={error} />}
    </li>
  )
}
