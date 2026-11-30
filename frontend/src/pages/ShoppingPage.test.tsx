import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { api } from '../api/endpoints'
import type { Plan } from '../api/types'
import { ShoppingPage } from './ShoppingPage'

vi.mock('../api/endpoints', () => ({
  api: { currentPlan: vi.fn(), checkItem: vi.fn() },
}))

function plan(courgetteChecked: boolean): Plan {
  return {
    id: 7,
    weekStart: '2026-12-07',
    preferStock: true,
    meals: [],
    shopping: {
      total: 2,
      checked: courgetteChecked ? 1 : 0,
      aisles: [
        { aisle: 'PRODUCE', items: [{ id: 11, ingredientId: 5, name: 'courgette', quantity: 3, unit: 'PIECE', checked: courgetteChecked }] },
        { aisle: 'DAIRY', items: [{ id: 12, ingredientId: 9, name: 'feta', quantity: 200, unit: 'G', checked: false }] },
      ],
    },
  }
}

function renderPage() {
  render(<MemoryRouter><ShoppingPage /></MemoryRouter>)
}

describe('ShoppingPage', () => {
  beforeEach(() => {
    vi.mocked(api.currentPlan).mockReset()
    vi.mocked(api.checkItem).mockReset()
  })

  it('groups the items by aisle with their quantities', async () => {
    vi.mocked(api.currentPlan).mockResolvedValue(plan(false))
    renderPage()

    expect(await screen.findByRole('heading', { name: 'Fruits et légumes' })).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'Crèmerie' })).toBeInTheDocument()
    expect(screen.getByRole('checkbox', { name: /feta.*200 g/ })).not.toBeChecked()
    expect(screen.getByText('0 / 2')).toBeInTheDocument()
  })

  it('ticks an item through the API and shows the new count', async () => {
    vi.mocked(api.currentPlan).mockResolvedValue(plan(false))
    vi.mocked(api.checkItem).mockResolvedValue(plan(true))
    const user = userEvent.setup()
    renderPage()

    await user.click(await screen.findByRole('checkbox', { name: /courgette/ }))

    expect(api.checkItem).toHaveBeenCalledWith(7, 11, true)
    expect(await screen.findByText('1 / 2')).toBeInTheDocument()
    expect(screen.getByRole('checkbox', { name: /courgette/ })).toBeChecked()
  })

  it('invites to plan the week when there is no plan yet', async () => {
    vi.mocked(api.currentPlan).mockResolvedValue(null)
    renderPage()

    expect(await screen.findByRole('link', { name: 'Préparer ma semaine' })).toHaveAttribute('href', '/semaine')
  })
})
