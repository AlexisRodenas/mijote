import { useId } from 'react'
import { formatNumber } from '../lib/format'

/** Average rating as stars, or "Pas encore noté". */
export function Stars({ value, count }: { value: number | null; count: number }) {
  if (value === null || count === 0) {
    return <span className="stars muted">Pas encore noté</span>
  }
  const rounded = Math.round(value)
  const average = formatNumber(Math.round(value * 10) / 10)
  return (
    <span className="stars" title={`${average} sur 5`}>
      <span aria-hidden="true" className="stars-glyphs">{'★'.repeat(rounded)}{'☆'.repeat(5 - rounded)}</span>
      <span className="visually-hidden">{average} sur 5</span>
      <span className="muted"> ({count} avis)</span>
    </span>
  )
}

/** Five radio buttons drawn as stars. */
export function StarInput({ value, onChange }: { value: number; onChange: (stars: number) => void }) {
  const name = useId()
  return (
    <fieldset className="star-input">
      <legend>Votre note</legend>
      {[1, 2, 3, 4, 5].map(stars => (
        <label key={stars} className={stars <= value ? 'on' : undefined}>
          <input
            type="radio"
            name={name}
            value={stars}
            checked={value === stars}
            onChange={() => onChange(stars)}
            className="visually-hidden"
          />
          <span aria-hidden="true">★</span>
          <span className="visually-hidden">{stars} sur 5</span>
        </label>
      ))}
    </fieldset>
  )
}
