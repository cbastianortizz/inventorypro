import {
  db,
  recalculateItemMetadata,
  type Container,
  type ContainerTipo,
  type InventoryDatabase,
  type Item,
} from '../db';

export interface InventoryBackupPayload {
  version: 1;
  app: 'InventoryPro';
  exportedAt: number;
  containers: Container[];
  items: Item[];
}

const VALID_CONTAINER_TIPOS = new Set<ContainerTipo>([
  'caja',
  'balde',
  'ubicacion',
  'estante',
  'bolsa',
  'cajon',
  'vehiculo',
  'otro',
]);

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function assertString(value: unknown, field: string): string {
  if (typeof value !== 'string') {
    throw new Error(`Campo inválido "${field}": se esperaba texto`);
  }
  return value;
}

function validateContainer(raw: unknown, index: number): Container {
  if (!isRecord(raw)) {
    throw new Error(`Contenedor #${index + 1} no es un objeto válido`);
  }
  const id = assertString(raw.id, `containers[${index}].id`);
  const nombre = assertString(raw.nombre, `containers[${index}].nombre`);
  const tipo = assertString(raw.tipo, `containers[${index}].tipo`) as ContainerTipo;
  if (!VALID_CONTAINER_TIPOS.has(tipo)) {
    throw new Error(`Tipo de contenedor inválido en #${index + 1}: ${tipo}`);
  }
  const codigoQR = assertString(raw.codigoQR, `containers[${index}].codigoQR`);
  const descripcionZona =
    typeof raw.descripcionZona === 'string' ? raw.descripcionZona : '';
  const parentContainerId =
    raw.parentContainerId === null || typeof raw.parentContainerId === 'string'
      ? raw.parentContainerId
      : null;

  const tipoPersonalizado =
    tipo === 'otro' && typeof raw.tipoPersonalizado === 'string'
      ? raw.tipoPersonalizado.trim()
      : undefined;

  const now = Date.now();
  return {
    id,
    nombre,
    tipo,
    ...(tipoPersonalizado ? { tipoPersonalizado } : {}),
    codigoQR,
    descripcionZona,
    parentContainerId,
    createdAt: typeof raw.createdAt === 'number' ? raw.createdAt : now,
    updatedAt: typeof raw.updatedAt === 'number' ? raw.updatedAt : now,
  };
}

function validateItem(raw: unknown, index: number): Item {
  if (!isRecord(raw)) {
    throw new Error(`Objeto #${index + 1} no es un objeto válido`);
  }
  const id = assertString(raw.id, `items[${index}].id`);
  const containerId = assertString(raw.containerId, `items[${index}].containerId`);
  const nombre = assertString(raw.nombre, `items[${index}].nombre`);

  if (
    typeof raw.cantidad !== 'number' ||
    !Number.isInteger(raw.cantidad) ||
    raw.cantidad < 0
  ) {
    throw new Error(
      `Cantidad inválida en items[${index}]: debe ser un entero >= 0`
    );
  }

  const rawFoto = isRecord(raw.fotoRecortada) ? raw.fotoRecortada : {};
  const fotoRecortada: Item['fotoRecortada'] = {
    localPath: typeof rawFoto.localPath === 'string' ? rawFoto.localPath : '',
    ...(typeof rawFoto.remoteUrl === 'string'
      ? { remoteUrl: rawFoto.remoteUrl }
      : {}),
    ...(typeof rawFoto.thumbnailBlobKey === 'string'
      ? { thumbnailBlobKey: rawFoto.thumbnailBlobKey }
      : {}),
    ...(isRecord(rawFoto.cropBox)
      ? {
          cropBox: {
            x: Number(rawFoto.cropBox.x) || 0,
            y: Number(rawFoto.cropBox.y) || 0,
            width: Number(rawFoto.cropBox.width) || 0,
            height: Number(rawFoto.cropBox.height) || 0,
          },
        }
      : {}),
  };

  const etiquetas = Array.isArray(raw.etiquetas)
    ? raw.etiquetas.filter((t): t is string => typeof t === 'string')
    : [];

  const rawRapida = isRecord(raw.busquedaRapida) ? raw.busquedaRapida : {};
  const busquedaRapida = {
    material: typeof rawRapida.material === 'string' ? rawRapida.material : '',
    funcionalidad:
      typeof rawRapida.funcionalidad === 'string' ? rawRapida.funcionalidad : '',
    color: typeof rawRapida.color === 'string' ? rawRapida.color : '',
  };

  const now = Date.now();
  return recalculateItemMetadata(
    {
      id,
      containerId,
      nombre,
      cantidad: raw.cantidad,
      fotoRecortada,
      etiquetas,
      busquedaRapida,
      searchIndex: [],
      createdAt: typeof raw.createdAt === 'number' ? raw.createdAt : now,
      updatedAt: typeof raw.updatedAt === 'number' ? raw.updatedAt : now,
    },
    now
  );
}

export function validateBackupPayload(raw: unknown): InventoryBackupPayload {
  if (!isRecord(raw)) {
    throw new Error('El archivo JSON no tiene un formato de respaldo válido');
  }
  if (!Array.isArray(raw.containers) || !Array.isArray(raw.items)) {
    throw new Error('El respaldo debe contener los arreglos "containers" e "items"');
  }

  const containers = raw.containers.map((c, idx) => validateContainer(c, idx));
  const items = raw.items.map((it, idx) => validateItem(it, idx));

  return {
    version: 1,
    app: 'InventoryPro',
    exportedAt: typeof raw.exportedAt === 'number' ? raw.exportedAt : Date.now(),
    containers,
    items,
  };
}

export async function exportInventoryJson(
  database: InventoryDatabase = db
): Promise<InventoryBackupPayload> {
  const [containers, items] = await Promise.all([
    database.containers.toArray(),
    database.items.toArray(),
  ]);

  return {
    version: 1,
    app: 'InventoryPro',
    exportedAt: Date.now(),
    containers,
    items,
  };
}

export async function downloadInventoryBackup(
  database: InventoryDatabase = db
): Promise<InventoryBackupPayload> {
  const payload = await exportInventoryJson(database);
  const json = JSON.stringify(payload, null, 2);
  const blob = new Blob([json], { type: 'application/json' });
  const url = URL.createObjectURL(blob);

  const dateTag = new Date(payload.exportedAt).toISOString().slice(0, 10);
  const link = document.createElement('a');
  link.href = url;
  link.download = `inventorypro-backup-${dateTag}.json`;
  link.click();

  setTimeout(() => URL.revokeObjectURL(url), 1000);
  return payload;
}

export async function importInventoryBackup(
  raw: unknown,
  mode: 'replace' | 'merge',
  database: InventoryDatabase = db
): Promise<{ containersCount: number; itemsCount: number }> {
  const payload = validateBackupPayload(raw);

  await database.transaction('rw', database.containers, database.items, async () => {
    if (mode === 'replace') {
      await database.items.clear();
      await database.containers.clear();
    }

    if (payload.containers.length > 0) {
      await database.containers.bulkPut(payload.containers);
    }
    if (payload.items.length > 0) {
      await database.items.bulkPut(payload.items);
    }
  });

  return {
    containersCount: payload.containers.length,
    itemsCount: payload.items.length,
  };
}
