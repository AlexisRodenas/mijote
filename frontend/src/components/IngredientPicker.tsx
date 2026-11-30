import { useId, useMemo, useState, type KeyboardEvent } from 'react'
import type { Ingredient } from '../api/types'
import { normalize } from '../lib/format'
import { AISLES } from '../lib/labels'

interface Props {
  ingredients: Ingredient[]
  value: Ingredient | null
  onChange: (ingredient: Ingredient | null) => void
  label: string
  hideLabel?: boolean
  /** Ingredients that cannot be picked (already in the list being edited). */
  excludeIds?: number[]
  placeholder?: string
}

const MAX_SUGGESTIONS = 8

/**
 * Text field with suggestions, accent-insensitive ("creme" finds "crème fraîche"). Keyboard: ↑ ↓ Enter Esc.
 * The text starts from `value`; to clear the field from outside, give the picker a new `key`.
 */
export function IngredientPicker({
  ingredients, value, onChange, label, hideLabel = false, excludeIds = [], placeholder = 'Rechercher un ingrédient',
}: Props) {
  const inputId = useId()
  const listId = `${inputId}-list`
  const [text, setText] = useState(value?.name ?? '')
  const [open, setOpen] = useState(false)
  const [active, setActive] = useState(0)

  const excludedKey = excludeIds.join(',')
  const matches = useMemo(() => {
    const query = normalize(text)
    if (!query) {
      return []
    }
    const excluded = new Set(excludedKey ? excludedKey.split(',').map(Number) : [])
    const startsFirst = (ingredient: Ingredient) => (normalize(ingredient.name).startsWith(query) ? 0 : 1)
    return ingredients
      .filter(ingredient => !excluded.has(ingredient.id) && normalize(ingredient.name).includes(query))
      .sort((a, b) => startsFirst(a) - startsFirst(b) || a.name.localeCompare(b.name, 'fr'))
      .slice(0, MAX_SUGGESTIONS)
  }, [text, ingredients, excludedKey])

  const expanded = open && matches.length > 0

  function choose(ingredient: Ingredient) {
    setText(ingredient.name)
    setOpen(false)
    onChange(ingredient)
  }

  function onKeyDown(event: KeyboardEvent<HTMLInputElement>) {
    if (event.key === 'ArrowDown') {
      event.preventDefault()
      setOpen(true)
      setActive(index => (matches.length ? (index + 1) % matches.length : 0))
    } else if (event.key === 'ArrowUp') {
      event.preventDefault()
      setActive(index => (matches.length ? (index - 1 + matches.length) % matches.length : 0))
    } else if (event.key === 'Enter' && expanded) {
      event.preventDefault()
      choose(matches[Math.min(active, matches.length - 1)])
    } else if (event.key === 'Escape') {
      setOpen(false)
    }
  }

  return (
    <div className="combobox">
      <label htmlFor={inputId} className={hideLabel ? 'visually-hidden' : undefined}>{label}</label>
      <input
        id={inputId}
        type="text"
        role="combobox"
        autoComplete="off"
        aria-autocomplete="list"
        aria-expanded={expanded}
        aria-controls={listId}
        aria-activedescendant={expanded ? `${listId}-${active}` : undefined}
        placeholder={placeholder}
        value={text}
        onChange={event => {
          setText(event.target.value)
          setOpen(true)
          setActive(0)
          if (value) {
            onChange(null)
          }
        }}
        onKeyDown={onKeyDown}
        onFocus={() => setOpen(true)}
        onBlur={() => setOpen(false)}
      />
      {expanded && (
        <ul id={listId} role="listbox" className="combobox-list">
          {matches.map((ingredient, index) => (
            <li
              key={ingredient.id}
              id={`${listId}-${index}`}
              role="option"
              aria-selected={index === active}
              className={index === active ? 'active' : undefined}
              // mousedown, not click: the input must not lose focus (and close the list) first
              onMouseDown={event => {
                event.preventDefault()
                choose(ingredient)
              }}
              onMouseEnter={() => setActive(index)}
            >
              <span>{ingredient.name}</span>
              <span className="muted small">{AISLES[ingredient.aisle]}</span>
            </li>
          ))}
        </ul>
      )}
      {open && !value && normalize(text) && matches.length === 0 && (
        <p className="combobox-empty muted small">Aucun ingrédient ne correspond.</p>
      )}
    </div>
  )
}
