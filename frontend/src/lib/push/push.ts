import { api } from '../apiClient';

/**
 * Web push via Firebase Cloud Messaging (ARCHITECTURE §5.5, API.md §8.12).
 * Permission is only requested after a user action (Settings or onboarding), never on page load.
 * Firebase values are public identifiers (API.md §13.2).
 */
const config = {
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY as string | undefined,
  projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID as string | undefined,
  messagingSenderId: import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID as string | undefined,
  appId: import.meta.env.VITE_FIREBASE_APP_ID as string | undefined,
};
const vapidKey = import.meta.env.VITE_FIREBASE_VAPID_KEY as string | undefined;

let currentToken: string | null = null;

export type PushPermission = 'granted' | 'denied' | 'default' | 'unsupported';

export function pushSupported(): boolean {
  return typeof window !== 'undefined' && 'Notification' in window && 'serviceWorker' in navigator && Boolean(config.apiKey && config.projectId && vapidKey);
}

export function pushPermission(): PushPermission {
  if (typeof window === 'undefined' || !('Notification' in window)) return 'unsupported';
  return Notification.permission;
}

/** Loads Firebase only when push is used, and returns its messaging object with this browser's service worker. */
async function loadMessaging() {
  const [{ initializeApp, getApps }, sdk] = await Promise.all([import('firebase/app'), import('firebase/messaging')]);
  const app = getApps()[0] ?? initializeApp(config);
  return { sdk, messaging: sdk.getMessaging(app) };
}

async function fetchToken(): Promise<string | null> {
  const { sdk, messaging } = await loadMessaging();
  const params = new URLSearchParams(Object.entries(config).filter((e): e is [string, string] => Boolean(e[1])));
  const serviceWorkerRegistration = await navigator.serviceWorker.register(`/firebase-messaging-sw.js?${params.toString()}`);
  return (await sdk.getToken(messaging, { vapidKey, serviceWorkerRegistration })) || null;
}

/** Asks for permission, gets an FCM token and registers it. Returns the resulting permission. */
export async function enablePush(): Promise<PushPermission> {
  if (!pushSupported()) return 'unsupported';
  const permission = await Notification.requestPermission();
  if (permission !== 'granted') return permission;
  const token = await fetchToken();
  if (token) {
    currentToken = token;
    await api.post('/push-subscriptions', { fcmToken: token, userAgent: navigator.userAgent.slice(0, 200) });
  }
  return permission;
}

/**
 * Stops push on this browser (on logout), so the next person here doesn't get this user's alerts. After a page
 * reload the token is no longer in memory, so Firebase is asked for it again. It goes in the body, never the URL.
 */
export async function disablePush(): Promise<void> {
  if (!currentToken) {
    if (!pushSupported() || pushPermission() !== 'granted') return;
    if (!(await hasPushWorker())) return;
    currentToken = await fetchToken();
    if (!currentToken) return;
  }
  try {
    await api.post('/push-subscriptions/unregister', { fcmToken: currentToken });
  } finally {
    currentToken = null;
  }
}

async function hasPushWorker(): Promise<boolean> {
  const registrations = await navigator.serviceWorker.getRegistrations();
  return registrations.some((r) => r.active?.scriptURL.includes('/firebase-messaging-sw.js'));
}

/** Calls back when a push arrives while the app is on screen. Does nothing unless push is already on here. */
export function onForegroundPush(callback: () => void): () => void {
  if (!pushSupported() || pushPermission() !== 'granted') return () => undefined;
  let stopped = false;
  let unsubscribe: (() => void) | undefined;
  loadMessaging()
    .then(({ sdk, messaging }) => {
      if (!stopped) unsubscribe = sdk.onMessage(messaging, callback);
    })
    .catch(() => undefined); // The bell still refreshes every minute.
  return () => {
    stopped = true;
    unsubscribe?.();
  };
}
