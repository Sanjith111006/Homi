import { useEffect, useRef, useState } from 'react';
import type { ClothingCategory, ClothingColour, ClothingItem, Occasion, Season, Warmth } from '@/api/contract';
import { Banner, Button, ChipGroup, FilterChip, SegmentedControl, Sheet, TextField, Toggle, useToast } from '@/design-system';
import { FieldGroup } from '@/components/forms/FieldGroup';
import { FormErrorSummary } from '@/components/forms/FormErrorSummary';
import { PhotoField } from '@/components/forms/PhotoField';
import { photoUploadMessage, usePhotoDraft } from '@/components/forms/usePhotoDraft';
import { errorMessage } from '@/lib/errors/messages';
import { CLOTHING_CATEGORY_LABELS, COLOUR_LABELS, OCCASION_LABELS, SEASON_LABELS, WARMTH_LABELS } from '@/lib/format/labels';
import { useDeleteClothing, useRemovePhoto, useUpdateClothing, useUploadPhoto } from '../api/queries';
import { SWATCH_HEX } from './colours';
import styles from './wardrobe.module.css';

interface Draft {
  name: string;
  category: ClothingCategory;
  colour: ClothingColour;
  occasions: Occasion[];
  seasons: Season[];
  warmth: Warmth;
  rainReady: boolean;
}

const draftOf = (item: ClothingItem): Draft => ({
  name: item.name ?? '',
  category: item.category,
  colour: item.colour,
  occasions: item.occasions,
  seasons: item.seasons,
  warmth: item.warmth,
  rainReady: item.rainReady,
});

interface ClothingFormSheetProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  item: ClothingItem;
  /** The item as saved, or null when it was deleted. */
  onChanged?: (item: ClothingItem | null) => void;
}

/** S25 Edit clothing (DESIGN §15.6): the tags HOMI worked out, to correct. New clothes start in AddClothesSheet. */
export function ClothingFormSheet({ open, onOpenChange, item, onChanged }: ClothingFormSheetProps) {
  const toast = useToast();
  const update = useUpdateClothing();
  const del = useDeleteClothing();
  const upload = useUploadPhoto();
  const removePhoto = useRemovePhoto();
  const [draft, setDraft] = useState<Draft>(() => draftOf(item));
  const photo = usePhotoDraft(item.photoUrl);
  const resetPhoto = photo.reset;
  const [errors, setErrors] = useState<Partial<Record<'occasions' | 'seasons', string>>>({});
  const [dirty, setDirty] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const formRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!open) return;
    setDraft(draftOf(item));
    resetPhoto();
    setErrors({});
    setDirty(false);
    setConfirmDelete(false);
  }, [open, item, resetPhoto]);

  const set = (patch: Partial<Draft>) => {
    setDirty(true);
    setDraft((d) => ({ ...d, ...patch }));
  };

  const toggle = <T,>(list: T[], v: T) => (list.includes(v) ? list.filter((x) => x !== v) : [...list, v]);

  const save = async () => {
    const next: typeof errors = {};
    if (!draft.occasions.length) next.occasions = 'Pick at least one occasion';
    if (!draft.seasons.length) next.seasons = 'Pick at least one season';
    setErrors(next);
    if (Object.keys(next).length) {
      // Scroll to and focus the first group that needs an answer (DESIGN §9.3).
      requestAnimationFrame(() => {
        const first = formRef.current?.querySelector('fieldset:has([role="alert"])');
        first?.scrollIntoView({ block: 'center' });
        first?.querySelector<HTMLElement>('button')?.focus();
      });
      return;
    }
    try {
      let saved = await update.mutateAsync({ id: item.id, ...draft, name: draft.name.trim() || null });
      onChanged?.(saved);
      if (photo.file) {
        try {
          const res = await upload.mutateAsync({ id: saved.id, file: photo.file });
          if (res.warnings?.some((w) => w.code === 'IMAGE_UPLOAD_FAILED')) throw new Error('upload');
          saved = res;
        } catch (e) {
          toast.show({ message: `Item saved. ${photoUploadMessage(e, 'item')}`, tone: 'info', duration: 6000 });
          onOpenChange(false);
          return;
        }
      } else if (photo.removed && item.photoUrl) {
        saved = await removePhoto.mutateAsync(item.id);
      }
      onChanged?.(saved);
      toast.show({ message: 'Item updated', tone: 'success' });
      onOpenChange(false);
    } catch (e) {
      toast.show({ message: errorMessage(e), tone: 'error' });
    }
  };

  const saving = update.isPending || upload.isPending || removePhoto.isPending;

  return (
    <Sheet
      open={open}
      onOpenChange={onOpenChange}
      title="Edit item"
      dirty={dirty}
      onSubmit={(e) => {
        e.preventDefault();
        void save();
      }}
      footer={
        <Button type="submit" variant="primary" fullWidth loading={saving}>
          {item.needsReview && !dirty ? 'Tags are right' : 'Save changes'}
        </Button>
      }
    >
      <div className={styles.form} ref={formRef}>
        <FormErrorSummary count={Object.keys(errors).length} />
        {item.needsReview ? <Banner>HOMI guessed these tags from the photo. Change anything that&apos;s wrong.</Banner> : null}
        <PhotoField photo={photo} alt="Selected clothing photo" fit="contain" onChange={() => setDirty(true)} />

        <FieldGroup legend="Category">
          <ChipGroup label="Category">
            {(Object.keys(CLOTHING_CATEGORY_LABELS) as ClothingCategory[]).map((c) => (
              <FilterChip key={c} label={CLOTHING_CATEGORY_LABELS[c]} selected={draft.category === c} onToggle={() => set({ category: c })} />
            ))}
          </ChipGroup>
        </FieldGroup>

        <FieldGroup legend="Colour">
          <div role="radiogroup" aria-label="Colour" className={styles.swatches}>
            {(Object.keys(COLOUR_LABELS) as ClothingColour[]).map((c) => (
              <button key={c} type="button" role="radio" aria-checked={draft.colour === c} className={styles.swatch} onClick={() => set({ colour: c })}>
                <span className={styles.dot} style={{ background: SWATCH_HEX[c] }} aria-hidden />
                {COLOUR_LABELS[c]}
              </button>
            ))}
          </div>
        </FieldGroup>

        <FieldGroup legend="Occasions" error={errors.occasions}>
          <ChipGroup label="Occasions">
            {(Object.keys(OCCASION_LABELS) as Occasion[]).map((o) => (
              <FilterChip key={o} label={OCCASION_LABELS[o]} selected={draft.occasions.includes(o)} onToggle={() => set({ occasions: toggle(draft.occasions, o) })} />
            ))}
          </ChipGroup>
        </FieldGroup>

        <FieldGroup legend="Seasons" error={errors.seasons}>
          <ChipGroup label="Seasons">
            {(Object.keys(SEASON_LABELS) as Season[]).map((s) => (
              <FilterChip key={s} label={SEASON_LABELS[s]} selected={draft.seasons.includes(s)} onToggle={() => set({ seasons: toggle(draft.seasons, s) })} />
            ))}
          </ChipGroup>
        </FieldGroup>

        <SegmentedControl<Warmth> label="Warmth" value={draft.warmth} onChange={(warmth) => set({ warmth })} options={(Object.keys(WARMTH_LABELS) as Warmth[]).map((w) => ({ value: w, label: WARMTH_LABELS[w] }))} />
        <Toggle label="Good in the rain" write={false} checked={draft.rainReady} onChange={(rainReady) => set({ rainReady })} />

        <TextField label="Name" optional placeholder="e.g. Blue kurta" maxLength={60} value={draft.name} onChange={(e) => set({ name: e.target.value })} />

        {confirmDelete ? (
            <div className={styles.confirm} role="alert" style={{ padding: 'var(--space-4)', borderRadius: 'var(--radius-md)', background: 'var(--color-danger-soft)' }}>
              <p className="t-body" style={{ margin: 0 }}>
                Delete this item? Saved outfits that use it are removed too.
              </p>
              <div className={styles.confirmActions}>
                <Button type="button" variant="secondary" onClick={() => setConfirmDelete(false)}>
                  Keep it
                </Button>
                <Button
                  type="button"
                  variant="danger"
                  write
                  loading={del.isPending}
                  onClick={() =>
                    del.mutate(item.id, {
                      onSuccess: () => {
                        onChanged?.(null);
                        toast.show({ message: 'Item deleted', tone: 'success' });
                        onOpenChange(false);
                      },
                      onError: (e) => toast.show({ message: errorMessage(e), tone: 'error' }),
                    })
                  }
                >
                  Delete
                </Button>
              </div>
            </div>
          ) : (
            <div>
              <Button type="button" variant="dangerGhost" onClick={() => setConfirmDelete(true)}>
                Delete item
              </Button>
            </div>
          )}
      </div>
    </Sheet>
  );
}
