import { useCallback, useEffect, useState } from 'react';
import { api } from '../api';
import PageHeader from '../components/PageHeader';
import { Empty, ErrorMessage, Loading } from '../components/Feedback';

function asArray(data) {
  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.content)) return data.content;
  if (Array.isArray(data?.eventos)) return data.eventos;
  if (Array.isArray(data?.data)) return data.data;
  return [];
}

function formatDate(value) {
  if (!value) return '-';
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? String(value) : date.toLocaleString();
}

export default function EstadoPage() {
  const [filter, setFilter] = useState('');
  const [appliedFilter, setAppliedFilter] = useState('');
  const [eventos, setEventos] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const query = appliedFilter ? `?ventaId=${encodeURIComponent(appliedFilter)}` : '';
      setEventos(asArray(await api.get(`/api/estado${query}`)));
    } catch (err) {
      setError(err.message || 'No se pudo cargar el estado.');
    } finally {
      setLoading(false);
    }
  }, [appliedFilter]);

  useEffect(() => { load(); }, [load]);

  return (
    <>
      <PageHeader
        title="Estado de ventas"
        subtitle="Timeline de eventos y tracking de pedidos"
        actions={
          <form
            className="filter-form"
            onSubmit={(e) => { e.preventDefault(); setAppliedFilter(filter.trim()); }}
          >
            <input
              placeholder="Filtrar por ventaId"
              value={filter}
              onChange={(e) => setFilter(e.target.value)}
            />
            <button className="btn btn-primary" type="submit">Filtrar</button>
            {appliedFilter && (
              <button
                className="btn btn-ghost"
                type="button"
                onClick={() => { setFilter(''); setAppliedFilter(''); }}
              >
                Limpiar
              </button>
            )}
          </form>
        }
      />
      <ErrorMessage message={error} onRetry={load} />

      <section className="card">
        {loading ? (
          <Loading />
        ) : eventos.length === 0 ? (
          <Empty message={appliedFilter ? `Sin eventos para la venta ${appliedFilter}.` : 'No hay eventos registrados.'} />
        ) : (
          <ul className="timeline">
            {eventos.map((evento, index) => {
              const id = evento.id ?? `${evento.ventaId || 'evento'}-${index}`;
              return (
                <li className="timeline-item" key={id}>
                  <div className="timeline-dot" />
                  <div className="timeline-body">
                    <div className="timeline-head">
                      <strong>{evento.estado || evento.status || evento.tipo || 'Evento'}</strong>
                      <span className="badge">{evento.ventaId ?? '-'}</span>
                    </div>
                    {evento.descripcion || evento.mensaje || evento.message ? (
                      <p>{evento.descripcion || evento.mensaje || evento.message}</p>
                    ) : null}
                    <small>{formatDate(evento.fecha || evento.timestamp || evento.createdAt)}</small>
                  </div>
                </li>
              );
            })}
          </ul>
        )}
      </section>
    </>
  );
}
