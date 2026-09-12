import { createContext, useCallback, useEffect, useState } from 'react';
import client from '../api/client';

export const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [token, setToken] = useState(() => localStorage.getItem('token'));
  const [username, setUsername] = useState(() => localStorage.getItem('username'));
  const [userId, setUserId] = useState(() => {
    const stored = localStorage.getItem('userId');
    return stored ? Number(stored) : null;
  });

  useEffect(() => {
    if (token) localStorage.setItem('token', token);
    else localStorage.removeItem('token');
  }, [token]);

  useEffect(() => {
    if (username) localStorage.setItem('username', username);
    else localStorage.removeItem('username');
  }, [username]);

  useEffect(() => {
    if (userId != null) localStorage.setItem('userId', String(userId));
    else localStorage.removeItem('userId');
  }, [userId]);

  const login = useCallback(async (usernameInput, password) => {
    const { data } = await client.post('/auth/login', {
      username: usernameInput,
      password,
    });
    setToken(data.token);
    setUsername(data.username);
    setUserId(data.userId);
    return data;
  }, []);

  const register = useCallback(async (usernameInput, email, password) => {
    const { data } = await client.post('/auth/register', {
      username: usernameInput,
      email,
      password,
    });
    setToken(data.token);
    setUsername(data.username);
    setUserId(data.userId);
    return data;
  }, []);

  const logout = useCallback(() => {
    setToken(null);
    setUsername(null);
    setUserId(null);
  }, []);

  const value = {
    token,
    username,
    userId,
    isAuthenticated: !!token,
    login,
    register,
    logout,
  };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
