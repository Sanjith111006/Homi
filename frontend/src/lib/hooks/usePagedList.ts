import { useEffect } from 'react';
import { keepPreviousData, useInfiniteQuery, type InfiniteData, type QueryKey } from '@tanstack/react-query';
import type { Page } from '@/api/contract';
import { api, type RequestOptions } from '@/lib/apiClient';

/** API.md §6.1: page size 50 (NFR-PERF-04: lists longer than 50 items are paginated). */
export const PAGE_SIZE = 50;

/** What the cache holds for a paged list, for optimistic updates. */
export type PagedData<T> = InfiniteData<Page<T>, number>;

export function nextPage(last: { page: number; totalPages: number }): number | undefined {
  return last.page + 1 < last.totalPages ? last.page + 1 : undefined;
}

/** All loaded pages as one list. An item that moved between pages while loading is listed once. */
export function flattenPages<T>(pages: Page<T>[]): { items: T[]; totalItems: number } {
  const seen = new Set<unknown>();
  const items = pages
    .flatMap((p) => p.items)
    .filter((item) => {
      const id = typeof item === 'object' && item !== null && 'id' in item ? item.id : undefined;
      if (id === undefined) return true;
      if (seen.has(id)) return false;
      seen.add(id);
      return true;
    });
  return { items, totalItems: pages[0]?.totalItems ?? 0 };
}

/** Change items in every loaded page. */
export function mapPaged<T>(data: PagedData<T>, change: (item: T) => T): PagedData<T> {
  return { ...data, pages: data.pages.map((p) => ({ ...p, items: p.items.map(change) })) };
}

/**
 * A paginated endpoint as one growing list. `data` is `{ items, totalItems }`; render `<LoadMore {...loadMoreProps(query)} />`
 * under the list for the next pages.
 */
export function usePagedList<T>(queryKey: QueryKey, path: string, params: RequestOptions['query'] = {}, options: { enabled?: boolean; size?: number } = {}) {
  return useInfiniteQuery({
    queryKey,
    queryFn: ({ pageParam }) => api.get<Page<T>>(path, { ...params, page: pageParam, size: options.size ?? PAGE_SIZE }),
    initialPageParam: 0,
    getNextPageParam: nextPage,
    select: (data) => flattenPages(data.pages),
    placeholderData: keepPreviousData,
    enabled: options.enabled ?? true,
  });
}

interface PagedQuery {
  hasNextPage: boolean;
  isFetchingNextPage: boolean;
  isFetchNextPageError: boolean;
  fetchNextPage: () => unknown;
}

export function loadMoreProps(query: PagedQuery) {
  return { hasMore: query.hasNextPage, loading: query.isFetchingNextPage, failed: query.isFetchNextPageError, onLoadMore: () => void query.fetchNextPage() };
}

/** Loads every page in turn, for lists that are grouped on screen (a later page may belong in the first group). */
export function useLoadAll(query: PagedQuery): void {
  const { hasNextPage, isFetchingNextPage, isFetchNextPageError, fetchNextPage } = query;
  useEffect(() => {
    if (hasNextPage && !isFetchingNextPage && !isFetchNextPageError) void fetchNextPage();
  }, [hasNextPage, isFetchingNextPage, isFetchNextPageError, fetchNextPage]);
}
