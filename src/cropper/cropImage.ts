import type { CropBox } from '../db';

export interface CroppedThumbnailResult {
  blob: Blob;
  cropBox: CropBox;
  mimeType: string;
}

function loadImage(src: string): Promise<HTMLImageElement> {
  return new Promise((resolve, reject) => {
    const img = new Image();
    img.crossOrigin = 'anonymous';
    img.onload = () => resolve(img);
    img.onerror = () => reject(new Error('No se pudo cargar la imagen para recortar'));
    img.src = src;
  });
}

function canvasToBlob(
  canvas: HTMLCanvasElement,
  mimeType: string,
  quality: number
): Promise<Blob | null> {
  return new Promise((resolve) => {
    canvas.toBlob((blob) => resolve(blob), mimeType, quality);
  });
}

/**
 * Downscales a raw camera/gallery File on the client before passing it to
 * react-easy-crop, avoiding high RAM spikes and tab reloads on Android.
 * Returns a lightweight object URL (caller should revoke via URL.revokeObjectURL).
 */
export async function prepareImageForCropper(
  file: File,
  maxDimension = 1280
): Promise<string> {
  const rawUrl = URL.createObjectURL(file);
  try {
    const img = await loadImage(rawUrl);
    const srcW = img.naturalWidth || img.width;
    const srcH = img.naturalHeight || img.height;

    if (!srcW || !srcH) {
      throw new Error('La imagen seleccionada no tiene dimensiones válidas');
    }

    const scale = Math.min(1, maxDimension / Math.max(srcW, srcH));
    const targetW = Math.max(1, Math.round(srcW * scale));
    const targetH = Math.max(1, Math.round(srcH * scale));

    const canvas = document.createElement('canvas');
    canvas.width = targetW;
    canvas.height = targetH;

    const ctx = canvas.getContext('2d');
    if (!ctx) {
      throw new Error('No se pudo inicializar Canvas para redimensionar');
    }

    ctx.imageSmoothingEnabled = true;
    ctx.imageSmoothingQuality = 'high';
    ctx.drawImage(img, 0, 0, targetW, targetH);

    const resizedBlob = await canvasToBlob(canvas, 'image/jpeg', 0.85);
    if (!resizedBlob) {
      throw new Error('No se pudo preparar la imagen');
    }

    return URL.createObjectURL(resizedBlob);
  } finally {
    URL.revokeObjectURL(rawUrl);
  }
}

/**
 * Crops an image using Canvas and exports a compressed WebP (or JPEG fallback) thumbnail.
 */
export async function cropImageToThumbnail(
  imageSrc: string,
  cropBox: CropBox,
  options: { maxDimension?: number; quality?: number } = {}
): Promise<CroppedThumbnailResult> {
  const maxDimension = options.maxDimension ?? 320;
  const quality = options.quality ?? 0.82;

  const image = await loadImage(imageSrc);

  const safeWidth = Math.max(1, Math.round(cropBox.width));
  const safeHeight = Math.max(1, Math.round(cropBox.height));
  const scale = Math.min(1, maxDimension / Math.max(safeWidth, safeHeight));

  const targetWidth = Math.max(1, Math.round(safeWidth * scale));
  const targetHeight = Math.max(1, Math.round(safeHeight * scale));

  const canvas = document.createElement('canvas');
  canvas.width = targetWidth;
  canvas.height = targetHeight;

  const ctx = canvas.getContext('2d');
  if (!ctx) {
    throw new Error('No se pudo inicializar el contexto 2D de Canvas');
  }

  ctx.imageSmoothingEnabled = true;
  ctx.imageSmoothingQuality = 'high';
  ctx.drawImage(
    image,
    Math.round(cropBox.x),
    Math.round(cropBox.y),
    safeWidth,
    safeHeight,
    0,
    0,
    targetWidth,
    targetHeight
  );

  let blob = await canvasToBlob(canvas, 'image/webp', quality);
  let mimeType = 'image/webp';

  if (!blob || blob.type !== 'image/webp') {
    blob = await canvasToBlob(canvas, 'image/jpeg', quality);
    mimeType = 'image/jpeg';
  }

  if (!blob) {
    throw new Error('No se pudo generar la miniatura comprimida');
  }

  return {
    blob,
    cropBox: {
      x: Math.round(cropBox.x),
      y: Math.round(cropBox.y),
      width: safeWidth,
      height: safeHeight,
    },
    mimeType,
  };
}
