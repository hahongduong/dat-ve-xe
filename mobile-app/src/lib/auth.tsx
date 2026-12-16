import AsyncStorage from '@react-native-async-storage/async-storage';
import React, { createContext, useContext, useEffect, useState } from 'react';
import { api, setToken, type DriverRegister, type Portal } from './api';
import { loadApiUrl } from './config';
import { resetRealtime } from './realtime';
import type { User } from './types';

type AuthState = {
  ready: boolean;
  user: User | null;
  login: (login: string, password: string, portal: Portal) => Promise<User>;
  register: (r: { email: string; password: string; fullName: string; phone: string }) => Promise<User>;
  registerDriver: (r: DriverRegister) => Promise<User>;
  refresh: () => Promise<void>;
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
        setToken((JSON.parse(raw) as { token: string }).token);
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
    return u;
  };

  const value: AuthState = {
    ready,
    user,
    login: async (l, p, portal) => { const r = await api.login(l, p, portal); return accept(r.accessToken, r.user); },
    register: async (req) => { const r = await api.register(req); return accept(r.accessToken, r.user); },
    registerDriver: async (req) => { const r = await api.registerDriver(req); return accept(r.accessToken, r.user); },
    refresh: async () => { try { setUser(await api.me()); } catch { /* giu phien */ } },
    logout: async () => { setToken(null); await AsyncStorage.removeItem(KEY); resetRealtime(); setUser(null); },
  };
  return <Ctx.Provider value={value}>{children}</Ctx.Provider>;
}

export const useAuth = () => useContext(Ctx);

/** Moi vai tro 1 khu rieng: khach hang "/", tai xe "/driver", quan tri "/admin". */
export const HOME: Record<string, '/' | '/driver' | '/admin'> = { CUSTOMER: '/', DRIVER: '/driver', ADMIN: '/admin' };
