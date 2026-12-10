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

/** Asks for permission, gets an FCM token and registers it. Returns the resulting permission. */
export async function enablePush(): Promise<PushPermission> {
  if (!('Notification' in window)) return 'unsupported';
  const permission = await Notification.requestPermission();
  if (permission !== 'granted' || !pushSupported()) return permission;

  const [{ initializeApp, getApps }, { getMessaging, getToken }] = await Promise.all([import('firebase/app'), import('firebase/messaging')]);
  const app = getApps()[0] ?? initializeApp(config);
  const params = new URLSearchParams(Object.entries(config).filter((e): e is [string, string] => Boolean(e[1])));
  const registration = await navigator.serviceWorker.register(`/firebase-messaging-sw.js?${params.toString()}`);
  const token = await getToken(getMessaging(app), { vapidKey, serviceWorkerRegistration: registration });
  if (token) {
    currentToken = token;
    await api.post('/push-subscriptions', { fcmToken: token, userAgent: navigator.userAgent.slice(0, 200) });
  }
  return permission;
}

/** Stops push on this browser (on logout). The token goes in the body, never the URL. */
export async function disablePush(): Promise<void> {
  if (!currentToken) return;
  try {
    await api.post('/push-subscriptions/unregister', { fcmToken: currentToken });
  } finally {
    currentToken = null;
  }
}
