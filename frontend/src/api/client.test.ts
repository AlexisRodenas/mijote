import { afterEach, describe, expect, it, vi } from 'vitest'
import { ApiError, request, setUnauthorizedHandler, tokenStore } from './client'

function respond(status: number, body?: unknown) {
  const fetchMock = vi.fn().mockResolvedValue(
    new Response(body === undefined ? null : JSON.stringify(body), {
      status,
      headers: { 'Content-Type': 'application/json' },
    }),
  )
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

/** The error a request fails with. */
async function failure(promise: Promise<unknown>): Promise<ApiError> {
  try {
    await promise
  } catch (error) {
    return error as ApiError
  }
  throw new Error('The request should have failed')
}

afterEach(() => {
  vi.unstubAllGlobals()
  setUnauthorizedHandler(null)
})

describe('request', () => {
  it('sends JSON with the stored token', async () => {
    tokenStore.set('abc')
    const fetchMock = respond(200, { id: 1 })

    const result = await request<{ id: number }>('POST', '/api/pantry', { quantity: 2 })

    expect(result).toEqual({ id: 1 })
    const [url, init] = fetchMock.mock.calls[0]
    expect(url).toBe('http://localhost:8080/api/pantry')
    expect(init.method).toBe('POST')
    expect(init.body).toBe('{"quantity":2}')
    expect(init.headers).toMatchObject({ Authorization: 'Bearer abc', 'Content-Type': 'application/json' })
  })

  it('sends no Authorization header without a token', async () => {
    const fetchMock = respond(200, [])
    await request('GET', '/api/recipes')
    expect(fetchMock.mock.calls[0][1].headers).not.toHaveProperty('Authorization')
  })

  it('returns undefined for 204 No Content', async () => {
    respond(204)
    await expect(request('DELETE', '/api/pantry/3')).resolves.toBeUndefined()
  })

  it('translates the problem details the API sends', async () => {
    respond(401, { title: 'Unauthorized', status: 401, detail: 'Wrong email or password' })
    const error = await failure(request('POST', '/api/auth/login', {}))
    expect(error).toBeInstanceOf(ApiError)
    expect(error.status).toBe(401)
    expect(error.message).toBe('E-mail ou mot de passe incorrect.')
  })

  it('falls back to a message by status for other details', async () => {
    respond(409, { detail: 'Something else' })
    await expect(request('PUT', '/api/x', {})).rejects.toThrow('Cette action entre en conflit avec des données existantes.')
  })

  it('signs out when the API refuses the stored token', async () => {
    tokenStore.set('expired')
    const onUnauthorized = vi.fn()
    setUnauthorizedHandler(onUnauthorized)
    respond(401, { detail: 'Invalid token' })

    await expect(request('GET', '/api/me')).rejects.toBeInstanceOf(ApiError)
    expect(onUnauthorized).toHaveBeenCalledOnce()
  })

  it('explains when the server cannot be reached', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')))
    const error = await failure(request('GET', '/api/recipes'))
    expect(error).toBeInstanceOf(ApiError)
    expect(error.status).toBe(0)
  })
})
