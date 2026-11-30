import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes, type InitialEntry } from 'react-router'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { ApiError } from '../api/client'
import { api } from '../api/endpoints'
import { AuthProvider } from '../auth/AuthProvider'
import { RequireAuth } from '../components/RequireAuth'
import { AuthPage } from './AuthPage'

vi.mock('../api/endpoints', () => ({
  api: { login: vi.fn(), me: vi.fn() },
}))

function renderAt(entry: InitialEntry) {
  render(
    <MemoryRouter initialEntries={[entry]}>
      <AuthProvider>
        <Routes>
          <Route path="/connexion" element={<AuthPage mode="login" />} />
          <Route element={<RequireAuth />}>
            <Route path="/courses" element={<p>Page des courses</p>} />
            <Route path="/semaine" element={<p>Page de la semaine</p>} />
          </Route>
        </Routes>
      </AuthProvider>
    </MemoryRouter>,
  )
}

async function fillAndSubmit() {
  const user = userEvent.setup()
  await user.type(screen.getByLabelText('E-mail'), 'alex@example.com')
  await user.type(screen.getByLabelText('Mot de passe'), 'secret-password')
  await user.click(screen.getByRole('button', { name: 'Se connecter' }))
}

describe('signing in', () => {
  beforeEach(() => {
    vi.mocked(api.login).mockReset()
  })

  it('sends a visitor to the login page, then back to the page they wanted', async () => {
    vi.mocked(api.login).mockResolvedValue({ token: 'jwt-token', user: { id: 1, email: 'alex@example.com', displayName: 'Alex' } })
    renderAt('/courses')

    expect(await screen.findByRole('heading', { name: 'Connexion' })).toBeInTheDocument()
    await fillAndSubmit()

    expect(await screen.findByText('Page des courses')).toBeInTheDocument()
    expect(api.login).toHaveBeenCalledWith('alex@example.com', 'secret-password')
    expect(localStorage.getItem('mijote.token')).toBe('jwt-token')
  })

  it('shows the error in French and stays on the page', async () => {
    vi.mocked(api.login).mockRejectedValue(new ApiError(401, 'E-mail ou mot de passe incorrect.'))
    renderAt('/connexion')

    await fillAndSubmit()

    expect(await screen.findByRole('alert')).toHaveTextContent('E-mail ou mot de passe incorrect.')
    expect(screen.getByRole('button', { name: 'Se connecter' })).toBeEnabled()
    expect(localStorage.getItem('mijote.token')).toBeNull()
  })
})
