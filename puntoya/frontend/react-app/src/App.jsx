import { Navigate, Route, Routes } from 'react-router-dom';
import ProtectedRoute from './components/ProtectedRoute';
import LoginPage from './pages/LoginPage';
import DashboardPage from './pages/DashboardPage';
import UsuariosPage from './pages/UsuariosPage';
import ProductosPage from './pages/ProductosPage';
import VentasPage from './pages/VentasPage';
import EstadoPage from './pages/EstadoPage';

const ROLES = {
  all: ['ADMIN', 'TIENDA', 'BODEGA', 'VENTAS'],
  admin: ['ADMIN'],
  products: ['ADMIN', 'BODEGA'],
  sales: ['ADMIN', 'TIENDA', 'VENTAS'],
};

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Navigate to="/dashboard" replace />} />
      <Route path="/login" element={<LoginPage />} />

      <Route element={<ProtectedRoute allow={ROLES.all} />}>
        <Route path="/dashboard" element={<DashboardPage />} />
      </Route>
      <Route element={<ProtectedRoute allow={ROLES.admin} />}>
        <Route path="/usuarios" element={<UsuariosPage />} />
      </Route>
      <Route element={<ProtectedRoute allow={ROLES.products} />}>
        <Route path="/productos" element={<ProductosPage />} />
      </Route>
      <Route element={<ProtectedRoute allow={ROLES.sales} />}>
        <Route path="/ventas" element={<VentasPage />} />
      </Route>
      <Route element={<ProtectedRoute allow={ROLES.all} />}>
        <Route path="/estado" element={<EstadoPage />} />
      </Route>

      <Route path="*" element={<Navigate to="/dashboard" replace />} />
    </Routes>
  );
}
