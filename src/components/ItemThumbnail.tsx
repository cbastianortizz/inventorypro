import { useEffect, useState } from 'react';
import { getThumbnailObjectUrl } from '../cropper';

interface ItemThumbnailProps {
  blobKey?: string;
  nombre: string;
  sizeClass?: string;
}

export function ItemThumbnail({
  blobKey,
  nombre,
  sizeClass = 'h-11 w-11',
}: ItemThumbnailProps) {
  const [url, setUrl] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    let objectUrl: string | null = null;

    if (!blobKey) {
      setUrl(null);
      return;
    }

    getThumbnailObjectUrl(blobKey).then((resolved) => {
      if (!active) {
        if (resolved) URL.revokeObjectURL(resolved);
        return;
      }
      objectUrl = resolved;
      setUrl(resolved);
    });

    return () => {
      active = false;
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    };
  }, [blobKey]);

  if (url) {
    return (
      <img
        src={url}
        alt={nombre}
        className={`${sizeClass} shrink-0 rounded-xl border border-slate-200 object-cover`}
      />
    );
  }

  return (
    <div
      className={`${sizeClass} flex shrink-0 items-center justify-center rounded-xl bg-gradient-to-br from-teal-50 to-sky-100 text-xs font-bold text-teal-700`}
    >
      {nombre.trim().slice(0, 2).toUpperCase() || 'OB'}
    </div>
  );
}
