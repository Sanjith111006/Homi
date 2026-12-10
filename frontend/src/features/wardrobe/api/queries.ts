import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import type { ActionResult, ClothingItem, ClothingWrite, Occasion, Outfit, OutfitSuggestionsResponse, Page, Season } from '@/api/contract';
import { api } from '@/lib/apiClient';
import { QUERY_ROOTS } from '@/lib/queryRoots';

export interface WardrobeFilters {
  category?: string[];
  colour?: string[];
  occasion?: string[];
}

export const wardrobeKeys = {
  all: [QUERY_ROOTS.wardrobe] as const,
  items: (f: WardrobeFilters) => [QUERY_ROOTS.wardrobe, 'items', f] as const,
};
export const outfitKeys = {
  all: [QUERY_ROOTS.outfits] as const,
  suggestions: (occasion: Occasion, season: Season | null, shuffle: number) => [QUERY_ROOTS.outfits, 'suggestions', occasion, season, shuffle] as const,
  saved: () => [QUERY_ROOTS.outfits, 'saved'] as const,
};

export function useClothes(filters: WardrobeFilters = {}) {
  return useQuery({
    queryKey: wardrobeKeys.items(filters),
    queryFn: () => api.get<Page<ClothingItem>>('/wardrobe/items', { ...filters, size: 100 }),
    placeholderData: keepPreviousData,
  });
}

function useInvalidateWardrobe() {
  const qc = useQueryClient();
  return () => {
    void qc.invalidateQueries({ queryKey: wardrobeKeys.all });
    void qc.invalidateQueries({ queryKey: outfitKeys.all });
    void qc.invalidateQueries({ queryKey: [QUERY_ROOTS.briefing] });
  };
}

export function useCreateClothing() {
  const invalidate = useInvalidateWardrobe();
  return useMutation({ mutationFn: (body: ClothingWrite) => api.post<ClothingItem>('/wardrobe/items', body), onSuccess: invalidate });
}

export function useUpdateClothing() {
  const invalidate = useInvalidateWardrobe();
  return useMutation({ mutationFn: ({ id, ...body }: Partial<ClothingWrite> & { id: string }) => api.patch<ClothingItem>(`/wardrobe/items/${id}`, body), onSuccess: invalidate });
}

export function useDeleteClothing() {
  const invalidate = useInvalidateWardrobe();
  return useMutation({ mutationFn: (id: string) => api.delete<void>(`/wardrobe/items/${id}`), onSuccess: invalidate });
}

/** Photo is uploaded separately, so a failed upload never loses the item (API.md §8.8). */
export function useUploadPhoto() {
  const invalidate = useInvalidateWardrobe();
  return useMutation({
    mutationFn: ({ id, file }: { id: string; file: File }) => {
      const form = new FormData();
      form.append('file', file);
      return api.put<ClothingItem & { warnings?: { code: string; message: string }[] }>(`/wardrobe/items/${id}/photo`, form);
    },
    onSettled: invalidate,
  });
}

export function useRemovePhoto() {
  const invalidate = useInvalidateWardrobe();
  return useMutation({ mutationFn: (id: string) => api.delete<ClothingItem>(`/wardrobe/items/${id}/photo`), onSuccess: invalidate });
}

export function useOutfitSuggestions(occasion: Occasion, season: Season | null, shuffle: number) {
  return useQuery({
    queryKey: outfitKeys.suggestions(occasion, season, shuffle),
    queryFn: () => api.get<OutfitSuggestionsResponse>('/outfits/suggestions', { occasion, season: season ?? undefined, shuffle }),
    placeholderData: keepPreviousData,
  });
}

export function useWearOutfit() {
  const invalidate = useInvalidateWardrobe();
  return useMutation({
    mutationFn: (body: { clothingItemIds: string[]; occasion: Occasion }) => api.post<ActionResult<Outfit>>('/outfits/wear', body),
    onSuccess: invalidate,
  });
}

export function useSavedOutfits() {
  return useQuery({ queryKey: outfitKeys.saved(), queryFn: () => api.get<Page<Outfit>>('/outfits/saved', { size: 100 }) });
}

export function useSaveOutfit() {
  const invalidate = useInvalidateWardrobe();
  return useMutation({ mutationFn: (body: { clothingItemIds: string[]; occasion: Occasion }) => api.post<Outfit>('/outfits/saved', body), onSuccess: invalidate });
}

export function useUnsaveOutfit() {
  const invalidate = useInvalidateWardrobe();
  return useMutation({ mutationFn: (id: string) => api.delete<void>(`/outfits/saved/${id}`), onSuccess: invalidate });
}
