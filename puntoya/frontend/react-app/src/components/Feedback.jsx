export function Loading({ message = 'Cargando...' }) {
  return <div className="message message-info">{message}</div>;
}

export function Empty({ message = 'No hay datos para mostrar.' }) {
  return <div className="message message-muted">{message}</div>;
}

export function ErrorMessage({ message, onRetry }) {
  if (!message) return null;
  return (
    <div className="message message-error">
      <span>{message}</span>
      {onRetry && (
        <button type="button" className="btn btn-small" onClick={onRetry}>
          Reintentar
        </button>
      )}
    </div>
  );
}
