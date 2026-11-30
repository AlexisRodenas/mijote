import type { IsoDate, Unit } from '../api/types'
import { UNITS } from './labels'

const numberFormat = new Intl.NumberFormat('fr-FR', { maximumFractionDigits: 2 })

export function formatNumber(value: number): string {
  return numberFormat.format(value)
}

/** Reads a number typed the French way or not: "1,5" and "1.5" give 1.5; anything else gives NaN. */
export function parseDecimal(text: string): number {
  const cleaned = text.trim().replace(',', '.')
  return cleaned === '' ? Number.NaN : Number(cleaned)
}

/** "250 g", "1,5 kg", "2 c. à soupe", "× 3" for pieces (shown after the ingredient name). */
export function formatQuantity(quantity: number, unit: Unit): string {
  if (unit === 'G' && quantity >= 1000) {
    return `${formatNumber(quantity / 1000)} kg`
  }
  if (unit === 'ML' && quantity >= 1000) {
    return `${formatNumber(quantity / 1000)} l`
  }
  if (unit === 'PIECE') {
    return `× ${formatNumber(quantity)}`
  }
  if (unit === 'PINCH') {
    return `${formatNumber(quantity)} ${quantity >= 2 ? 'pincées' : 'pincée'}`
  }
  return `${formatNumber(quantity)} ${UNITS[unit]}`
}

/**
 * A recipe quantity for another number of people, rounded to what you can measure:
 * pieces, spoons and pinches by halves (never below one half), grams and millilitres to the unit.
 */
export function scaleQuantity(quantity: number, unit: Unit, scale: number): number {
  if (scale === 1) {
    return quantity
  }
  const value = quantity * scale
  if (unit === 'PIECE' || unit === 'TSP' || unit === 'TBSP' || unit === 'PINCH') {
    return Math.max(0.5, Math.round(value * 2) / 2)
  }
  return value >= 10 ? Math.round(value) : Math.round(value * 10) / 10
}

/** "25 min", "1 h", "1 h 10". */
export function formatMinutes(minutes: number): string {
  if (minutes < 60) {
    return `${minutes} min`
  }
  const hours = Math.floor(minutes / 60)
  const rest = minutes % 60
  return rest === 0 ? `${hours} h` : `${hours} h ${String(rest).padStart(2, '0')}`
}

/** Days from `today` to an ISO date, counted on calendar days. */
export function daysUntil(date: IsoDate, today: Date = new Date()): number {
  const [year, month, day] = date.split('-').map(Number)
  const target = Date.UTC(year, month - 1, day)
  const start = Date.UTC(today.getFullYear(), today.getMonth(), today.getDate())
  return Math.round((target - start) / 86_400_000)
}

export type Tone = 'danger' | 'warn' | 'neutral'

/** How urgent an expiry date is. Ingredients that expire within 4 days are used first by the planner. */
export function expiry(date: IsoDate | null, today: Date = new Date()): { label: string; tone: Tone } | null {
  if (!date) {
    return null
  }
  const days = daysUntil(date, today)
  if (days < 0) {
    return { label: 'Périmé', tone: 'danger' }
  }
  if (days === 0) {
    return { label: "Périme aujourd'hui", tone: 'danger' }
  }
  if (days === 1) {
    return { label: 'Périme demain', tone: 'warn' }
  }
  if (days <= 4) {
    return { label: `Périme dans ${days} jours`, tone: 'warn' }
  }
  return { label: `Jusqu'au ${formatDate(date)}`, tone: 'neutral' }
}

const dayFormat = new Intl.DateTimeFormat('fr-FR', { weekday: 'long', day: 'numeric', month: 'long', timeZone: 'UTC' })
const dateFormat = new Intl.DateTimeFormat('fr-FR', { day: 'numeric', month: 'short', timeZone: 'UTC' })

function utc(date: IsoDate): Date {
  return new Date(`${date}T00:00:00Z`)
}

/** "lundi 7 décembre", "mardi 1er décembre". */
export function formatDay(date: IsoDate): string {
  return dayFormat.format(utc(date)).replace(/^(\S+ )1 /, '$11er ')
}

/** "lundi 7 décembre" → "Lundi 7 décembre" (only the first letter: French months take no capital). */
export function capitalize(text: string): string {
  return text.charAt(0).toUpperCase() + text.slice(1)
}

/** "7 déc.". */
export function formatDate(date: IsoDate): string {
  return dateFormat.format(utc(date))
}

/** Lower case without accents or ligatures, to compare "creme" with "Crème" and "oeuf" with "œuf". */
export function normalize(text: string): string {
  return text
    .normalize('NFD')
    .replace(/\p{Diacritic}/gu, '')
    .toLowerCase()
    .replace(/œ/g, 'oe')
    .replace(/æ/g, 'ae')
    .trim()
}
