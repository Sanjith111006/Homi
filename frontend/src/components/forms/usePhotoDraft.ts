import { useCallback, useEffect, useState } from 'react';
import { isApiError } from '@/lib/errors/ApiError';

const MAX_BYTES = 5 * 1024 * 1024;
const TYPES = ['image/jpeg', 'image/png', 'image/webp'];
const PHOTO_RULE = 'Photos must be JPG, PNG or WEBP under 5 MB.';

/** What the user did with the photo in a form that saves it after the item itself (API.md §8.7, §8.8). */
export interface PhotoDraft {
  /** A newly picked photo to upload. */
  file: File | null;
  /** The saved photo should be deleted. */
  removed: boolean;
  /** The photo to show: the new one, else the saved one unless it was removed. */
  shown: string | null;
  error: string | undefined;
  changed: boolean;
  pick: (file: File | undefined) => void;
  remove: () => void;
  reset: () => void;
}

export function usePhotoDraft(savedUrl: string | null): PhotoDraft {
  const [file, setFile] = useState<File | null>(null);
  const [preview, setPreview] = useState<string | null>(null);
  const [removed, setRemoved] = useState(false);
  const [error, setError] = useState<string>();

  useEffect(() => () => void (preview && URL.revokeObjectURL(preview)), [preview]);

  const pick = useCallback((f: File | undefined) => {
    if (!f) return;
    if (!TYPES.includes(f.type) || f.size > MAX_BYTES) {
      setError(PHOTO_RULE);
      return;
    }
    setError(undefined);
    setFile(f);
    setPreview(URL.createObjectURL(f));
    setRemoved(false);
  }, []);

  const clear = useCallback((isRemoved: boolean) => {
    setFile(null);
    setPreview(null);
    setError(undefined);
    setRemoved(isRemoved);
  }, []);
  const remove = useCallback(() => clear(true), [clear]);
  const reset = useCallback(() => clear(false), [clear]);

  return { file, removed, shown: preview ?? (removed ? null : savedUrl), error, changed: file !== null || (removed && savedUrl !== null), pick, remove, reset };
}

/** Why the photo was not saved, after the item itself was (PRD §13.3, INT-02). `noun` is what the form saves. */
export function photoUploadMessage(error: unknown, noun: string): string {
  if (isApiError(error) && (error.code === 'FILE_TOO_LARGE' || error.code === 'UNSUPPORTED_FILE_TYPE')) return PHOTO_RULE;
  return `Couldn't upload the photo. You can save the ${noun} without one and add it later.`;
}
