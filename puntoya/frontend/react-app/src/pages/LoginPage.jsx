import { useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import RoleBadge from '../components/RoleBadge';
import { ErrorMessage } from '../components/Feedback';

const ROLES = ['ADMIN', 'TIENDA', 'BODEGA', 'VENTAS'];
const DEMO = {
  ADMIN: ['admin', 'admin123'],
  TIENDA: ['tienda', 'tienda123'],
  BODEGA: ['bodega', 'bodega123'],
  VENTAS: ['ventas', 'ventas123'],
};

export default function LoginPage() {
  const { isAuthenticated, login } = useAuth();
  const navigate = useNavigate();
  const [role, setRole] = useState('ADMIN');
  const [username, setUsername] = useState('admin');
  const [password, setPassword] = useState('admin123');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  if (isAuthenticated) return <Navigate to="/dashboard" replace />;

  const selectRole = (nextRole) => {
    setRole(nextRole);
    const [user, pass] = DEMO[nextRole] || ['', ''];
    setUsername(user);
    setPassword(pass);
    setError('');
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError('');
    setSubmitting(true);
    try {
      await login(username, password, role);
      navigate('/dashboard', { replace: true });
    } catch (err) {
      setError(err.message || 'No se pudo iniciar sesión.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="login-page">
      <div className="login-card">
        <h1>Punto<span>Ya</span></h1>
        <p className="page-subtitle">Demo EFT · Acceso por rol</p>

        <form onSubmit={handleSubmit}>
          <label htmlFor="role">Rol</label>
          <div className="role-picker">
            {ROLES.map((r) => (
              <button
                key={r}
                type="button"
                className={`role-option ${role === r ? 'selected' : ''}`}
                onClick={() => selectRole(r)}
              >
                <RoleBadge role={r} />
              </button>
            ))}
          </div>

          <label htmlFor="username">Usuario</label>
          <input
            id="username"
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            autoComplete="username"
            required
          />

          <label htmlFor="password">Contraseña</label>
          <input
            id="password"
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            autoComplete="current-password"
            required
          />

          <ErrorMessage message={error} />
          <button type="submit" className="btn btn-primary" disabled={submitting}>
            {submitting ? 'Ingresando...' : 'Ingresar'}
          </button>
        </form>

        <div className="demo-hint">
          <strong>Credenciales demo</strong>
          <p>admin/admin · tienda/tienda · bodega/bodega · ventas/ventas</p>
          <small>El rol seleccionado define el menú y las rutas permitidas.</small>
        </div>
      </div>
    </div>
  );
}
