import 'fake-indexeddb/auto';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import {
  InventoryDatabase,
  clearDatabase,
  seedInitialData,
} from '../../db';
import {
  exportInventoryJson,
  importInventoryBackup,
  validateBackupPayload,
} from '../backup';

describe('Backup JSON export/import', () => {
  let testDb: InventoryDatabase;

  beforeEach(async () => {
    testDb = new InventoryDatabase(
      `InventoryProBackupTest_${Math.random().toString(36).slice(2)}`
    );
    await seedInitialData(testDb);
  });

  afterEach(async () => {
    await clearDatabase(testDb);
    await testDb.delete();
  });

  it('exporta e importa en modo replace recalculando searchIndex', async () => {
    const payload = await exportInventoryJson(testDb);
    expect(payload.containers).toHaveLength(2);
    expect(payload.items).toHaveLength(6);

    // Clear searchIndex in exported payload to verify import recalculates it
    const stripped = {
      ...payload,
      items: payload.items.map((it) => ({ ...it, searchIndex: [] })),
    };

    const result = await importInventoryBackup(stripped, 'replace', testDb);
    expect(result).toEqual({ containersCount: 2, itemsCount: 6 });

    const reloadedItems = await testDb.items.toArray();
    expect(reloadedItems.every((it) => it.searchIndex.length > 0)).toBe(true);
  });

  it('rechaza respaldos con estructura inválida', () => {
    expect(() => validateBackupPayload({})).toThrow();
    expect(() =>
      validateBackupPayload({
        containers: [{ id: '1', nombre: 'X', tipo: 'invalido', codigoQR: 'q' }],
        items: [],
      })
    ).toThrow();
  });
});
