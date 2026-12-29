import 'fake-indexeddb/auto';
import { afterEach, beforeEach, describe, expect, it } from 'vitest';
import {
  InventoryDatabase,
  clearDatabase,
  createContainer,
  createItem,
  seedInitialData,
} from '../../db';
import { getQuickFilterOptions, searchInventory } from '../index';

describe('Offline Search Engine', () => {
  let testDb: InventoryDatabase;

  beforeEach(async () => {
    testDb = new InventoryDatabase(`InventoryProSearchTest_${Math.random().toString(36).slice(2)}`);
    await seedInitialData(testDb);
  });

  afterEach(async () => {
    await clearDatabase(testDb);
    await testDb.delete();
  });

  it('filtra por texto libre y devuelve nombre y ruta del contenedor', async () => {
    const res = await searchInventory({ query: 'multimetro' }, testDb);

    expect(res.totalCount).toBe(1);
    expect(res.results[0].item.nombre).toBe('Multímetro Digital');
    expect(res.results[0].containerName).toBe('Balde Azul Electricidad');
    expect(res.results[0].containerPath).toBe('Balde Azul Electricidad');
    expect(res.durationMs).toBeLessThan(50);
  });

  it('combina texto libre, #etiquetas y filtros exactos de material, funcionalidad y color', async () => {
    const res = await searchInventory(
      {
        query: 'cinta #aislamiento',
        material: 'pvc',
        funcionalidad: 'aislar',
        color: 'negro',
      },
      testDb
    );

    expect(res.totalCount).toBe(1);
    expect(res.results[0].item.nombre).toBe('Cinta Aislante Negra');
  });

  it('resuelve la ruta jerárquica completa de contenedores anidados', async () => {
    const parent = await createContainer(
      { nombre: 'Bodega', tipo: 'ubicacion' },
      testDb
    );
    const child = await createContainer(
      { nombre: 'Caja Chica', tipo: 'caja', parentContainerId: parent.id },
      testDb
    );
    await createItem(
      {
        containerId: child.id,
        nombre: 'Fusible 10A',
        cantidad: 5,
        etiquetas: ['repuesto'],
        busquedaRapida: { material: 'vidrio', funcionalidad: 'proteger', color: 'transparente' },
      },
      testDb
    );

    const res = await searchInventory({ query: 'fusible' }, testDb);
    expect(res.totalCount).toBe(1);
    expect(res.results[0].containerName).toBe('Caja Chica');
    expect(res.results[0].containerPath).toBe('Bodega > Caja Chica');
  });

  it('extrae opciones únicas para filtros rápidos', async () => {
    const options = await getQuickFilterOptions(testDb);
    expect(options.materiales).toContain('acero');
    expect(options.funcionalidades).toContain('medir');
    expect(options.colores).toContain('amarillo');
    expect(options.etiquetas).toContain('electricidad');
  });
});
