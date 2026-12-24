import { useEffect, useRef, useState, type DragEvent } from 'react';
import { Camera, ImagePlus, Trash2 } from 'lucide-react';
import type { ClothingCategory, ClothingColour, ClothingItem, Occasion, Season } from '@/api/contract';
import { Button, ChipGroup, FilterChip, Sheet, TextField, useToast } from '@/design-system';
import { FieldGroup } from '@/components/forms/FieldGroup';
import { FormErrorSummary } from '@/components/forms/FormErrorSummary';
import { useIsMobile } from '@/design-system';
import { isApiError } from '@/lib/errors/ApiError';
import { errorMessage } from '@/lib/errors/messages';
import { CLOTHING_CATEGORY_LABELS, COLOUR_LABELS, OCCASION_LABELS, SEASON_LABELS } from '@/lib/format/labels';
import { useCreateClothing, useDeleteClothing, useRemovePhoto, useUpdateClothing, useUploadPhoto } from '../api/queries';
import { SWATCH_HEX } from './colours';
import styles from './wardrobe.module.css';

const MAX_BYTES = 5 * 1024 * 1024;
const TYPES = ['image/jpeg', 'image/png', 'image/webp'];
const PHOTO_RULE = 'Photos must be JPG, PNG or WEBP under 5 MB.';

interface Draft {
  name: string;
  category: ClothingCategory | null;
  colour: ClothingColour | null;
  occasions: Occasion[];
  seasons: Season[];
}

/** S25 Clothing item form (DESIGN §15.6): photo first, then tags. */
export function ClothingFormSheet({ open, onOpenChange, item }: { open: boolean; onOpenChange: (o: boolean) => void; item?: ClothingItem | null }) {
  const toast = useToast();
  const isMobile = useIsMobile();
  const create = useCreateClothing();
  const update = useUpdateClothing();
  const del = useDeleteClothing();
  const upload = useUploadPhoto();
  const removePhoto = useRemovePhoto();
  const [draft, setDraft] = useState<Draft>({ name: '', category: null, colour: null, occasions: [], seasons: [] });
  const [file, setFile] = useState<File | null>(null);
  const [preview, setPreview] = useState<string | null>(null);
  const [photoRemoved, setPhotoRemoved] = useState(false);
  const [photoError, setPhotoError] = useState<string>();
  const [errors, setErrors] = useState<Partial<Record<'category' | 'colour' | 'occasions' | 'seasons', string>>>({});
  const [dragging, setDragging] = useState(false);
  const [dirty, setDirty] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const formRef = useRef<HTMLDivElement>(null);
  const cameraRef = useRef<HTMLInputElement>(null);
  const galleryRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (!open) return;
    setDraft(item ? { name: item.name ?? '', category: item.category, colour: item.colour, occasions: item.occasions, seasons: item.seasons } : { name: '', category: null, colour: null, occasions: [], seasons: [] });
    setFile(null);
    setPreview(null);
    setPhotoRemoved(false);
    setPhotoError(undefined);
    setErrors({});
    setDirty(false);
    setConfirmDelete(false);
  }, [open, item]);

  useEffect(() => () => void (preview && URL.revokeObjectURL(preview)), [preview]);

  const set = (patch: Partial<Draft>) => {
    setDirty(true);
    setDraft((d) => ({ ...d, ...patch }));
  };

  const pickFile = (f: File | undefined) => {
    if (!f) return;
    if (!TYPES.includes(f.type) || f.size > MAX_BYTES) {
      setPhotoError(PHOTO_RULE);
      return;
    }
    setPhotoError(undefined);
    setFile(f);
    setPreview(URL.createObjectURL(f));
    setPhotoRemoved(false);
    setDirty(true);
  };

  const onDrop = (e: DragEvent) => {
    e.preventDefault();
    setDragging(false);
    pickFile(e.dataTransfer.files[0]);
  };

  const toggle = <T,>(list: T[], v: T) => (list.includes(v) ? list.filter((x) => x !== v) : [...list, v]);

  const save = async () => {
    const next: typeof errors = {};
    if (!draft.category) next.category = 'Pick a category';
    if (!draft.colour) next.colour = 'Pick a colour';
    if (!draft.occasions.length) next.occasions = 'Pick at least one occasion';
    if (!draft.seasons.length) next.seasons = 'Pick at least one season';
    setErrors(next);
    const { category, colour } = draft;
    if (Object.keys(next).length || !category || !colour) {
      // Scroll to and focus the first group that needs an answer (DESIGN §9.3).
      requestAnimationFrame(() => {
        const first = formRef.current?.querySelector('fieldset:has([role="alert"])');
        first?.scrollIntoView({ block: 'center' });
        first?.querySelector<HTMLElement>('button')?.focus();
      });
      return;
    }
    const body = { name: draft.name.trim() || null, category, colour, occasions: draft.occasions, seasons: draft.seasons };
    try {
      const saved = item ? await update.mutateAsync({ id: item.id, ...body }) : await create.mutateAsync(body);
      if (file) {
        try {
          const res = await upload.mutateAsync({ id: saved.id, file });
          if (res.warnings?.some((w) => w.code === 'IMAGE_UPLOAD_FAILED')) throw new Error('upload');
        } catch (e) {
          const msg = isApiError(e) && (e.code === 'FILE_TOO_LARGE' || e.code === 'UNSUPPORTED_FILE_TYPE') ? PHOTO_RULE : "Couldn't upload the photo. You can save the item without one and add it later.";
          toast.show({ message: `Item saved. ${msg}`, tone: 'info', duration: 6000 });
          onOpenChange(false);
          return;
        }
      } else if (item && photoRemoved && item.photoUrl) {
        await removePhoto.mutateAsync(item.id);
      }
      toast.show({ message: item ? 'Item updated' : 'Added to your wardrobe', tone: 'success' });
      onOpenChange(false);
    } catch (e) {
      toast.show({ message: errorMessage(e), tone: 'error' });
    }
  };

  const saving = create.isPending || update.isPending || upload.isPending || removePhoto.isPending;
  const shownPhoto = preview ?? (!photoRemoved ? item?.photoUrl ?? null : null);

  return (
    <Sheet
      open={open}
      onOpenChange={onOpenChange}
      title={item ? 'Edit item' : 'Add clothing'}
      dirty={dirty}
      onSubmit={(e) => {
        e.preventDefault();
        void save();
      }}
      footer={
        <Button type="submit" variant="primary" fullWidth loading={saving}>
          {item ? 'Save changes' : 'Add item'}
        </Button>
      }
    >
      <div className={styles.form} ref={formRef}>
        <FormErrorSummary count={Object.keys(errors).length} />
        <FieldGroup legend="Photo" optional error={photoError} helper={!photoError ? 'JPG, PNG or WEBP, up to 5 MB.' : undefined}>
          <div className={styles.upload}>
            {shownPhoto ? (
              <img src={shownPhoto} alt="Selected clothing photo" className={styles.preview} />
            ) : !isMobile ? (
              <div
                className={`${styles.drop} ${dragging ? styles.dropActive : ''}`}
                onDragOver={(e) => {
                  e.preventDefault();
                  setDragging(true);
                }}
                onDragLeave={() => setDragging(false)}
                onDrop={onDrop}
              >
                <ImagePlus size={32} strokeWidth={1.5} aria-hidden />
                <span>Drop a photo here</span>
              </div>
            ) : null}
            <div className={styles.uploadActions}>
              {isMobile ? (
                <Button type="button" variant="secondary" icon={Camera} onClick={() => cameraRef.current?.click()}>
                  Take photo
                </Button>
              ) : null}
              <Button type="button" variant="secondary" icon={ImagePlus} onClick={() => galleryRef.current?.click()}>
                {shownPhoto ? 'Replace photo' : isMobile ? 'Choose from gallery' : 'Choose a file'}
              </Button>
              {shownPhoto ? (
                <Button
                  type="button"
                  variant="dangerGhost"
                  icon={Trash2}
                  onClick={() => {
                    setFile(null);
                    setPreview(null);
                    setPhotoRemoved(true);
                    setDirty(true);
                  }}
                >
                  Remove photo
                </Button>
              ) : null}
            </div>
            <input ref={cameraRef} type="file" accept="image/*" capture="environment" className="visually-hidden" tabIndex={-1} aria-hidden onChange={(e) => pickFile(e.target.files?.[0])} />
            <input ref={galleryRef} type="file" accept="image/jpeg,image/png,image/webp" className="visually-hidden" tabIndex={-1} aria-hidden onChange={(e) => pickFile(e.target.files?.[0])} />
          </div>
        </FieldGroup>

        <FieldGroup legend="Category" error={errors.category}>
          <ChipGroup label="Category">
            {(Object.keys(CLOTHING_CATEGORY_LABELS) as ClothingCategory[]).map((c) => (
              <FilterChip key={c} label={CLOTHING_CATEGORY_LABELS[c]} selected={draft.category === c} onToggle={() => set({ category: c })} />
            ))}
          </ChipGroup>
        </FieldGroup>

        <FieldGroup legend="Colour" error={errors.colour}>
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

        <TextField label="Name" optional placeholder="e.g. Blue kurta" maxLength={60} value={draft.name} onChange={(e) => set({ name: e.target.value })} />

        {item ? (
          confirmDelete ? (
            <div className={styles.upload} role="alert" style={{ padding: 'var(--space-4)', borderRadius: 'var(--radius-md)', background: 'var(--color-danger-soft)' }}>
              <p className="t-body" style={{ margin: 0 }}>
                Delete this item? Saved outfits that use it are removed too.
              </p>
              <div className={styles.uploadActions}>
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
          )
        ) : null}
      </div>
    </Sheet>
  );
}
