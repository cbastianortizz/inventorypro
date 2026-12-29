const MEDIA_DB_NAME = 'InventoryProMediaDB';
const MEDIA_STORE_NAME = 'thumbnails';
const OPFS_DIR_NAME = 'inventorypro-thumbnails';

function openMediaDb(): Promise<IDBDatabase> {
  return new Promise((resolve, reject) => {
    const request = indexedDB.open(MEDIA_DB_NAME, 1);
    request.onupgradeneeded = () => {
      const db = request.result;
      if (!db.objectStoreNames.contains(MEDIA_STORE_NAME)) {
        db.createObjectStore(MEDIA_STORE_NAME);
      }
    };
    request.onsuccess = () => resolve(request.result);
    request.onerror = () => reject(request.error);
  });
}

async function tryGetOpfsDir(): Promise<FileSystemDirectoryHandle | null> {
  try {
    if (
      typeof navigator !== 'undefined' &&
      navigator.storage &&
      typeof navigator.storage.getDirectory === 'function'
    ) {
      const root = await navigator.storage.getDirectory();
      return await root.getDirectoryHandle(OPFS_DIR_NAME, { create: true });
    }
  } catch {
    // OPFS not available or blocked; fallback to IndexedDB
  }
  return null;
}

export function createThumbnailKey(prefix = 'thumb'): string {
  const uid =
    typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function'
      ? crypto.randomUUID()
      : `${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;
  return `${prefix}-${uid}`;
}

export async function saveThumbnailBlob(key: string, blob: Blob): Promise<void> {
  const opfsDir = await tryGetOpfsDir();
  if (opfsDir) {
    try {
      const fileHandle = await opfsDir.getFileHandle(key, { create: true });
      const writable = await fileHandle.createWritable();
      await writable.write(blob);
      await writable.close();
      return;
    } catch {
      // Fallback to IndexedDB if OPFS write fails
    }
  }

  const db = await openMediaDb();
  await new Promise<void>((resolve, reject) => {
    const tx = db.transaction(MEDIA_STORE_NAME, 'readwrite');
    tx.objectStore(MEDIA_STORE_NAME).put(blob, key);
    tx.oncomplete = () => resolve();
    tx.onerror = () => reject(tx.error);
  });
}

export async function getThumbnailBlob(key: string): Promise<Blob | null> {
  if (!key) return null;

  const opfsDir = await tryGetOpfsDir();
  if (opfsDir) {
    try {
      const fileHandle = await opfsDir.getFileHandle(key);
      return await fileHandle.getFile();
    } catch {
      // Not in OPFS or unavailable; check IndexedDB
    }
  }

  const db = await openMediaDb();
  return new Promise<Blob | null>((resolve, reject) => {
    const tx = db.transaction(MEDIA_STORE_NAME, 'readonly');
    const req = tx.objectStore(MEDIA_STORE_NAME).get(key);
    req.onsuccess = () => resolve((req.result as Blob | undefined) ?? null);
    req.onerror = () => reject(req.error);
  });
}

export async function getThumbnailObjectUrl(key: string): Promise<string | null> {
  const blob = await getThumbnailBlob(key);
  if (!blob) return null;
  return URL.createObjectURL(blob);
}

export async function deleteThumbnailBlob(key: string): Promise<void> {
  if (!key) return;

  const opfsDir = await tryGetOpfsDir();
  if (opfsDir) {
    try {
      await opfsDir.removeEntry(key);
    } catch {
      // Ignore if not present in OPFS
    }
  }

  const db = await openMediaDb();
  await new Promise<void>((resolve, reject) => {
    const tx = db.transaction(MEDIA_STORE_NAME, 'readwrite');
    tx.objectStore(MEDIA_STORE_NAME).delete(key);
    tx.oncomplete = () => resolve();
    tx.onerror = () => reject(tx.error);
  });
}
