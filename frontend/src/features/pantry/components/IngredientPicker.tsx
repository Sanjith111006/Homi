import { useState } from 'react';
import type { Ingredient, Unit } from '@/api/contract';
import { IngredientPhoto } from '@/components/IngredientPhoto';
import { Autocomplete, useToast } from '@/design-system';
import { isApiError } from '@/lib/errors/ApiError';
import { errorMessage } from '@/lib/errors/messages';
import { INGREDIENT_CATEGORY_LABELS } from '@/lib/format/labels';
import { useCreateIngredient, useIngredientSearch } from '../api/queries';

interface IngredientPickerProps {
  label?: string;
  hideLabel?: boolean;
  error?: string;
  /** Unit for a brand-new custom ingredient ("Add ‘x’ as new item"). */
  unitForNew?: Unit;
  onPick: (ingredient: Ingredient) => void;
  /** Called when Enter is pressed without choosing a suggestion (shopping list: add as custom text). */
  onEnterWithoutSelection?: (text: string) => void;
  allowCreate?: boolean;
  autoFocus?: boolean;
  placeholder?: string;
  /** Text to show (e.g. the chosen ingredient's name). */
  initialQuery?: string;
  clearOnPick?: boolean;
}

/** Catalogue autocomplete (DESIGN §7.5, FR-PAN-02). Choosing one fills unit and category defaults. */
export function IngredientPicker({
  label = 'Item',
  hideLabel,
  error,
  unitForNew = 'PCS',
  onPick,
  onEnterWithoutSelection,
  allowCreate = true,
  autoFocus,
  placeholder = 'Search, e.g. tomatoes',
  initialQuery = '',
  clearOnPick,
}: IngredientPickerProps) {
  const [query, setQuery] = useState(initialQuery);
  const search = useIngredientSearch(query);
  const create = useCreateIngredient();
  const toast = useToast();
  const results = search.data ?? [];

  const pick = (ing: Ingredient) => {
    setQuery(clearOnPick ? '' : ing.name);
    onPick(ing);
  };

  return (
    <Autocomplete
      label={label}
      hideLabel={hideLabel}
      error={error}
      query={query}
      onQueryChange={setQuery}
      placeholder={placeholder}
      autoFocus={autoFocus}
      loading={search.isFetching && query.trim().length > 0}
      options={results.map((i) => ({ id: i.id, label: i.name, meta: INGREDIENT_CATEGORY_LABELS[i.category], media: <IngredientPhoto name={i.name} category={i.category} /> }))}
      onSelect={(o) => {
        const ing = results.find((i) => i.id === o.id);
        if (ing) pick(ing);
      }}
      onEnterWithoutSelection={onEnterWithoutSelection}
      onCreate={
        allowCreate
          ? async (text) => {
              try {
                const ing = await create.mutateAsync({ name: text.trim(), category: 'OTHER', canonicalUnit: unitForNew });
                pick(ing);
              } catch (e) {
                // 409 DUPLICATE returns the existing ingredient in `current` (API.md §8.5).
                if (isApiError(e) && e.code === 'DUPLICATE' && e.current && typeof e.current === 'object') pick(e.current as Ingredient);
                else toast.show({ message: errorMessage(e), tone: 'error' });
              }
            }
          : undefined
      }
    />
  );
}
