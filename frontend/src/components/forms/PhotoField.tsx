import { useRef, useState, type DragEvent } from 'react';
import { Camera, ImagePlus, Trash2 } from 'lucide-react';
import { Button, useIsMobile } from '@/design-system';
import { FieldGroup } from './FieldGroup';
import styles from './PhotoField.module.css';
import type { PhotoDraft } from './usePhotoDraft';

/**
 * Photo upload (DESIGN §9.2): a drop area on desktop, "Take photo" and "Choose from gallery" on phones, then a preview
 * with replace and remove. `hideLegend` is for a form section that already has a "Photo" heading. `fit` is how the photo is shown elsewhere: clothing whole, recipes cropped (DESIGN §6.3).
 */
export function PhotoField({ photo, alt, fit, hideLegend, onChange }: { photo: PhotoDraft; alt: string; fit: 'contain' | 'cover'; hideLegend?: boolean; onChange?: () => void }) {
  const isMobile = useIsMobile();
  const [dragging, setDragging] = useState(false);
  const cameraRef = useRef<HTMLInputElement>(null);
  const galleryRef = useRef<HTMLInputElement>(null);

  const pick = (file: File | undefined) => {
    if (!file) return;
    photo.pick(file);
    onChange?.();
  };
  const onInput = (input: HTMLInputElement) => {
    pick(input.files?.[0]);
    // Picking the same file again after removing it must still count as a change.
    input.value = '';
  };
  const onDrop = (e: DragEvent) => {
    e.preventDefault();
    setDragging(false);
    pick(e.dataTransfer.files[0]);
  };

  return (
    <FieldGroup legend="Photo" optional hideLegend={hideLegend} error={photo.error} helper={!photo.error ? `${hideLegend ? 'Optional. ' : ''}JPG, PNG or WEBP, up to 5 MB.` : undefined}>
      <div className={styles.upload}>
        {photo.shown ? (
          <img src={photo.shown} alt={alt} className={`${styles.preview} ${styles[fit]}`} />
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
        <div className={styles.actions}>
          {isMobile ? (
            <Button type="button" variant="secondary" icon={Camera} onClick={() => cameraRef.current?.click()}>
              Take photo
            </Button>
          ) : null}
          <Button type="button" variant="secondary" icon={ImagePlus} onClick={() => galleryRef.current?.click()}>
            {photo.shown ? 'Replace photo' : isMobile ? 'Choose from gallery' : 'Choose a file'}
          </Button>
          {photo.shown ? (
            <Button
              type="button"
              variant="dangerGhost"
              icon={Trash2}
              onClick={() => {
                photo.remove();
                onChange?.();
              }}
            >
              Remove photo
            </Button>
          ) : null}
        </div>
        <input ref={cameraRef} type="file" accept="image/*" capture="environment" className="visually-hidden" tabIndex={-1} aria-hidden onChange={(e) => onInput(e.currentTarget)} />
        <input ref={galleryRef} type="file" accept="image/jpeg,image/png,image/webp" className="visually-hidden" tabIndex={-1} aria-hidden onChange={(e) => onInput(e.currentTarget)} />
      </div>
    </FieldGroup>
  );
}
