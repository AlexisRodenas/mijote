import { useState, type FormEvent } from 'react'
import { Link, useLocation } from 'react-router'
import { api } from '../api/endpoints'
import type { Allergen, Diet, Ingredient, Preferences } from '../api/types'
import { IngredientPicker } from '../components/IngredientPicker'
import { ErrorBox, Loading } from '../components/Status'
import { formatMinutes } from '../lib/format'
import { ALLERGENS, DIETS, keysOf } from '../lib/labels'
import { useAsync } from '../lib/useAsync'
import { useIngredients } from '../lib/useIngredients'
import { useTitle } from '../lib/useTitle'

const DIET_HINTS: Record<Diet, string> = {
  OMNIVORE: 'Tout, sans restriction.',
  PESCATARIAN: 'Pas de viande, mais du poisson et des fruits de mer.',
  VEGETARIAN: 'Ni viande ni poisson.',
  VEGAN: "Aucun produit d'origine animale.",
}

const TIME_LIMITS = [20, 30, 45, 60, 90]

export function PreferencesPage() {
  useTitle('Préférences')
  const preferences = useAsync(api.preferences, 'preferences')
  const catalogue = useIngredients()
  const welcome = Boolean((useLocation().state as { welcome?: boolean } | null)?.welcome)

  const error = preferences.error ?? catalogue.error
  if (error) {
    return <ErrorBox error={error} onRetry={() => { preferences.reload(); catalogue.reload() }} />
  }
  if (!preferences.data || !catalogue.data) {
    return <Loading />
  }
  return (
    <PreferencesForm initial={preferences.data} catalogue={catalogue.data} welcome={welcome} onSaved={preferences.setData} />
  )
}

function PreferencesForm({ initial, catalogue, welcome, onSaved }: {
  initial: Preferences
  catalogue: Ingredient[]
  welcome: boolean
  onSaved: (preferences: Preferences) => void
}) {
  const [householdSize, setHouseholdSize] = useState(String(initial.householdSize))
  const [diet, setDiet] = useState<Diet>(initial.diet)
  const [allergens, setAllergens] = useState<Allergen[]>(initial.allergens)
  const [excluded, setExcluded] = useState<number[]>(initial.excludedIngredientIds)
  const [maxTotalMinutes, setMaxTotalMinutes] = useState(initial.maxTotalMinutes ? String(initial.maxTotalMinutes) : '')
  const [mealsPerWeek, setMealsPerWeek] = useState(String(initial.mealsPerWeek))
  const [preferStock, setPreferStock] = useState(initial.preferStock)
  const [pickerKey, setPickerKey] = useState(0)
  const [saved, setSaved] = useState(false)
  const [error, setError] = useState<Error | null>(null)
  const [busy, setBusy] = useState(false)
  const names = new Map(catalogue.map(ingredient => [ingredient.id, ingredient.name]))
  const timeOptions = [...new Set([...TIME_LIMITS, ...(initial.maxTotalMinutes ? [initial.maxTotalMinutes] : [])])].sort((a, b) => a - b)

  async function submit(event: FormEvent) {
    event.preventDefault()
    setBusy(true)
    setError(null)
    setSaved(false)
    try {
      onSaved(await api.savePreferences({
        householdSize: Number(householdSize),
        diet,
        allergens,
        excludedIngredientIds: excluded,
        maxTotalMinutes: maxTotalMinutes ? Number(maxTotalMinutes) : null,
        mealsPerWeek: Number(mealsPerWeek),
        preferStock,
      }))
      setSaved(true)
    } catch (failure) {
      setError(failure as Error)
    } finally {
      setBusy(false)
    }
  }

  return (
    <form className="preferences" onSubmit={submit}>
      <div className="page-head">
        <h1>Préférences</h1>
        <p className="muted">Mijote ne propose que des recettes qui respectent ces choix.</p>
      </div>
      {welcome && (
        <p className="alert alert-good">
          Bienvenue ! Indiquez comment vous mangez, puis remplissez votre garde-manger : Mijote pourra préparer votre semaine.
        </p>
      )}

      <section className="card form">
        <h2>Le foyer</h2>
        <div className="form-row">
          <div className="field field-short">
            <label htmlFor="household">Personnes</label>
            <input id="household" type="number" min={1} max={12} required value={householdSize}
              onChange={event => setHouseholdSize(event.target.value)} />
          </div>
          <div className="field field-short">
            <label htmlFor="meals-per-week">Repas par semaine</label>
            <input id="meals-per-week" type="number" min={1} max={14} required value={mealsPerWeek}
              onChange={event => setMealsPerWeek(event.target.value)} />
          </div>
          <div className="field">
            <label htmlFor="max-time">Temps maximal par repas</label>
            <select id="max-time" value={maxTotalMinutes} onChange={event => setMaxTotalMinutes(event.target.value)}>
              <option value="">Pas de limite</option>
              {timeOptions.map(minutes => <option key={minutes} value={minutes}>{formatMinutes(minutes)}</option>)}
            </select>
          </div>
        </div>
        <label className="check">
          <input type="checkbox" checked={preferStock} onChange={event => setPreferStock(event.target.checked)} />
          <span>
            <strong>Utiliser d'abord mon garde-manger</strong>
            <span className="hint">Le planning privilégie ce que vous avez déjà et ce qui périme bientôt.</span>
          </span>
        </label>
      </section>

      <section className="card form">
        <fieldset>
          <legend><h2>Régime</h2></legend>
          <div className="choice-grid">
            {keysOf(DIETS).map(key => (
              <label key={key} className={`choice ${diet === key ? 'selected' : ''}`}>
                <input type="radio" name="diet" value={key} checked={diet === key} onChange={() => setDiet(key)} />
                <span><strong>{DIETS[key]}</strong><span className="hint">{DIET_HINTS[key]}</span></span>
              </label>
            ))}
          </div>
        </fieldset>
      </section>

      <section className="card form">
        <fieldset>
          <legend><h2>Allergies</h2></legend>
          <p className="hint">Les 14 allergènes à déclaration obligatoire en Europe.</p>
          <div className="checkbox-grid">
            {keysOf(ALLERGENS).map(key => (
              <label key={key} className="check check-inline">
                <input
                  type="checkbox"
                  checked={allergens.includes(key)}
                  onChange={event => setAllergens(current =>
                    event.target.checked ? [...current, key] : current.filter(other => other !== key))}
                />
                {ALLERGENS[key]}
              </label>
            ))}
          </div>
        </fieldset>
      </section>

      <section className="card form">
        <h2>Aliments que vous ne voulez pas</h2>
        {excluded.length > 0 && (
          <ul className="tags">
            {excluded.map(id => (
              <li key={id}>
                <span className="chip">
                  {names.get(id) ?? `#${id}`}
                  <button type="button" aria-label={`Retirer ${names.get(id) ?? ''}`}
                    onClick={() => setExcluded(current => current.filter(other => other !== id))}>×</button>
                </span>
              </li>
            ))}
          </ul>
        )}
        <IngredientPicker
          key={pickerKey}
          label="Ajouter un aliment"
          ingredients={catalogue}
          value={null}
          excludeIds={excluded}
          onChange={ingredient => {
            if (ingredient) {
              setExcluded(current => [...current, ingredient.id])
              setPickerKey(key => key + 1)
            }
          }}
        />
        <p className="hint">Une recette qui en contient n'est jamais proposée, sauf s'il y est facultatif.</p>
      </section>

      {error && <ErrorBox error={error} />}
      {saved && (
        <p className="alert alert-good" role="status">
          Préférences enregistrées. <Link to="/garde-manger">Remplir le garde-manger</Link> ou{' '}
          <Link to="/semaine">préparer la semaine</Link>.
        </p>
      )}
      <div className="actions">
        <button className="btn" type="submit" disabled={busy}>Enregistrer</button>
      </div>
    </form>
  )
}
