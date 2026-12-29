import { useCallback, useState } from 'react';
import Cropper, { type Area } from 'react-easy-crop';
import { Check, Crop as CropIcon, X, ZoomIn } from 'lucide-react';
import type { FotoRecortada } from '../db';
import { cropImageToThumbnail } from './cropImage';
import { createThumbnailKey, saveThumbnailBlob } from './mediaStorage';

export interface PhotoCropperResult {
  fotoRecortada: FotoRecortada;
  previewUrl: string;
}

interface PhotoCropperModalProps {
  imageSrc: string;
  onConfirm: (result: PhotoCropperResult) => void;
  onCancel: () => void;
}

export function PhotoCropperModal({
  imageSrc,
  onConfirm,
  onCancel,
}: PhotoCropperModalProps) {
  const [crop, setCrop] = useState({ x: 0, y: 0 });
  const [zoom, setZoom] = useState(1);
  const [croppedAreaPixels, setCroppedAreaPixels] = useState<Area | null>(null);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleCropComplete = useCallback((_area: Area, areaPixels: Area) => {
    setCroppedAreaPixels(areaPixels);
  }, []);

  const handleSave = async () => {
    if (!croppedAreaPixels) return;
    setSaving(true);
    setError(null);

    try {
      const { blob, cropBox } = await cropImageToThumbnail(
        imageSrc,
        croppedAreaPixels,
        { maxDimension: 320, quality: 0.82 }
      );
      const thumbnailBlobKey = createThumbnailKey('item');
      await saveThumbnailBlob(thumbnailBlobKey, blob);
      const previewUrl = URL.createObjectURL(blob);

      onConfirm({
        fotoRecortada: {
          localPath: `opfs://thumbnails/${thumbnailBlobKey}`,
          thumbnailBlobKey,
          cropBox,
        },
        previewUrl,
      });
    } catch (err) {
      setError(
        err instanceof Error ? err.message : 'Error al recortar la imagen'
      );
    } finally {
      setSaving(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/80 p-4 backdrop-blur-xs"
      role="dialog"
      aria-modal="true"
      aria-label="Recortar foto del objeto"
    >
      <div className="flex w-full max-w-sm flex-col overflow-hidden rounded-2xl bg-white shadow-xl">
        <header className="flex items-center justify-between border-b border-slate-200 px-4 py-3">
          <div className="flex items-center gap-2 text-slate-900">
            <CropIcon className="h-4 w-4 text-teal-600" />
            <h2 className="text-sm font-semibold">Recortar foto</h2>
          </div>
          <button
            type="button"
            onClick={onCancel}
            className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100"
            aria-label="Cerrar recorte"
          >
            <X className="h-5 w-5" />
          </button>
        </header>

        <div className="relative h-72 w-full bg-slate-950">
          <Cropper
            image={imageSrc}
            crop={crop}
            zoom={zoom}
            aspect={1}
            onCropChange={setCrop}
            onZoomChange={setZoom}
            onCropComplete={handleCropComplete}
          />
        </div>

        <div className="space-y-3 p-4">
          <label className="flex items-center gap-3 text-xs font-medium text-slate-600">
            <ZoomIn className="h-4 w-4 shrink-0 text-teal-600" />
            <input
              type="range"
              min={1}
              max={3}
              step={0.05}
              value={zoom}
              onChange={(e) => setZoom(Number(e.target.value))}
              className="h-2 w-full cursor-pointer accent-teal-600"
              aria-label="Nivel de zoom"
            />
          </label>

          {error && (
            <p className="rounded-lg bg-red-50 px-3 py-2 text-xs text-red-700">
              {error}
            </p>
          )}

          <div className="flex gap-2">
            <button
              type="button"
              onClick={onCancel}
              disabled={saving}
              className="flex-1 rounded-xl border border-slate-200 px-3 py-2.5 text-sm font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-50"
            >
              Cancelar
            </button>
            <button
              type="button"
              onClick={handleSave}
              disabled={saving || !croppedAreaPixels}
              className="flex flex-1 items-center justify-center gap-1.5 rounded-xl bg-teal-600 px-3 py-2.5 text-sm font-semibold text-white hover:bg-teal-700 disabled:opacity-50"
            >
              <Check className="h-4 w-4" />
              {saving ? 'Guardando...' : 'Usar recorte'}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
