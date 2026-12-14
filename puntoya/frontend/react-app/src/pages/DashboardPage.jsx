import { Link } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import PageHeader from '../components/PageHeader';
import RoleBadge from '../components/RoleBadge';

const LINKS = [
  { to: '/usuarios', label: 'Usuarios y tiendas', desc: 'Alta/edición de usuarios y tiendas', roles: ['ADMIN'] },
  { to: '/productos', label: 'Productos', desc: 'Catálogo y existencias', roles: ['ADMIN', 'BODEGA'] },
  { to: '/ventas', label: 'Ventas', desc: 'Registrar y consultar ventas', roles: ['ADMIN', 'TIENDA', 'VENTAS'] },
  { to: '/estado', label: 'Estado', desc: 'Eventos y tracking de ventas', roles: ['ADMIN', 'TIENDA', 'BODEGA', 'VENTAS'] },
];

export default function DashboardPage() {
  const { role, username } = useAuth();
  const links = LINKS.filter((l) => l.roles.includes(role));

  return (
    <>
      <PageHeader
        title="Dashboard"
        subtitle={`Bienvenido, ${username || 'usuario'}`}
        actions={<RoleBadge role={role} />}
      />
      <div className="card-grid">
        <div className="card stat">
          <span className="stat-label">Sesión activa</span>
          <strong>{username || '-'}</strong>
          <small>Autenticado con JWT local</small>
        </div>
        <div className="card stat">
          <span className="stat-label">Rol</span>
          <strong>{role}</strong>
          <small>Permisos aplicados en la navegación</small>
        </div>
        <div className="card stat">
          <span className="stat-label">Módulos disponibles</span>
          <strong>{links.length}</strong>
          <small>Accesos habilitados para tu rol</small>
        </div>
      </div>

      <h2 className="section-title">Accesos rápidos</h2>
      <div className="card-grid">
        {links.map((link) => (
          <Link key={link.to} to={link.to} className="card link-card">
            <strong>{link.label}</strong>
            <span>{link.desc}</span>
            <span className="link-arrow">→</span>
          </Link>
        ))}
      </div>
    </>
  );
}
