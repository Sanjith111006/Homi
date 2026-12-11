import { describe, expect, it, vi } from 'vitest';
import { act, renderHook } from '@testing-library/react';
import { mockMediaQuery } from '@/test/ui';
import { useDelayedFlag } from './useDelayedFlag';
import { useIsDesktop, useIsMobile } from './useMediaQuery';
import { useScrollDirection, useScrolled } from './useScrollDirection';

function scrollTo(y: number) {
  act(() => {
    Object.defineProperty(window, 'scrollY', { value: y, configurable: true });
    window.dispatchEvent(new Event('scroll'));
  });
}

describe('design-system hooks', () => {
  it('useDelayedFlag turns on after the delay and resets when inactive', () => {
    vi.useFakeTimers();
    try {
      const { result, rerender } = renderHook(({ active }) => useDelayedFlag(active, 1000), { initialProps: { active: true } });
      expect(result.current).toBe(false);
      act(() => vi.advanceTimersByTime(1000));
      expect(result.current).toBe(true);
      rerender({ active: false });
      expect(result.current).toBe(false);
    } finally {
      vi.useRealTimers();
    }
  });

  it('useMediaQuery follows the DESIGN §5.2 breakpoints', () => {
    const restore = mockMediaQuery('max-width: 599px');
    try {
      expect(renderHook(() => useIsMobile()).result.current).toBe(true);
      expect(renderHook(() => useIsDesktop()).result.current).toBe(false);
    } finally {
      restore();
    }
  });

  it('useScrollDirection ignores small moves and reports up near the top', () => {
    scrollTo(0);
    const { result } = renderHook(() => useScrollDirection());
    scrollTo(5);
    expect(result.current).toBe('up');
    scrollTo(300);
    expect(result.current).toBe('down');
    scrollTo(200);
    expect(result.current).toBe('up');
    scrollTo(0);
  });

  it('useScrolled turns on past the offset', () => {
    scrollTo(0);
    const { result } = renderHook(() => useScrolled());
    expect(result.current).toBe(false);
    scrollTo(10);
    expect(result.current).toBe(true);
    scrollTo(0);
  });
});
