import 'fake-indexeddb/auto';
import { describe, expect, it } from 'vitest';
import {
  createThumbnailKey,
  deleteThumbnailBlob,
  getThumbnailBlob,
  saveThumbnailBlob,
} from '../mediaStorage';

describe('mediaStorage', () => {
  it('guarda, recupera y elimina blobs de miniaturas en IndexedDB', async () => {
    const key = createThumbnailKey('test');
    const blob = new Blob(['webp-mock-data'], { type: 'image/webp' });

    await saveThumbnailBlob(key, blob);
    const loaded = await getThumbnailBlob(key);

    expect(loaded).not.toBeNull();
    expect(loaded?.size).toBe(blob.size);

    await deleteThumbnailBlob(key);
    const afterDelete = await getThumbnailBlob(key);
    expect(afterDelete).toBeNull();
  });
});
