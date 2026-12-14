import { useCallback, useEffect, useState } from 'react';
import { api } from '../api';
import PageHeader from '../components/PageHeader';
import { Empty, ErrorMessage, Loading } from '../components/Feedback';

const EMPTY_USER = { username: '', password: '', role: 'TIENDA', tiendaId: '' };
const EMPTY_STORE = { nombre: '', direccion: '', codigo: '' };

function asArray(data) {
  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.content)) return data.content;
  if (Array.isArray(data?.data)) return data.data;
  return [];
}

export default function UsuariosPage() {
  const [usuarios, setUsuarios] = useState([]);
  const [tiendas, setTiendas] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [userForm, setUserForm] = useState(EMPTY_USER);
  const [storeForm, setStoreForm] = useState(EMPTY_STORE);
  const [editingUser, setEditingUser] = useState(null);
  const [savingUser, setSavingUser] = useState(false);
  const [savingStore, setSavingStore] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [usersData, storesData] = await Promise.all([
        api.get('/api/usuarios'),
        api.get('/api/tiendas'),
      ]);
      setUsuarios(asArray(usersData));
      setTiendas(asArray(storesData));
    } catch (err) {
      setError(err.message || 'No se pudieron cargar usuarios/tiendas.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const saveUser = async (event) => {
    event.preventDefault();
    setSavingUser(true);
    setError('');
    try {
      const body = { ...userForm };
      if (editingUser && !body.password) delete body.password;
      if (editingUser) await api.put(`/api/usuarios/${editingUser.id}`, body);
      else await api.post('/api/usuarios', body);
      setUserForm(EMPTY_USER);
      setEditingUser(null);
      await load();
    } catch (err) {
      setError(err.message || 'No se pudo guardar el usuario.');
    } finally {
      setSavingUser(false);
    }
  };

  const editUser = (user) => {
    setEditingUser(user);
    setUserForm({
      username: user.username || '',
      password: '',
      role: user.role || user.rol || 'TIENDA',
      tiendaId: user.tiendaId ?? user.tienda?.id ?? '',
    });
  };

  const deleteUser = async (user) => {
    if (!window.confirm(`¿Eliminar usuario ${user.username || user.id}?`)) return;
    try {
      await api.del(`/api/usuarios/${user.id}`);
      await load();
    } catch (err) {
      setError(err.message || 'No se pudo eliminar el usuario.');
    }
  };

  const saveStore = async (event) => {
    event.preventDefault();
    setSavingStore(true);
    setError('');
    try {
      await api.post('/api/tiendas', storeForm);
      setStoreForm(EMPTY_STORE);
      await load();
    } catch (err) {
      setError(err.message || 'No se pudo crear la tienda.');
    } finally {
      setSavingStore(false);
    }
  };

  return (
    <>
      <PageHeader title="Usuarios y tiendas" subtitle="Administración de accesos y puntos de venta" />
      <ErrorMessage message={error} onRetry={load} />
      {loading ? (
        <Loading />
      ) : (
        <div className="two-columns">
          <section className="card">
            <h2>Usuarios</h2>
            <form onSubmit={saveUser} className="form-grid">
              <input
                placeholder="Usuario"
                value={userForm.username}
                onChange={(e) => setUserForm({ ...userForm, username: e.target.value })}
                required={!editingUser}
              />
              <input
                type="password"
                placeholder={editingUser ? 'Nueva contraseña (opcional)' : 'Contraseña'}
                value={userForm.password}
                onChange={(e) => setUserForm({ ...userForm, password: e.target.value })}
                required={!editingUser}
              />
              <select
                value={userForm.role}
                onChange={(e) => setUserForm({ ...userForm, role: e.target.value })}
              >
                {['ADMIN', 'TIENDA', 'BODEGA', 'VENTAS'].map((r) => (
                  <option key={r} value={r}>{r}</option>
                ))}
              </select>
              <select
                value={userForm.tiendaId}
                onChange={(e) => setUserForm({ ...userForm, tiendaId: e.target.value })}
              >
                <option value="">Sin tienda</option>
                {tiendas.map((t) => (
                  <option key={t.id} value={t.id}>{t.nombre || t.id}</option>
                ))}
              </select>
              <div className="form-actions">
                <button className="btn btn-primary" type="submit" disabled={savingUser}>
                  {editingUser ? 'Actualizar' : 'Crear usuario'}
                </button>
                {editingUser && (
                  <button
                    className="btn btn-ghost"
                    type="button"
                    onClick={() => { setEditingUser(null); setUserForm(EMPTY_USER); }}
                  >
                    Cancelar
                  </button>
                )}
              </div>
            </form>

            {usuarios.length === 0 ? (
              <Empty message="No hay usuarios registrados." />
            ) : (
              <table className="table">
                <thead>
                  <tr><th>Usuario</th><th>Rol</th><th>Tienda</th><th></th></tr>
                </thead>
                <tbody>
                  {usuarios.map((u) => (
                    <tr key={u.id}>
                      <td>{u.username || u.nombre || u.id}</td>
                      <td>{u.role || u.rol || '-'}</td>
                      <td>{u.tienda?.nombre || u.tiendaNombre || u.tiendaId || '-'}</td>
                      <td className="row-actions">
                        <button className="btn btn-small" type="button" onClick={() => editUser(u)}>Editar</button>
                        <button className="btn btn-small btn-danger" type="button" onClick={() => deleteUser(u)}>Eliminar</button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </section>

          <section className="card">
            <h2>Tiendas</h2>
            <form onSubmit={saveStore} className="form-grid">
              <input
                placeholder="Nombre"
                value={storeForm.nombre}
                onChange={(e) => setStoreForm({ ...storeForm, nombre: e.target.value })}
                required
              />
              <input
                placeholder="Código"
                value={storeForm.codigo}
                onChange={(e) => setStoreForm({ ...storeForm, codigo: e.target.value })}
              />
              <input
                placeholder="Dirección"
                value={storeForm.direccion}
                onChange={(e) => setStoreForm({ ...storeForm, direccion: e.target.value })}
              />
              <div className="form-actions">
                <button className="btn btn-primary" type="submit" disabled={savingStore}>
                  Crear tienda
                </button>
              </div>
            </form>

            {tiendas.length === 0 ? (
              <Empty message="No hay tiendas registradas." />
            ) : (
              <table className="table">
                <thead><tr><th>Nombre</th><th>Código</th><th>Dirección</th></tr></thead>
                <tbody>
                  {tiendas.map((t) => (
                    <tr key={t.id}>
                      <td>{t.nombre || t.id}</td>
                      <td>{t.codigo || '-'}</td>
                      <td>{t.direccion || '-'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </section>
        </div>
      )}
    </>
  );
}
