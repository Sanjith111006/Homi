import { setupWorker } from 'msw/browser';
import { handlers } from './handlers';

/** Dev-only mock backend (`npm run dev`). Never bundled into `npm run build` output paths that run. */
export const worker = setupWorker(...handlers);
