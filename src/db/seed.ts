import { db, type InventoryDatabase } from './database';
import { createContainer, createItem } from './repository';

export interface SeedResult {
  seeded: boolean;
  containersCount: number;
  itemsCount: number;
}

/**
 * Populates the database with 2 containers and 6 realistic items
 * only when both tables are completely empty.
 */
export async function seedInitialData(
  database: InventoryDatabase = db
): Promise<SeedResult> {
  const [existingContainers, existingItems] = await Promise.all([
    database.containers.count(),
    database.items.count(),
  ]);

  if (existingContainers > 0 || existingItems > 0) {
    return {
      seeded: false,
      containersCount: existingContainers,
      itemsCount: existingItems,
    };
  }

  const cajaHerramientasId = '11111111-1111-4111-8111-111111111101';
  const baldeElectricidadId = '11111111-1111-4111-8111-111111111102';

  await createContainer(
    {
      id: cajaHerramientasId,
      nombre: 'Caja Roja Herramientas',
      tipo: 'caja',
      codigoQR: `inv://c/${cajaHerramientasId}`,
      descripcionZona: 'Estante superior del garaje',
      parentContainerId: null,
    },
    database
  );

  await createContainer(
    {
      id: baldeElectricidadId,
      nombre: 'Balde Azul Electricidad',
      tipo: 'balde',
      codigoQR: `inv://c/${baldeElectricidadId}`,
      descripcionZona: 'Bajo la mesa de trabajo',
      parentContainerId: null,
    },
    database
  );

  await Promise.all([
    createItem(
      {
        containerId: cajaHerramientasId,
        nombre: 'Destornillador Phillips #2',
        cantidad: 2,
        etiquetas: ['herramienta', 'manual', 'taller'],
        busquedaRapida: {
          material: 'acero',
          funcionalidad: 'atornillar',
          color: 'rojo',
        },
      },
      database
    ),
    createItem(
      {
        containerId: cajaHerramientasId,
        nombre: 'Llave Inglesa Ajustable 10"',
        cantidad: 1,
        etiquetas: ['herramienta', 'plomeria', 'tuercas'],
        busquedaRapida: {
          material: 'acero',
          funcionalidad: 'ajustar',
          color: 'plateado',
        },
      },
      database
    ),
    createItem(
      {
        containerId: cajaHerramientasId,
        nombre: 'Cinta Métrica 5m',
        cantidad: 1,
        etiquetas: ['medicion', 'carpinteria'],
        busquedaRapida: {
          material: 'plastico',
          funcionalidad: 'medir',
          color: 'amarillo',
        },
      },
      database
    ),
    createItem(
      {
        containerId: baldeElectricidadId,
        nombre: 'Cinta Aislante Negra',
        cantidad: 4,
        etiquetas: ['electricidad', 'aislamiento', 'cables'],
        busquedaRapida: {
          material: 'pvc',
          funcionalidad: 'aislar',
          color: 'negro',
        },
      },
      database
    ),
    createItem(
      {
        containerId: baldeElectricidadId,
        nombre: 'Multímetro Digital',
        cantidad: 1,
        etiquetas: ['electricidad', 'diagnostico', 'voltaje'],
        busquedaRapida: {
          material: 'plastico',
          funcionalidad: 'medir',
          color: 'amarillo',
        },
      },
      database
    ),
    createItem(
      {
        containerId: baldeElectricidadId,
        nombre: 'Cable HDMI Trenzado 2m',
        cantidad: 3,
        etiquetas: ['cables', 'video', 'oficina'],
        busquedaRapida: {
          material: 'cobre',
          funcionalidad: 'conectar',
          color: 'negro',
        },
      },
      database
    ),
  ]);

  return {
    seeded: true,
    containersCount: 2,
    itemsCount: 6,
  };
}
