import { useCallback, useEffect, useState } from 'react';
import { api } from '../api';
import PageHeader from '../components/PageHeader';
import { Empty, ErrorMessage, Loading } from '../components/Feedback';

const EMPTY_ITEM = { productoId: '', cantidad: 1 };

function asArray(data) {
  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.content)) return data.content;
  if (Array.isArray(data?.data)) return data.data;
  return [];
}

function money(value) {
  const number = Number(value);
  return Number.isFinite(number) ? `$${number.toFixed(2)}` : value;
}

export default function VentasPage() {
  const [ventas, setVentas] = useState([]);
  const [productos, setProductos] = useState([]);
  const [tiendas, setTiendas] = useState([]);
  const [form, setForm] = useState({ cliente: '', tiendaId: '', items: [EMPTY_ITEM] });
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [ventasData, productosData, tiendasData] = await Promise.allSettled([
        api.get('/api/ventas'),
        api.get('/api/productos'),
        api.get('/api/tiendas'),
      ]);
      if (ventasData.status === 'fulfilled') setVentas(asArray(ventasData.value));
      else setError(ventasData.reason?.message || 'No se pudieron cargar las ventas.');
      if (productosData.status === 'fulfilled') setProductos(asArray(productosData.value));
      if (tiendasData.status === 'fulfilled') setTiendas(asArray(tiendasData.value));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { load(); }, [load]);

  const setItem = (index, patch) => {
    setForm((prev) => ({
      ...prev,
      items: prev.items.map((item, i) => (i === index ? { ...item, ...patch } : item)),
    }));
  };

  const addItem = () => setForm((prev) => ({ ...prev, items: [...prev.items, { ...EMPTY_ITEM }] }));

  const removeItem = (index) => {
    setForm((prev) => ({ ...prev, items: prev.items.filter((_, i) => i !== index) }));
  };

  const save = async (event) => {
    event.preventDefault();
    setError('');
    setSaving(true);
    try {
      const items = form.items
        .filter((item) => item.productoId)
        .map((item) => {
          const producto = productos.find((p) => String(p.id) === String(item.productoId));
          const cantidad = Number(item.cantidad) || 1;
          const precio = Number(producto?.precio || 0);
          return { productoId: Number(item.productoId), cantidad, monto: precio * cantidad };
        });
      if (items.length === 0) throw new Error('Debe seleccionar al menos un producto.');
      const body = {
        cliente: form.cliente,
        tiendaId: Number(form.tiendaId),
        productoId: items[0].productoId,
        cantidad: items.reduce((sum, i) => sum + i.cantidad, 0),
        monto: items.reduce((sum, i) => sum + i.monto, 0),
        cancelada: false,
      };
      await api.post('/api/ventas', body);
      setForm({ cliente: '', tiendaId: '', items: [{ ...EMPTY_ITEM }] });
      await load();
    } catch (err) {
      setError(err.message || 'No se pudo registrar la venta.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <>
      <PageHeader title="Ventas" subtitle="Registro y consulta de ventas" />
      <ErrorMessage message={error} onRetry={load} />

      <section className="card form-section">
        <h2>Nueva venta</h2>
        <form onSubmit={save}>
          <div className="form-grid form-grid-3">
            <input
              placeholder="Cliente"
              value={form.cliente}
              onChange={(e) => setForm({ ...form, cliente: e.target.value })}
              required
            />
            <select
              value={form.tiendaId}
              onChange={(e) => setForm({ ...form, tiendaId: e.target.value })}
              required
            >
              <option value="">Seleccionar tienda</option>
              {tiendas.map((t) => (
                <option key={t.id} value={t.id}>{t.nombre || t.id}</option>
              ))}
            </select>
          </div>

          <h3>Items</h3>
          {form.items.map((item, index) => (
            <div className="item-row" key={index}>
              <select
                value={item.productoId}
                onChange={(e) => setItem(index, { productoId: e.target.value })}
                required
              >
                <option value="">Seleccionar producto</option>
                {productos.map((p) => (
                  <option key={p.id} value={p.id}>{p.nombre || p.id}</option>
                ))}
              </select>
              <input
                type="number"
                min="1"
                value={item.cantidad}
                onChange={(e) => setItem(index, { cantidad: e.target.value })}
                aria-label="Cantidad"
              />
              <button
                className="btn btn-small btn-danger"
                type="button"
                onClick={() => removeItem(index)}
                disabled={form.items.length === 1}
              >
                Quitar
              </button>
            </div>
          ))}
          <div className="form-actions">
            <button className="btn btn-ghost" type="button" onClick={addItem}>+ Agregar item</button>
            <button className="btn btn-primary" type="submit" disabled={saving}>
              {saving ? 'Guardando...' : 'Registrar venta'}
            </button>
          </div>
        </form>
      </section>

      <section className="card">
        <h2>Ventas registradas</h2>
        {loading ? (
          <Loading />
        ) : ventas.length === 0 ? (
          <Empty message="No hay ventas registradas." />
        ) : (
          <table className="table">
            <thead>
              <tr><th>ID</th><th>Producto</th><th>Tienda</th><th>Cantidad</th><th>Monto</th><th>Estado</th></tr>
            </thead>
            <tbody>
              {ventas.map((v) => (
                <tr key={v.id}>
                  <td>{v.id}</td>
                  <td>{v.cliente || '-'}</td>
                  <td>{v.tienda?.nombre || v.tiendaNombre || v.tiendaId || '-'}</td>
                  <td>
                    {(v.items || v.detalles || []).length}
                    {(v.items || v.detalles || []).map((i, idx) => (
                      <div key={idx} className="cell-sub">
                        {i.producto?.nombre || i.productoNombre || i.productoId || 'Producto'} × {i.cantidad}
                      </div>
                    ))}
                  </td>
                  <td>{money(v.total ?? 0)}</td>
                  <td>{v.estado || v.status || '-'}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>
    </>
  );
}
