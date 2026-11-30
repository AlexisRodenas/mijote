import { useCallback, useEffect, useState } from 'react'

interface Settled<T> {
  /** Which request this result answers. */
  request: string
  data: T | undefined
  error: Error | undefined
}

/**
 * Runs `load` when the component mounts and whenever `key` changes.
 * While a new request runs, the previous data stays on screen (`loading` is true).
 * `setData` replaces the result after a mutation; `reload` runs `load` again.
 */
export function useAsync<T>(load: () => Promise<T>, key: string = '') {
  const [version, setVersion] = useState(0)
  const request = `${key}#${version}`
  const [settled, setSettled] = useState<Settled<T>>({ request: '', data: undefined, error: undefined })

  useEffect(() => {
    let active = true
    load().then(
      data => active && setSettled({ request, data, error: undefined }),
      error => active && setSettled(previous => ({ request, data: previous.data, error })),
    )
    return () => {
      active = false
    }
    // `load` is a new function at each render: `request` says when the call really changes.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [request])

  const loading = settled.request !== request
  const reload = useCallback(() => setVersion(v => v + 1), [])
  const setData = useCallback((data: T) => setSettled({ request, data, error: undefined }), [request])

  return { data: settled.data, error: loading ? undefined : settled.error, loading, reload, setData }
}
