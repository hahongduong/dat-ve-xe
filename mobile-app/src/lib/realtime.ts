import { Client } from '@stomp/stompjs';
import { useEffect, useRef } from 'react';
import { getWsUrl } from './config';
import { getToken } from './api';

/**
 * 1 ket noi STOMP dung chung cho ca app (realtime-service qua gateway /ws).
 * - JWT gui trong header CONNECT (server kiem tra o StompAuthInterceptor)
 * - Tu ket noi lai sau 3s; moi lan ket noi lai dang ky lai TAT CA destination dang mo
 */
type Listener = { destination: string; handle: (body: unknown) => void; sub?: { unsubscribe: () => void } };

let client: Client | null = null;
let clientToken: string | null | undefined;
const listeners = new Set<Listener>();

function subscribe(l: Listener) {
  if (!client?.connected) return;
  l.sub = client.subscribe(l.destination, (m) => {
    try { l.handle(JSON.parse(m.body)); } catch { /* bo qua frame hong */ }
  });
}

function ensureClient() {
  const token = getToken();
  if (client && clientToken === token) return;
  client?.deactivate();
  clientToken = token;
  client = new Client({
    brokerURL: getWsUrl(),
    connectHeaders: token ? { Authorization: `Bearer ${token}` } : {},
    reconnectDelay: 3000,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
    // React Native: can 2 co nay de STOMP chay tren WebSocket cua RN
    forceBinaryWSFrames: true,
    appendMissingNULLonIncoming: true,
    onConnect: () => listeners.forEach(subscribe),
  });
  client.activate();
}

/** Dang nhap / dang xuat: dong ket noi cu, ket noi lai voi token moi o lan dang ky ke tiep. */
export function resetRealtime() {
  client?.deactivate();
  client = null;
  clientToken = undefined;
  if (listeners.size) ensureClient();
}

/** Dang ky 1 destination; tu huy khi unmount. Callback luon la ban moi nhat. */
export function useStomp<T>(destination: string | null, onMessage: (body: T) => void) {
  const cb = useRef(onMessage);
  cb.current = onMessage;
  useEffect(() => {
    if (!destination) return;
    const l: Listener = { destination, handle: (b) => cb.current(b as T) };
    listeners.add(l);
    ensureClient();
    subscribe(l);
    return () => {
      listeners.delete(l);
      try { l.sub?.unsubscribe(); } catch { /* mat ket noi */ }
    };
  }, [destination]);
}
