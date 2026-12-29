import 'fake-indexeddb/auto';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import {
  InventoryDatabase,
  clearDatabase,
  createContainer,
  createItem,
  deleteContainer,
  deleteItem,
  getContainerById,
  getContainerByQR,
  getItemById,
  listContainers,
  listItemsByContainer,
  seedInitialData,
  updateContainer,
  updateItem,
} from '../index';

describe('IndexedDB Repository & Seed', () => {
  let testDb: InventoryDatabase;

  beforeEach(() => {
    testDb = new InventoryDatabase(`InventoryProTest_${Math.random().toString(36).slice(2)}`);
  });

  afterEach(async () => {
    await clearDatabase(testDb);
    await testDb.delete();
  });

  it('realiza CRUD completo de Container y búsqueda por QR', async () => {
    const created = await createContainer(
      {
        nombre: 'Estante Garaje',
        tipo: 'estante',
        descripcionZona: 'Pared norte',
      },
      testDb
    );

    expect(created.id).toBeTruthy();
    expect(created.codigoQR).toBe(`inv://c/${created.id}`);
    expect(created.parentContainerId).toBeNull();

    const byId = await getContainerById(created.id, testDb);
    expect(byId?.nombre).toBe('Estante Garaje');

    const byQR = await getContainerByQR(created.codigoQR, testDb);
    expect(byQR?.id).toBe(created.id);

    const updated = await updateContainer(
      created.id,
      { nombre: 'Estante Principal', descripcionZona: 'Garaje fondo' },
      testDb
    );
    expect(updated.nombre).toBe('Estante Principal');
    expect(updated.updatedAt).toBeGreaterThanOrEqual(created.updatedAt);

    const list = await listContainers(testDb);
    expect(list).toHaveLength(1);

    await deleteContainer(created.id, testDb);
    expect(await getContainerById(created.id, testDb)).toBeUndefined();
  });

  it('realiza CRUD de Item recalculando searchIndex y updatedAt automáticamente', async () => {
    const container = await createContainer(
      { nombre: 'Caja Azul', tipo: 'caja' },
      testDb
    );

    const item = await createItem(
      {
        containerId: container.id,
        nombre: 'Taladro Percutor',
        cantidad: 1,
        etiquetas: ['#Eléctrica', 'Obra'],
        busquedaRapida: {
          material: 'Metal',
          funcionalidad: 'Perforar',
          color: 'Azul',
        },
      },
      testDb
    );

    expect(item.etiquetas).toEqual(['eléctrica', 'obra']);
    expect(item.searchIndex).toEqual(
      expect.arrayContaining(['taladro', 'percutor', 'electrica', 'obra', 'metal', 'perforar', 'azul'])
    );

    const beforeUpdate = item.updatedAt;
    await new Promise((r) => setTimeout(r, 5));

    const updated = await updateItem(
      item.id,
      {
        nombre: 'Taladro Inalámbrico',
        cantidad: 2,
        busquedaRapida: { color: 'Turquesa' },
      },
      testDb
    );

    expect(updated.cantidad).toBe(2);
    expect(updated.updatedAt).toBeGreaterThan(beforeUpdate);
    expect(updated.searchIndex).toContain('inalambrico');
    expect(updated.searchIndex).toContain('turquesa');
    expect(updated.searchIndex).not.toContain('percutor');

    const containerItems = await listItemsByContainer(container.id, testDb);
    expect(containerItems).toHaveLength(1);

    await deleteItem(item.id, testDb);
    expect(await getItemById(item.id, testDb)).toBeUndefined();
  });

  it('valida que la cantidad sea un entero >= 0', async () => {
    const container = await createContainer(
      { nombre: 'Caja', tipo: 'caja' },
      testDb
    );

    await expect(
      createItem(
        {
          containerId: container.id,
          nombre: 'Tornillos',
          cantidad: -1,
          busquedaRapida: { material: 'acero', funcionalidad: 'fijar', color: 'gris' },
        },
        testDb
      )
    ).rejects.toThrow();
  });

  it('carga el seed inicial (2 contenedores, 6 objetos) solo si la base está vacía', async () => {
    const first = await seedInitialData(testDb);
    expect(first).toEqual({
      seeded: true,
      containersCount: 2,
      itemsCount: 6,
    });

    const second = await seedInitialData(testDb);
    expect(second).toEqual({
      seeded: false,
      containersCount: 2,
      itemsCount: 6,
    });
  });
});
