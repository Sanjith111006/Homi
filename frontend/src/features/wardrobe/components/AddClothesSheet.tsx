import { useEffect, useRef, useState } from 'react';
import { Camera, ImagePlus, Pencil, X } from 'lucide-react';
import type { ClothingCategory, ClothingItem, ClothingType } from '@/api/contract';
import { Badge, Button, IconButton, ProgressBar, Sheet, useIsMobile } from '@/design-system';
import { FieldGroup } from '@/components/forms/FieldGroup';
import { errorMessage } from '@/lib/errors/messages';
import { CLOTHING_TYPE_LABELS, COLOUR_LABELS, OCCASION_LABELS, PATTERN_LABELS, WARMTH_LABELS } from '@/lib/format/labels';
import { newId } from '@/lib/ids';
import { shrinkPhoto } from '@/lib/images/shrinkPhoto';
import { useAddFromPhoto } from '../api/queries';
import { ClothingFormSheet } from './ClothingFormSheet';
import { ClothingPhoto } from './ClothingPhoto';
import { typesOf } from './clothingTypes';
import { itemName, tagLine } from './itemName';
import { KindPicker } from './KindPicker';
import styles from './wardrobe.module.css';

const MAX_PHOTOS = 12;

interface Pick {
  id: string;
  file: File;
  url: string;
  error?: string;
}

interface AddClothesSheetProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  /** Chosen in advance when the sheet is opened from "Worth adding". */
  category?: ClothingCategory | null;
}

/** S25 Add clothing (DESIGN §15.6, ADR 0032): photos and which part of the outfit they are. HOMI tags the rest. */
export function AddClothesSheet({ open, onOpenChange, category: preset = null }: AddClothesSheetProps) {
  const isMobile = useIsMobile();
  const add = useAddFromPhoto();
  const [picks, setPicks] = useState<Pick[]>([]);
  const [category, setCategory] = useState<ClothingCategory | null>(preset);
  const [type, setType] = useState<ClothingType | null>(null);
  const [added, setAdded] = useState<ClothingItem[]>([]);
  const [errors, setErrors] = useState<{ photo?: string; category?: string; type?: string }>({});
  const [progress, setProgress] = useState<{ done: number; total: number } | null>(null);
  const [photoLost, setPhotoLost] = useState(false);
  const [editing, setEditing] = useState<ClothingItem | null>(null);
  const cameraRef = useRef<HTMLInputElement>(null);
  const galleryRef = useRef<HTMLInputElement>(null);
  const urls = useRef<string[]>([]);

  const releaseUrls = () => {
    urls.current.forEach((url) => URL.revokeObjectURL(url));
    urls.current = [];
  };
  useEffect(() => releaseUrls, []);
  useEffect(() => {
    if (!open) return;
    releaseUrls();
    setPicks([]);
    setAdded([]);
    setErrors({});
    setPhotoLost(false);
    setEditing(null);
    setCategory(preset);
    setType(null);
  }, [open, preset]);

  const pick = (input: HTMLInputElement) => {
    const chosen = Array.from(input.files ?? []).filter((file) => file.type.startsWith('image/'));
    input.value = '';
    if (!chosen.length) return;
    const room = MAX_PHOTOS - picks.length;
    const next = chosen.slice(0, room).map((file) => {
      const url = URL.createObjectURL(file);
      urls.current.push(url);
      return { id: newId(), file, url };
    });
    setPicks((all) => [...all, ...next]);
    setErrors((e) => ({ ...e, photo: chosen.length > room ? `You can add ${MAX_PHOTOS} photos at a time.` : undefined }));
  };

  const save = async () => {
    const needsType = category !== null && typesOf(category).length > 0 && !type;
    setErrors({
      photo: picks.length ? undefined : 'Add at least one photo',
      category: category ? undefined : 'Pick a category',
      type: needsType ? 'Pick what kind it is' : undefined,
    });
    if (!picks.length || !category || needsType) return;
    for (const [i, p] of picks.entries()) {
      setProgress({ done: i, total: picks.length });
      try {
        const file = await shrinkPhoto(p.file);
        if (!file) throw new Error('unreadable');
        const { warnings, ...item } = await add.mutateAsync({ category, clothingType: type, file });
        if (warnings?.some((w) => w.code === 'IMAGE_UPLOAD_FAILED')) setPhotoLost(true);
        setAdded((all) => [...all, item]);
        setPicks((all) => all.filter((x) => x.id !== p.id));
      } catch (e) {
        const error = e instanceof Error && e.message === 'unreadable' ? "This photo can't be read. Try a JPG or PNG." : errorMessage(e);
        setPicks((all) => all.map((x) => (x.id === p.id ? { ...x, error } : x)));
      }
    }
    setProgress(null);
  };

  const isReview = added.length > 0 && picks.length === 0 && !progress;
  const count = picks.length;

  return (
    <>
      <Sheet
        open={open && !editing}
        onOpenChange={onOpenChange}
        title={isReview ? (added.length === 1 ? 'Added to your wardrobe' : `${added.length} items added`) : 'Add clothing'}
        dirty={picks.length > 0}
        onSubmit={(e) => {
          e.preventDefault();
          if (progress) return;
          if (isReview) onOpenChange(false);
          else void save();
        }}
        footer={
          <Button type="submit" variant="primary" fullWidth loading={progress !== null}>
            {isReview ? 'Done' : count > 1 ? `Add ${count} items` : 'Add item'}
          </Button>
        }
      >
        <div className={styles.form}>
          {added.length ? (
            <section aria-label="What HOMI saw">
              <p className="t-small t-secondary" style={{ margin: '0 0 var(--space-3)' }}>
                HOMI sorted {added.length === 1 ? 'it' : 'them'} from the photo{added.length === 1 ? '' : 's'}. Change anything that looks wrong.
              </p>
              {photoLost ? <p className="t-small t-attention">Some photos couldn&apos;t be stored. The items are saved without them.</p> : null}
              <ul className={styles.addedList}>
                {added.map((item) => (
                  <li key={item.id}>
                    <ClothingPhoto item={item} size={24} />
                    <div className={styles.addedText}>
                      <span className="t-strong">{itemName(item)}</span>
                      <span className="t-small t-secondary">
                        {tagLine([item.clothingType && CLOTHING_TYPE_LABELS[item.clothingType], COLOUR_LABELS[item.colour], item.pattern && PATTERN_LABELS[item.pattern], `${WARMTH_LABELS[item.warmth]} warmth`, item.rainReady && 'Good in the rain'].map((v) => v || null))}
                      </span>
                      <span className="t-small t-secondary">{item.occasions.map((o) => OCCASION_LABELS[o]).join(', ')}</span>
                      {item.needsReview ? <Badge tone="attention">Best guess</Badge> : null}
                    </div>
                    <IconButton icon={Pencil} label={`Edit ${itemName(item)}`} onClick={() => setEditing(item)} />
                  </li>
                ))}
              </ul>
            </section>
          ) : null}

          {isReview ? (
            <div>
              <Button type="button" variant="secondary" icon={ImagePlus} onClick={() => { setAdded([]); setCategory(null); setType(null); }}>
                Add more
              </Button>
            </div>
          ) : (
            <>
              <FieldGroup legend="Photos" error={errors.photo} helper={errors.photo ? undefined : 'One garment per photo, on a plain background if you can. Add several of the same kind together.'}>
                {picks.length ? (
                  <ul className={styles.picks} aria-label="Photos to add">
                    {picks.map((p, i) => (
                      <li key={p.id}>
                        <div className={styles.photo}>
                          <img src={p.url} alt={`Photo ${i + 1}`} />
                        </div>
                        {progress ? null : <IconButton className={styles.pickRemove} icon={X} label={`Remove photo ${i + 1}`} showTooltip={false} onClick={() => setPicks((all) => all.filter((x) => x.id !== p.id))} />}
                        {p.error ? <span className="t-caption t-danger">{p.error}</span> : null}
                      </li>
                    ))}
                  </ul>
                ) : null}
                <div className={styles.confirmActions}>
                  {isMobile ? (
                    <Button type="button" variant="secondary" icon={Camera} onClick={() => cameraRef.current?.click()}>
                      Take photo
                    </Button>
                  ) : null}
                  <Button type="button" variant="secondary" icon={ImagePlus} onClick={() => galleryRef.current?.click()}>
                    {picks.length ? 'Add more photos' : 'Choose photos'}
                  </Button>
                </div>
                <input ref={cameraRef} type="file" accept="image/*" capture="environment" className="visually-hidden" tabIndex={-1} aria-hidden onChange={(e) => pick(e.currentTarget)} />
                <input ref={galleryRef} type="file" accept="image/*" multiple data-testid="clothes-photos" className="visually-hidden" tabIndex={-1} aria-hidden onChange={(e) => pick(e.currentTarget)} />
              </FieldGroup>

              <KindPicker
                legend="Which part of the outfit?"
                category={category}
                type={type}
                errors={errors}
                onChange={(c, t) => {
                  setCategory(c);
                  setType(t);
                  setErrors((e) => ({ photo: e.photo }));
                }}
              />
              <p className="t-small t-secondary" style={{ margin: 0 }}>
                HOMI works out the colour, pattern, occasions, season and warmth.
              </p>
              {progress ? (
                <div role="status">
                  <p className="t-small" style={{ margin: '0 0 var(--space-2)' }}>
                    Looking at photo {progress.done + 1} of {progress.total}…
                  </p>
                  <ProgressBar label="Photos added" value={Math.round((progress.done / progress.total) * 100)} />
                </div>
              ) : null}
            </>
          )}
        </div>
      </Sheet>
      {editing ? (
        <ClothingFormSheet
          open={open}
          item={editing}
          onOpenChange={(isOpen) => !isOpen && setEditing(null)}
          onChanged={(changed) => setAdded((all) => (changed ? all.map((i) => (i.id === changed.id ? changed : i)) : all.filter((i) => i.id !== editing.id)))}
        />
      ) : null}
    </>
  );
}
