import { Client, type IMessage } from '@stomp/stompjs';
import { createContext, useContext, useEffect, useRef, useState, type ReactNode } from 'react';
import type { LiveEvent } from '../api/types';

export type LiveTopic = 'vehicles' | 'maintenance' | 'notifications';
type Listener = (topic: LiveTopic, event: LiveEvent) => void;

interface LiveState {
  connected: boolean;
  subscribe: (listener: Listener) => () => void;
}

const LiveContext = createContext<LiveState | null>(null);

function brokerUrl(): string {
  const explicit = import.meta.env.VITE_WS_URL as string | undefined;
  if (explicit) return explicit;
  const api = import.meta.env.VITE_API_URL as string | undefined;
  if (api) return `${api.replace(/^http/, 'ws').replace(/\/$/, '')}/ws`;
  const proto = window.location.protocol === 'https:' ? 'wss' : 'ws';
  return `${proto}://${window.location.host}/ws`;
}

/** STOMP-подключение к /ws: одно на всё приложение, страницы подписываются через useLive. */
export function LiveProvider({ enabled, children }: { enabled: boolean; children: ReactNode }) {
  const [connected, setConnected] = useState(false);
  const listeners = useRef(new Set<Listener>());

  useEffect(() => {
    if (!enabled) return;
    const client = new Client({
      brokerURL: brokerUrl(),
      reconnectDelay: 4000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
    });
    const handle = (topic: LiveTopic) => (msg: IMessage) => {
      try {
        const event = JSON.parse(msg.body) as LiveEvent;
        listeners.current.forEach((l) => l(topic, event));
      } catch {
        /* игнорируем некорректные сообщения */
      }
    };
    client.onConnect = () => {
      setConnected(true);
      (['vehicles', 'maintenance', 'notifications'] as LiveTopic[]).forEach((t) =>
        client.subscribe(`/topic/${t}`, handle(t)),
      );
    };
    client.onWebSocketClose = () => setConnected(false);
    client.onStompError = () => setConnected(false);
    client.activate();
    return () => {
      setConnected(false);
      void client.deactivate();
    };
  }, [enabled]);

  const value: LiveState = {
    connected,
    subscribe: (listener) => {
      listeners.current.add(listener);
      return () => listeners.current.delete(listener);
    },
  };
  return <LiveContext.Provider value={value}>{children}</LiveContext.Provider>;
}

export function useLiveStatus(): boolean {
  return useContext(LiveContext)?.connected ?? false;
}

/** Подписка на live-события. Колбэк вызывается с последней версией (без переподписки). */
export function useLive(listener: Listener) {
  const ctx = useContext(LiveContext);
  const ref = useRef(listener);
  ref.current = listener;
  useEffect(() => ctx?.subscribe((t, e) => ref.current(t, e)), [ctx]);
}
