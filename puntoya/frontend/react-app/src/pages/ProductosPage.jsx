import { useCallback, useEffect, useState } from 'react';
import { api } from '../api';
import PageHeader from '../components/PageHeader';
import { Empty, ErrorMessage, Loading } from '../components/Feedback';

const EMPTY_PRODUCT = { nombre: '', sku: '', precio: '', stock: '', descripcion: '' };

function asArray(data) {
  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.content)) return data.content;
  if (Array.isArray(data?.data)) return data.data;
  return [];
}

export default function ProductosPage() {
  const [productos, setProductos] = useState([]);
  const [form, setForm] = useState(EMPTY_PRODUCT);
  const [editing, setEditing] = useState(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      setProductos(asArray(await api.get('/api/productos')));
    } catch (err) {
      setError(err.message || 'No se pudieron cargar los productos.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { load(); }, [load]);

  const save = async (event) => {
    event.preventDefault();
    setSaving(true);
    setError('');
    try {
      const body = {
        ...form,
        precio: form.precio === '' ? 0 : Number(form.precio),
        stock: form.stock === '' ? 0 : Number(form.stock),
      };
      if (editing) await api.put(`/api/productos/${editing.id}`, body);
      else await api.post('/api/productos', body);
      setForm(EMPTY_PRODUCT);
      setEditing(null);
      await load();
    } catch (err) {
      setError(err.message || 'No se pudo guardar el producto.');
    } finally {
      setSaving(false);
    }
  };

  const edit = (producto) => {
    setEditing(producto);
    setForm({
      nombre: producto.nombre || '',
      sku: producto.sku || '',
      precio: producto.precio ?? '',
      stock: producto.stock ?? '',
      descripcion: producto.descripcion || '',
    });
  };

  const remove = async (producto) => {
    if (!window.confirm(`¿Eliminar producto ${producto.nombre || producto.id}?`)) return;
    try {
      await api.del(`/api/productos/${producto.id}`);
      await load();
    } catch (err) {
      setError(err.message || 'No se pudo eliminar el producto.');
    }
  };

  return (
    <>
      <PageHeader title="Productos" subtitle="Catálogo disponible para PuntoYa" />
      <ErrorMessage message={error} onRetry={load} />

      <section className="card form-section">
        <h2>{editing ? 'Editar producto' : 'Nuevo producto'}</h2>
        <form onSubmit={save} className="form-grid form-grid-3">
          <input
            placeholder="Nombre"
            value={form.nombre}
            onChange={(e) => setForm({ ...form, nombre: e.target.value })}
            required
          />
          <input
            placeholder="SKU"
            value={form.sku}
            onChange={(e) => setForm({ ...form, sku: e.target.value })}
          />
          <input
            type="number"
            step="0.01"
            placeholder="Precio"
            value={form.precio}
            onChange={(e) => setForm({ ...form, precio: e.target.value })}
            required
          />
          <input
            type="number"
            placeholder="Stock"
            value={form.stock}
            onChange={(e) => setForm({ ...form, stock: e.target.value })}
          />
          <input
            placeholder="Descripción"
            value={form.descripcion}
            onChange={(e) => setForm({ ...form, descripcion: e.target.value })}
          />
          <div className="form-actions">
            <button className="btn btn-primary" type="submit" disabled={saving}>
              {editing ? 'Actualizar' : 'Crear producto'}
            </button>
            {editing && (
              <button
                className="btn btn-ghost"
                type="button"
                onClick={() => { setEditing(null); setForm(EMPTY_PRODUCT); }}
              >
                Cancelar
              </button>
            )}
          </div>
        </form>
      </section>

      <section className="card">
        <h2>Listado</h2>
        {loading ? (
          <Loading />
        ) : productos.length === 0 ? (
          <Empty message="No hay productos registrados." />
        ) : (
          <table className="table">
            <thead>
              <tr><th>Nombre</th><th>SKU</th><th>Precio</th><th>Stock</th><th></th></tr>
            </thead>
            <tbody>
              {productos.map((p) => (
                <tr key={p.id}>
                  <td>{p.nombre || '-'}</td>
                  <td>{p.sku || '-'}</td>
                  <td>{p.precio ?? '-'}</td>
                  <td>{p.stock ?? '-'}</td>
                  <td className="row-actions">
                    <button className="btn btn-small" type="button" onClick={() => edit(p)}>Editar</button>
                    <button className="btn btn-small btn-danger" type="button" onClick={() => remove(p)}>Eliminar</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>
    </>
  );
}
