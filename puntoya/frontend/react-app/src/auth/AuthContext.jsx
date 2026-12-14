import { createContext, useContext, useEffect, useMemo, useState } from 'react';
import { api } from '../api';

const AuthContext = createContext(null);

const TOKEN_KEY = 'puntoya_token';
const ROLE_KEY = 'puntoya_role';
const USERNAME_KEY = 'puntoya_username';

function normalizeRole(role) {
  if (!role) return '';
  return String(role).toUpperCase().replace(/^ROLE_/, '');
}

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem(TOKEN_KEY) || '');
  const [role, setRole] = useState(() => normalizeRole(localStorage.getItem(ROLE_KEY) || ''));
  const [username, setUsername] = useState(() => localStorage.getItem(USERNAME_KEY) || '');

  useEffect(() => {
    if (token) localStorage.setItem(TOKEN_KEY, token);
    else localStorage.removeItem(TOKEN_KEY);
  }, [token]);

  useEffect(() => {
    if (role) localStorage.setItem(ROLE_KEY, role);
    else localStorage.removeItem(ROLE_KEY);
  }, [role]);

  useEffect(() => {
    if (username) localStorage.setItem(USERNAME_KEY, username);
    else localStorage.removeItem(USERNAME_KEY);
  }, [username]);

  const login = async (loginUsername, password, selectedRole) => {
    const payload = {
      username: loginUsername,
      password,
      // Se envía por conveniencia; el backend/JWT es la fuente de verdad del rol.
      role: normalizeRole(selectedRole),
    };
    const data = await api.post('/api/auth/login', payload);
    const nextToken = data?.token || data?.accessToken || data?.jwt || '';
    const nextRole = normalizeRole(data?.role || data?.rol || selectedRole);
    const nextUsername = data?.username || data?.user?.username || loginUsername;

    if (!nextToken) {
      throw new Error('La respuesta de login no incluyó un token.');
    }

    setToken(nextToken);
    setRole(nextRole);
    setUsername(nextUsername);
    return { token: nextToken, role: nextRole, username: nextUsername };
  };

  const logout = () => {
    setToken('');
    setRole('');
    setUsername('');
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(ROLE_KEY);
    localStorage.removeItem(USERNAME_KEY);
  };

  const value = useMemo(
    () => ({
      token,
      role,
      username,
      isAuthenticated: Boolean(token),
      login,
      logout,
    }),
    [token, role, username]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth debe usarse dentro de AuthProvider');
  return ctx;
}
