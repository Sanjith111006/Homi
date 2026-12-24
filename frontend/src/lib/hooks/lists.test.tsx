import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { act, renderHook } from '@testing-library/react';
import { clearRecentUndo, rememberUndo, useRecentUndo } from '@/lib/actions/recentUndo';
import { flattenPages, mapPaged, nextPage } from './usePagedList';
import { useDebouncedValue } from './useDebouncedValue';
import { useLinger } from './useLinger';

const page = (ids: string[], n: number, totalPages: number) => ({ items: ids.map((id) => ({ id })), page: n, size: 2, totalItems: 3, totalPages });

describe('paged lists (NFR-PERF-04)', () => {
  it('asks for the next page until the last one', () => {
    expect(nextPage({ page: 0, totalPages: 2 })).toBe(1);
    expect(nextPage({ page: 1, totalPages: 2 })).toBeUndefined();
    expect(nextPage({ page: 0, totalPages: 0 })).toBeUndefined();
  });

  it('joins pages and lists an item that moved between them once', () => {
    const { items, totalItems } = flattenPages([page(['a', 'b'], 0, 2), page(['b', 'c'], 1, 2)]);
    expect(items.map((i) => i.id)).toEqual(['a', 'b', 'c']);
    expect(totalItems).toBe(3);
  });

  it('changes an item on any loaded page', () => {
    const data = { pages: [page(['a'], 0, 2), page(['b'], 1, 2)], pageParams: [0, 1] };
    const changed = mapPaged(data, (i) => (i.id === 'b' ? { id: 'z' } : i));
    expect(changed.pages.map((p) => p.items[0].id)).toEqual(['a', 'z']);
  });
});

describe('timed hooks', () => {
  beforeEach(() => void vi.useFakeTimers());
  afterEach(() => {
    clearRecentUndo();
    vi.useRealTimers();
  });

  it('useDebouncedValue waits for typing to stop', () => {
    const { result, rerender } = renderHook(({ q }) => useDebouncedValue(q, 250), { initialProps: { q: '' } });
    rerender({ q: 'ri' });
    act(() => vi.advanceTimersByTime(200));
    rerender({ q: 'rice' });
    act(() => vi.advanceTimersByTime(200));
    expect(result.current).toBe('');
    act(() => vi.advanceTimersByTime(50));
    expect(result.current).toBe('rice');
  });

  it('useLinger holds a ticked row for 1 s, and lets go early on undo', () => {
    const { result } = renderHook(() => useLinger<'today'>());
    act(() => result.current.hold('t1', 'today'));
    expect(result.current.held.t1).toBe('today');
    act(() => vi.advanceTimersByTime(1000));
    expect(result.current.held.t1).toBeUndefined();
    act(() => result.current.hold('t2', 'today'));
    act(() => result.current.release('t2'));
    expect(result.current.held.t2).toBeUndefined();
  });

  it('useRecentUndo offers undo for 30 s, once, on every item it changed', () => {
    const undo = vi.fn();
    const { result } = renderHook(() => ({ a: useRecentUndo('a'), b: useRecentUndo('b') }));
    act(() => void rememberUndo(['a', 'b'], undo));
    act(() => result.current.a?.());
    expect(undo).toHaveBeenCalledTimes(1);
    expect(result.current.b).toBeNull();
    act(() => void rememberUndo(['a'], undo));
    act(() => vi.advanceTimersByTime(30_000));
    expect(result.current.a).toBeNull();
  });

  it('a newer action keeps its undo when an older one runs out', () => {
    const newer = vi.fn();
    const { result } = renderHook(() => useRecentUndo('a'));
    act(() => void rememberUndo(['a'], vi.fn()));
    act(() => vi.advanceTimersByTime(20_000));
    act(() => void rememberUndo(['a'], newer));
    act(() => vi.advanceTimersByTime(10_000));
    act(() => result.current?.());
    expect(newer).toHaveBeenCalledTimes(1);
  });
});
