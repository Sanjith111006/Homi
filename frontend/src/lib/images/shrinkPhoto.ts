const MAX_SIDE = 1280;
const MAX_BYTES = 5 * 1024 * 1024;
const API_TYPES = ['image/jpeg', 'image/png', 'image/webp'];

/**
 * A smaller JPEG copy of a photo, so phone photos of any size upload quickly. Drawing it again also drops the location
 * and camera details stored in the file. When the browser cannot read the photo, the original is returned if the API
 * accepts it, else null.
 */
export async function shrinkPhoto(file: File): Promise<File | null> {
  try {
    const bitmap = await createImageBitmap(file, { imageOrientation: 'from-image' });
    const scale = Math.min(1, MAX_SIDE / Math.max(bitmap.width, bitmap.height));
    const canvas = document.createElement('canvas');
    canvas.width = Math.max(1, Math.round(bitmap.width * scale));
    canvas.height = Math.max(1, Math.round(bitmap.height * scale));
    const context = canvas.getContext('2d');
    if (!context) throw new Error('No canvas');
    // JPEG has no transparency; a cut-out garment gets a white background.
    context.fillStyle = '#ffffff';
    context.fillRect(0, 0, canvas.width, canvas.height);
    context.drawImage(bitmap, 0, 0, canvas.width, canvas.height);
    bitmap.close();
    const blob = await new Promise<Blob | null>((resolve) => canvas.toBlob(resolve, 'image/jpeg', 0.88));
    if (blob) return new File([blob], 'photo.jpg', { type: 'image/jpeg' });
  } catch {
    // Not readable here: fall through to the original.
  }
  return API_TYPES.includes(file.type) && file.size <= MAX_BYTES ? file : null;
}
