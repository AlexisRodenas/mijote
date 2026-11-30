import { useState } from 'react'
import { Link } from 'react-router'
import { api } from '../api/endpoints'
import type { ShoppingItem } from '../api/types'
import { ErrorBox, Loading } from '../components/Status'
import { formatDay, formatQuantity } from '../lib/format'
import { AISLES } from '../lib/labels'
import { useAsync } from '../lib/useAsync'
import { useTitle } from '../lib/useTitle'

export function ShoppingPage() {
  useTitle('Liste de courses')
  const plan = useAsync(api.currentPlan, 'plan')
  const [pending, setPending] = useState<number[]>([])
  const [error, setError] = useState<Error | null>(null)

  if (plan.error) {
    return <ErrorBox error={plan.error} onRetry={plan.reload} />
  }
  if (plan.data === undefined) {
    return <Loading />
  }
  if (plan.data === null) {
    return (
      <>
        <h1>Liste de courses</h1>
        <div className="card empty">
          <p>La liste de courses se crée avec le planning de la semaine.</p>
          <Link className="btn" to="/semaine">Préparer ma semaine</Link>
        </div>
      </>
    )
  }

  const current = plan.data
  const { total, checked, aisles } = current.shopping

  async function toggle(item: ShoppingItem) {
    setPending(ids => [...ids, item.id])
    setError(null)
    try {
      plan.setData(await api.checkItem(current.id, item.id, !item.checked))
    } catch (failure) {
      setError(failure as Error)
    } finally {
      setPending(ids => ids.filter(id => id !== item.id))
    }
  }

  return (
    <>
      <div className="page-head">
        <h1>Liste de courses</h1>
        <p className="muted">Semaine du {formatDay(current.weekStart)}</p>
      </div>
      {error && <ErrorBox error={error} />}
      {total === 0 ? (
        <div className="card empty">
          <p>Rien à acheter : votre garde-manger couvre toute la semaine.</p>
        </div>
      ) : (
        <>
          <div className="progress-line">
            <span><strong>{checked} / {total}</strong> articles achetés</span>
            <progress max={total} value={checked} aria-label="Articles achetés" />
          </div>
          {aisles.map(group => (
            <section key={group.aisle} className="card aisle">
              <h2>{AISLES[group.aisle]}</h2>
              <ul className="checklist">
                {group.items.map(item => (
                  <li key={item.id} className={item.checked ? 'done' : undefined}>
                    <label>
                      <input
                        type="checkbox"
                        checked={item.checked}
                        disabled={pending.includes(item.id)}
                        onChange={() => toggle(item)}
                      />
                      <span className="item-name">{item.name}</span>
                      <span className="item-qty">{formatQuantity(item.quantity, item.unit)}</span>
                    </label>
                  </li>
                ))}
              </ul>
            </section>
          ))}
        </>
      )}
      <p className="hint">
        Cocher un article l'ajoute au garde-manger, le décocher l'en retire.
        Le sel, le poivre et l'huile ne sont jamais listés : vérifiez vos placards.
      </p>
    </>
  )
}
