/* HOMI push service worker (ARCHITECTURE §5.5).
 * Handles push messages only. It does not cache API responses: offline mode is out of scope.
 * Firebase config is passed in the registration URL query by src/lib/push (public values only, API.md §13.2). */
/* global importScripts, firebase */
importScripts('https://www.gstatic.com/firebasejs/10.14.1/firebase-app-compat.js');
importScripts('https://www.gstatic.com/firebasejs/10.14.1/firebase-messaging-compat.js');

const params = new URL(self.location.href).searchParams;
const config = {
  apiKey: params.get('apiKey'),
  projectId: params.get('projectId'),
  messagingSenderId: params.get('messagingSenderId'),
  appId: params.get('appId'),
};

if (config.apiKey && config.projectId) {
  firebase.initializeApp(config);
  const messaging = firebase.messaging();
  // Messages are data-only (API.md §8.12), so this worker is the only place a notification is shown.
  messaging.onBackgroundMessage((payload) => {
    const data = payload.data || {};
    const title = data.title || 'HOMI';
    const body = data.body || '';
    self.registration.showNotification(title, {
      body,
      icon: '/icons/icon.svg',
      // One entry per notification even if FCM delivers the message twice.
      tag: data.notificationId || undefined,
      data: { targetPath: typeof data.targetPath === 'string' && data.targetPath.startsWith('/') ? data.targetPath : '/notifications' },
    });
  });
}

self.addEventListener('notificationclick', (event) => {
  event.notification.close();
  const path = (event.notification.data && event.notification.data.targetPath) || '/notifications';
  event.waitUntil(
    self.clients.matchAll({ type: 'window', includeUncontrolled: true }).then((clients) => {
      for (const client of clients) {
        if ('focus' in client) {
          client.navigate(path);
          return client.focus();
        }
      }
      return self.clients.openWindow(path);
    }),
  );
});
