import AsyncStorage from '@react-native-async-storage/async-storage';
import React, { createContext, useContext, useEffect, useState } from 'react';
import { api, setToken } from './api';
import { loadApiUrl } from './config';
import { resetRealtime } from './realtime';
import type { User } from './types';

type AuthState = {
  ready: boolean;
  user: User | null;
  login: (email: string, password: string) => Promise<void>;
  register: (r: { email: string; password: string; fullName: string; phone: string }) => Promise<void>;
  logout: () => Promise<void>;
};

const Ctx = createContext<AuthState>(null as unknown as AuthState);
const KEY = 'datvexe.session';

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [ready, setReady] = useState(false);
  const [user, setUser] = useState<User | null>(null);

  // Khoi dong: nap dia chi may chu + phien dang nhap cu, kiem tra token con han bang /me
  useEffect(() => {
    (async () => {
      await loadApiUrl();
      const raw = await AsyncStorage.getItem(KEY);
      if (raw) {
        const s = JSON.parse(raw) as { token: string };
        setToken(s.token);
        try { setUser(await api.me()); } catch { setToken(null); await AsyncStorage.removeItem(KEY); }
      }
      setReady(true);
    })();
  }, []);

  const accept = async (token: string, u: User) => {
    setToken(token);
    await AsyncStorage.setItem(KEY, JSON.stringify({ token }));
    resetRealtime();
    setUser(u);
  };

  const value: AuthState = {
    ready,
    user,
    login: async (email, password) => { const r = await api.login(email, password); await accept(r.accessToken, r.user); },
    register: async (req) => { const r = await api.register(req); await accept(r.accessToken, r.user); },
    logout: async () => { setToken(null); await AsyncStorage.removeItem(KEY); resetRealtime(); setUser(null); },
  };
  return <Ctx.Provider value={value}>{children}</Ctx.Provider>;
}

export const useAuth = () => useContext(Ctx);

/** Moi vai tro mot giao dien rieng: khach hang "/", nha xe "/operator", tai xe "/driver", quan tri "/admin". */
export type AppArea = 'customer' | 'operator' | 'driver' | 'admin';
export const areaOf = (role: string | undefined): AppArea =>
  role === 'ADMIN' ? 'admin' : role === 'OPERATOR' ? 'operator' : role === 'DRIVER' ? 'driver' : 'customer';
export const HOME: Record<AppArea, '/' | '/operator' | '/driver' | '/admin'> = {
  customer: '/', operator: '/operator', driver: '/driver', admin: '/admin' };
