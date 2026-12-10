import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import '@/design-system/tokens.css';
import '@/design-system/global.css';
import { App } from '@/app/App';

async function startMockApi() {
  // `npm run dev` runs in "mock" mode: MSW stands in for the Spring Boot API (API.md) until it exists.
  if (import.meta.env.MODE !== 'mock') return;
  const { worker } = await import('@/test/msw/browser');
  await worker.start({ onUnhandledFrame: 'bypass', quiet: true });
}

void startMockApi().then(() => {
  const root = document.getElementById('root');
  if (!root) throw new Error('Missing #root');
  createRoot(root).render(
    <StrictMode>
      <App />
    </StrictMode>,
  );
});
