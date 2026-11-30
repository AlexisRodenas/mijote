export function Loading({ label = 'Chargement…' }: { label?: string }) {
  return <p className="loading" role="status">{label}</p>
}

export function ErrorBox({ error, onRetry }: { error: Error; onRetry?: () => void }) {
  return (
    <div className="alert alert-danger" role="alert">
      <span>{error.message}</span>
      {onRetry && (
        <button type="button" className="btn btn-secondary btn-small" onClick={onRetry}>Réessayer</button>
      )}
    </div>
  )
}
