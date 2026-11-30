import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import type { Aisle, Ingredient } from '../api/types'
import { IngredientPicker } from './IngredientPicker'

function ingredient(id: number, name: string, aisle: Aisle): Ingredient {
  return { id, name, aisle, category: 'OTHER', baseUnit: 'G', units: ['G', 'KG'], staple: false, allergens: [] }
}

const catalogue = [
  ingredient(1, 'crème fraîche', 'DAIRY'),
  ingredient(2, 'poireau', 'PRODUCE'),
  ingredient(3, 'compote de pommes', 'GROCERY'),
  ingredient(4, 'pomme de terre', 'PRODUCE'),
]

describe('IngredientPicker', () => {
  it('finds an ingredient typed without accents and picks it with Enter', async () => {
    const onChange = vi.fn()
    const user = userEvent.setup()
    render(<IngredientPicker label="Ingrédient" ingredients={catalogue} value={null} onChange={onChange} />)

    await user.type(screen.getByRole('combobox', { name: 'Ingrédient' }), 'creme')
    expect(screen.getByRole('option', { name: /crème fraîche/ })).toBeInTheDocument()
    await user.keyboard('{Enter}')

    expect(onChange).toHaveBeenCalledWith(catalogue[0])
    expect(screen.getByRole('combobox')).toHaveValue('crème fraîche')
    expect(screen.queryByRole('listbox')).not.toBeInTheDocument()
  })

  it('lists the names that start with the text first', async () => {
    const user = userEvent.setup()
    render(<IngredientPicker label="Ingrédient" ingredients={catalogue} value={null} onChange={() => {}} />)

    await user.type(screen.getByRole('combobox'), 'pomm')

    const names = screen.getAllByRole('option').map(option => option.firstChild?.textContent)
    expect(names).toEqual(['pomme de terre', 'compote de pommes'])
  })

  it('leaves out the ingredients already chosen', async () => {
    const user = userEvent.setup()
    render(<IngredientPicker label="Ingrédient" ingredients={catalogue} value={null} excludeIds={[2]} onChange={() => {}} />)

    await user.type(screen.getByRole('combobox'), 'poir')

    expect(screen.queryByRole('option')).not.toBeInTheDocument()
    expect(screen.getByText('Aucun ingrédient ne correspond.')).toBeInTheDocument()
  })

  it('picks with the mouse', async () => {
    const onChange = vi.fn()
    const user = userEvent.setup()
    render(<IngredientPicker label="Ingrédient" ingredients={catalogue} value={null} onChange={onChange} />)

    await user.type(screen.getByRole('combobox'), 'poi')
    await user.click(screen.getByRole('option', { name: /poireau/ }))

    expect(onChange).toHaveBeenCalledWith(catalogue[1])
  })
})
