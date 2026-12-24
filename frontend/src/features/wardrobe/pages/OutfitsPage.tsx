import { useState } from 'react';
import { Bookmark, Shirt, Shuffle } from 'lucide-react';
import type { Occasion, OutfitSuggestion, Season } from '@/api/contract';
import { Button, ChipRow, EmptyState, ErrorState, FilterChip, LoadingState, SegmentedControl, SkeletonCards, useToast } from '@/design-system';
import { page } from '@/app/layout/page';
import { useActionResult } from '@/lib/actions/useActionResult';
import { useSuggestionToasts } from '@/lib/actions/useSuggestions';
import { errorMessage } from '@/lib/errors/messages';
import { CLOTHING_CATEGORY_LABELS, OCCASION_LABELS, SEASON_LABELS } from '@/lib/format/labels';
import { useSessionState } from '@/lib/hooks/useSessionState';
import { useOutfitSuggestions, useSaveOutfit, useWearOutfit } from '../api/queries';
import { ClothingFormSheet } from '../components/ClothingFormSheet';
import { OutfitCard } from '../components/OutfitCard';
import { OutfitCarousel } from '../components/OutfitCarousel';
import { WardrobeHeader } from '../components/WardrobeHeader';
import styles from '../components/wardrobe.module.css';

const OCCASIONS: Occasion[] = ['COLLEGE_OFFICE', 'CASUAL', 'PARTY', 'FORMAL', 'ETHNIC_FESTIVE', 'GYM'];
const SEASONS: Season[] = ['SUMMER', 'MONSOON', 'WINTER'];

/** S26 Outfit suggestions. Season is a manual selector (D4 recommendation B, no weather API). */
export function OutfitsPage() {
  const toast = useToast();
  const showResult = useActionResult();
  const showSuggestions = useSuggestionToasts();
  const [occasion, setOccasion] = useSessionState<Occasion>('outfits.occasion', 'COLLEGE_OFFICE');
  const [season, setSeason] = useSessionState<Season | null>('outfits.season', null);
  const [shuffle, setShuffle] = useState(0);
  const [adding, setAdding] = useState(false);
  const suggestions = useOutfitSuggestions(occasion, season, shuffle);
  const wear = useWearOutfit();
  const save = useSaveOutfit();
  const data = suggestions.data;

  const ids = (s: OutfitSuggestion) => s.items.map((i) => i.id);

  return (
    <div className={page.grid}>
      <WardrobeHeader documentTitle="Outfits" />
      <div className={styles.controls}>
        <SegmentedControl<Occasion>
          label="Occasion"
          value={occasion}
          onChange={(o) => {
            setOccasion(o);
            setShuffle(0);
          }}
          options={OCCASIONS.map((o) => ({ value: o, label: OCCASION_LABELS[o] }))}
        />
        <ChipRow label="Season">
          {SEASONS.map((s) => (
            <FilterChip key={s} label={SEASON_LABELS[s]} selected={season === s} onToggle={() => setSeason(season === s ? null : s)} />
          ))}
        </ChipRow>
      </div>

      {suggestions.isPending ? (
        <LoadingState>
          <div style={{ marginTop: 'var(--space-4)' }}>
            <SkeletonCards count={3} imageRatio="4 / 1" />
          </div>
        </LoadingState>
      ) : suggestions.error ? (
        <ErrorState title="Couldn't get outfit ideas" reason={errorMessage(suggestions.error)} onRetry={() => void suggestions.refetch()} />
      ) : !data || data.suggestions.length === 0 ? (
        <EmptyState
          icon={Shirt}
          title={
            data?.missingCategories.length
              ? `Add at least one ${data.missingCategories.map((c) => CLOTHING_CATEGORY_LABELS[c].toLowerCase()).join(' and ')} for ${OCCASION_LABELS[occasion].toLowerCase()} to get outfit ideas.`
              : `No new combinations for ${OCCASION_LABELS[occasion].toLowerCase()} right now.`
          }
          description={data?.missingCategories.length ? undefined : 'Clothes worn in the last 3 days are left out. Try another season or occasion.'}
          action={
            <Button variant="primary" onClick={() => setAdding(true)}>
              Upload item
            </Button>
          }
        />
      ) : (
        <>
          <OutfitCarousel key={`${occasion}-${season}-${shuffle}`} label="Outfit ideas" live>
            {data.suggestions.map((s) => (
              <OutfitCard
                key={ids(s).join('-')}
                items={s.items}
                occasion={s.occasion}
                meta={<p className="t-small t-secondary" style={{ margin: 'var(--space-1) 0 0' }}>{s.reason}</p>}
                actions={
                  <>
                    <Button
                      variant="primary"
                      write
                      loading={wear.isPending && wear.variables?.clothingItemIds.join() === ids(s).join()}
                      onClick={() =>
                        wear.mutate(
                          { clothingItemIds: ids(s), occasion },
                          {
                            onSuccess: (r) => {
                              // One toast at a time (DESIGN §7.19): R10's "Iron outfit" offer (J7 step 5) replaces the
                              // plain confirmation, as on My Day.
                              if (r.linkedChanges || r.warnings.length || !r.suggestions.length) showResult(r, 'Have a good day');
                              showSuggestions(r.suggestions);
                            },
                            onError: (e) => toast.show({ message: errorMessage(e), tone: 'error' }),
                          },
                        )
                      }
                    >
                      Wear today
                    </Button>
                    <Button
                      variant="ghost"
                      icon={Bookmark}
                      write
                      onClick={() =>
                        save.mutate(
                          { clothingItemIds: ids(s), occasion },
                          { onSuccess: () => toast.show({ message: 'Outfit saved', tone: 'success' }), onError: (e) => toast.show({ message: errorMessage(e), tone: 'error' }) },
                        )
                      }
                    >
                      Save
                    </Button>
                  </>
                }
              />
            ))}
          </OutfitCarousel>
          <div style={{ marginTop: 'var(--space-4)' }}>
            <Button variant="secondary" icon={Shuffle} loading={suggestions.isFetching} onClick={() => setShuffle((n) => (n + 1) % 21)}>
              Shuffle
            </Button>
          </div>
        </>
      )}
      <ClothingFormSheet open={adding} onOpenChange={setAdding} />
    </div>
  );
}
