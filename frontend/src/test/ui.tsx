import { render, type RenderResult } from '@testing-library/react';
import axe from 'axe-core';
import type { ReactElement } from 'react';
import { MemoryRouter } from 'react-router-dom';
import { expect } from 'vitest';
import { ToastProvider, TooltipProvider } from '@/design-system';

/**
 * Renders a component with the providers design-system components expect (router, tooltips). Toasts are
 * opt-in because the toast provider adds two empty live regions (role status and alert).
 */
export function renderUI(ui: ReactElement, { route = '/', toasts = false }: { route?: string; toasts?: boolean } = {}): RenderResult {
  return render(
    <MemoryRouter initialEntries={[route]}>
      <TooltipProvider delayDuration={0}>{toasts ? <ToastProvider>{ui}</ToastProvider> : ui}</TooltipProvider>
    </MemoryRouter>,
  );
}

/**
 * Runs axe on the rendered DOM (DESIGN.md §13.5). Colour contrast needs real layout, so it is checked in the
 * Playwright run instead; `region` only applies to whole pages.
 */
export async function expectNoAxeViolations(root: Element = document.body): Promise<void> {
  const results = await axe.run(root, { rules: { 'color-contrast': { enabled: false }, region: { enabled: false } } });
  expect(results.violations.map((v) => `${v.id}: ${v.help} (${v.nodes.map((n) => n.target.join(' ')).join(', ')})`)).toEqual([]);
}

/** Make `window.matchMedia(query).matches` true for queries that include `match`. Returns a restore function. */
export function mockMediaQuery(match: string): () => void {
  const original = window.matchMedia;
  window.matchMedia = ((query: string) => ({
    matches: query.includes(match),
    media: query,
    onchange: null,
    addEventListener: () => undefined,
    removeEventListener: () => undefined,
    addListener: () => undefined,
    removeListener: () => undefined,
    dispatchEvent: () => false,
  })) as unknown as typeof window.matchMedia;
  return () => {
    window.matchMedia = original;
  };
}
