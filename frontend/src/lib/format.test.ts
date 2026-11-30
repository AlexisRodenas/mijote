import { describe, expect, it } from 'vitest'
import {
  capitalize, expiry, formatDay, formatMinutes, formatQuantity, normalize, parseDecimal, scaleQuantity,
} from './format'

describe('scaleQuantity', () => {
  it('keeps the quantity of the recipe as it is', () => {
    expect(scaleQuantity(3, 'PIECE', 1)).toBe(3)
  })

  it('rounds pieces and spoons to halves, never below one half', () => {
    expect(scaleQuantity(3, 'PIECE', 5 / 4)).toBe(4) // 3.75
    expect(scaleQuantity(5, 'TBSP', 5 / 4)).toBe(6.5) // 6.25
    expect(scaleQuantity(1, 'PIECE', 1 / 4)).toBe(0.5)
  })

  it('rounds grams and millilitres to the unit', () => {
    expect(scaleQuantity(250, 'G', 5 / 4)).toBe(313) // 312.5
    expect(scaleQuantity(5, 'ML', 1 / 3)).toBe(1.7)
  })
})

describe('formatDay', () => {
  it('writes the day in French, with "1er" for the first of the month', () => {
    expect(formatDay('2026-12-07')).toBe('lundi 7 décembre')
    expect(formatDay('2026-12-01')).toBe('mardi 1er décembre')
    expect(capitalize(formatDay('2026-12-01'))).toBe('Mardi 1er décembre')
  })
})

describe('formatQuantity', () => {
  it('writes grams and millilitres, switching to kg and l from 1000', () => {
    expect(formatQuantity(250, 'G')).toBe('250 g')
    expect(formatQuantity(1500, 'G')).toBe('1,5 kg')
    expect(formatQuantity(1200, 'ML')).toBe('1,2 l')
  })

  it('writes spoons, pinches and pieces the way a recipe does', () => {
    expect(formatQuantity(2, 'TBSP')).toBe('2 c. à soupe')
    expect(formatQuantity(1, 'PINCH')).toBe('1 pincée')
    expect(formatQuantity(1.5, 'PINCH')).toBe('1,5 pincée')
    expect(formatQuantity(2, 'PINCH')).toBe('2 pincées')
    expect(formatQuantity(3, 'PIECE')).toBe('× 3')
  })

  it('keeps at most two decimals', () => {
    expect(formatQuantity(1.3333, 'PIECE')).toBe('× 1,33')
  })
})

describe('formatMinutes', () => {
  it('uses hours from 60 minutes', () => {
    expect(formatMinutes(25)).toBe('25 min')
    expect(formatMinutes(60)).toBe('1 h')
    expect(formatMinutes(70)).toBe('1 h 10')
    expect(formatMinutes(125)).toBe('2 h 05')
  })
})

describe('expiry', () => {
  const today = new Date(2026, 11, 7) // 7 December 2026, local time

  it('flags what has expired or expires today', () => {
    expect(expiry('2026-12-06', today)).toEqual({ label: 'Périmé', tone: 'danger' })
    expect(expiry('2026-12-07', today)).toEqual({ label: "Périme aujourd'hui", tone: 'danger' })
  })

  it('warns during the four days the planner treats as urgent', () => {
    expect(expiry('2026-12-08', today)).toEqual({ label: 'Périme demain', tone: 'warn' })
    expect(expiry('2026-12-11', today)).toEqual({ label: 'Périme dans 4 jours', tone: 'warn' })
  })

  it('only shows the date when there is time', () => {
    expect(expiry('2026-12-20', today)).toEqual({ label: "Jusqu'au 20 déc.", tone: 'neutral' })
    expect(expiry(null, today)).toBeNull()
  })
})

describe('parseDecimal', () => {
  it('accepts a comma or a dot', () => {
    expect(parseDecimal('1,5')).toBe(1.5)
    expect(parseDecimal(' 2.25 ')).toBe(2.25)
  })

  it('returns NaN for an empty or invalid text', () => {
    expect(parseDecimal('')).toBeNaN()
    expect(parseDecimal('deux')).toBeNaN()
  })
})

describe('normalize', () => {
  it('ignores accents, case and surrounding spaces', () => {
    expect(normalize(' Crème Brûlée ')).toBe('creme brulee')
  })

  it('spells out the œ and æ ligatures, so "oeuf" finds "œuf"', () => {
    expect(normalize('Œuf')).toBe('oeuf')
    expect(normalize('nævus')).toBe('naevus')
  })
})
