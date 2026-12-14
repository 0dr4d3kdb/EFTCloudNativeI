import { Link, NavLink, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import RoleBadge from './RoleBadge';

const ALL_ROUTES = [
  { to: '/dashboard', label: 'Dashboard', roles: ['ADMIN', 'TIENDA', 'BODEGA', 'VENTAS'] },
  { to: '/usuarios', label: 'Usuarios y tiendas', roles: ['ADMIN'] },
  { to: '/productos', label: 'Productos', roles: ['ADMIN', 'BODEGA'] },
  { to: '/ventas', label: 'Ventas', roles: ['ADMIN', 'TIENDA', 'VENTAS'] },
  { to: '/estado', label: 'Estado', roles: ['ADMIN', 'TIENDA', 'BODEGA', 'VENTAS'] },
];

export default function Layout({ children }) {
  const { role, username, logout } = useAuth();
  const navigate = useNavigate();
  const routes = ALL_ROUTES.filter((r) => r.roles.includes(role));

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

  return (
    <div className="app-shell">
      <header className="topbar">
        <Link to="/dashboard" className="brand">
          Punto<span>Ya</span>
        </Link>
        <nav className="nav">
          {routes.map((r) => (
            <NavLink
              key={r.to}
              to={r.to}
              className={({ isActive }) => (isActive ? 'nav-link active' : 'nav-link')}
            >
              {r.label}
            </NavLink>
          ))}
        </nav>
        <div className="user-area">
          <span className="username">{username || 'Usuario'}</span>
          <RoleBadge role={role} />
          <button type="button" className="btn btn-ghost" onClick={handleLogout}>
            Salir
          </button>
        </div>
      </header>
      <main className="content">{children}</main>
    </div>
  );
}
