import { db, type InventoryDatabase } from './database';
import { buildSearchIndex, normalizeTags } from './searchIndex';
import type {
  Container,
  CreateContainerInput,
  CreateItemInput,
  Item,
  UpdateContainerInput,
  UpdateItemInput,
} from './types';

export function generateUuidV4(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID();
  }
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0;
    const v = c === 'x' ? r : (r & 0x3) | 0x8;
    return v.toString(16);
  });
}

function assertValidCantidad(cantidad: number): number {
  if (!Number.isInteger(cantidad) || cantidad < 0) {
    throw new Error(`La cantidad debe ser un entero >= 0 (recibido: ${cantidad})`);
  }
  return cantidad;
}

/**
 * Recalculates searchIndex and updatedAt for an Item.
 */
export function recalculateItemMetadata(item: Item, now = Date.now()): Item {
  const etiquetas = normalizeTags(item.etiquetas);
  const busquedaRapida = {
    material: item.busquedaRapida.material.trim(),
    funcionalidad: item.busquedaRapida.funcionalidad.trim(),
    color: item.busquedaRapida.color.trim(),
  };

  return {
    ...item,
    etiquetas,
    busquedaRapida,
    searchIndex: buildSearchIndex({
      nombre: item.nombre,
      etiquetas,
      busquedaRapida,
    }),
    updatedAt: now,
  };
}

// --- Container CRUD ---

export async function createContainer(
  input: CreateContainerInput,
  database: InventoryDatabase = db
): Promise<Container> {
  const now = Date.now();
  const id = input.id ?? generateUuidV4();
  const customTipo =
    input.tipo === 'otro' ? input.tipoPersonalizado?.trim() : undefined;
  const container: Container = {
    id,
    nombre: input.nombre.trim(),
    tipo: input.tipo,
    ...(customTipo ? { tipoPersonalizado: customTipo } : {}),
    codigoQR: input.codigoQR?.trim() || `inv://c/${id}`,
    descripcionZona: input.descripcionZona?.trim() ?? '',
    parentContainerId: input.parentContainerId ?? null,
    createdAt: now,
    updatedAt: now,
  };

  await database.containers.add(container);
  return container;
}

export async function getContainerById(
  id: string,
  database: InventoryDatabase = db
): Promise<Container | undefined> {
  return database.containers.get(id);
}

export async function getContainerByQR(
  codigoQR: string,
  database: InventoryDatabase = db
): Promise<Container | undefined> {
  return database.containers.where('codigoQR').equals(codigoQR.trim()).first();
}

export async function listContainers(
  database: InventoryDatabase = db
): Promise<Container[]> {
  return database.containers.orderBy('nombre').toArray();
}

export async function updateContainer(
  id: string,
  patch: UpdateContainerInput,
  database: InventoryDatabase = db
): Promise<Container> {
  const existing = await database.containers.get(id);
  if (!existing) {
    throw new Error(`Contenedor no encontrado: ${id}`);
  }

  if (patch.parentContainerId === id) {
    throw new Error('Un contenedor no puede ser su propio padre');
  }

  const nextTipo = patch.tipo ?? existing.tipo;
  const nextCustomTipo =
    nextTipo === 'otro'
      ? patch.tipoPersonalizado !== undefined
        ? patch.tipoPersonalizado.trim()
        : existing.tipoPersonalizado
      : undefined;

  const updated: Container = {
    ...existing,
    nombre: patch.nombre !== undefined ? patch.nombre.trim() : existing.nombre,
    tipo: nextTipo,
    ...(nextCustomTipo ? { tipoPersonalizado: nextCustomTipo } : { tipoPersonalizado: undefined }),
    codigoQR: patch.codigoQR !== undefined ? patch.codigoQR.trim() : existing.codigoQR,
    descripcionZona:
      patch.descripcionZona !== undefined
        ? patch.descripcionZona.trim()
        : existing.descripcionZona,
    parentContainerId:
      patch.parentContainerId !== undefined
        ? patch.parentContainerId
        : existing.parentContainerId,
    updatedAt: Date.now(),
  };

  await database.containers.put(updated);
  return updated;
}

export async function deleteContainer(
  id: string,
  database: InventoryDatabase = db
): Promise<void> {
  await database.transaction('rw', database.containers, database.items, async () => {
    await database.items.where('containerId').equals(id).delete();
    await database.containers
      .where('parentContainerId')
      .equals(id)
      .modify({ parentContainerId: null, updatedAt: Date.now() });
    await database.containers.delete(id);
  });
}

// --- Item CRUD ---

export async function createItem(
  input: CreateItemInput,
  database: InventoryDatabase = db
): Promise<Item> {
  const container = await database.containers.get(input.containerId);
  if (!container) {
    throw new Error(`Contenedor destino no encontrado: ${input.containerId}`);
  }

  const now = Date.now();
  const baseItem: Item = {
    id: input.id ?? generateUuidV4(),
    containerId: input.containerId,
    nombre: input.nombre.trim(),
    cantidad: assertValidCantidad(input.cantidad),
    fotoRecortada: input.fotoRecortada ?? { localPath: '' },
    etiquetas: input.etiquetas ?? [],
    busquedaRapida: input.busquedaRapida,
    searchIndex: [],
    createdAt: now,
    updatedAt: now,
  };

  const prepared = recalculateItemMetadata(baseItem, now);
  await database.items.add(prepared);
  return prepared;
}

export async function getItemById(
  id: string,
  database: InventoryDatabase = db
): Promise<Item | undefined> {
  return database.items.get(id);
}

export async function listItems(database: InventoryDatabase = db): Promise<Item[]> {
  return database.items.orderBy('updatedAt').reverse().toArray();
}

export async function listItemsByContainer(
  containerId: string,
  database: InventoryDatabase = db
): Promise<Item[]> {
  return database.items.where('containerId').equals(containerId).toArray();
}

export async function updateItem(
  id: string,
  patch: UpdateItemInput,
  database: InventoryDatabase = db
): Promise<Item> {
  const existing = await database.items.get(id);
  if (!existing) {
    throw new Error(`Objeto no encontrado: ${id}`);
  }

  if (patch.containerId !== undefined && patch.containerId !== existing.containerId) {
    const targetContainer = await database.containers.get(patch.containerId);
    if (!targetContainer) {
      throw new Error(`Contenedor destino no encontrado: ${patch.containerId}`);
    }
  }

  const merged: Item = {
    ...existing,
    containerId: patch.containerId ?? existing.containerId,
    nombre: patch.nombre !== undefined ? patch.nombre.trim() : existing.nombre,
    cantidad:
      patch.cantidad !== undefined
        ? assertValidCantidad(patch.cantidad)
        : existing.cantidad,
    fotoRecortada: patch.fotoRecortada ?? existing.fotoRecortada,
    etiquetas: patch.etiquetas ?? existing.etiquetas,
    busquedaRapida: {
      ...existing.busquedaRapida,
      ...patch.busquedaRapida,
    },
  };

  const prepared = recalculateItemMetadata(merged, Date.now());
  await database.items.put(prepared);
  return prepared;
}

export async function deleteItem(
  id: string,
  database: InventoryDatabase = db
): Promise<void> {
  await database.items.delete(id);
}

export async function clearDatabase(database: InventoryDatabase = db): Promise<void> {
  await database.transaction('rw', database.containers, database.items, async () => {
    await database.items.clear();
    await database.containers.clear();
  });
}
