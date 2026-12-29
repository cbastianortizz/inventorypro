import Dexie, { type EntityTable } from 'dexie';
import type { Container, Item } from './types';

export class InventoryDatabase extends Dexie {
  containers!: EntityTable<Container, 'id'>;
  items!: EntityTable<Item, 'id'>;

  constructor(name = 'InventoryProDB') {
    super(name);
    this.version(1).stores({
      containers: 'id, nombre, tipo, codigoQR, parentContainerId, updatedAt',
      items:
        'id, containerId, nombre, *etiquetas, *searchIndex, busquedaRapida.material, busquedaRapida.funcionalidad, busquedaRapida.color, updatedAt',
    });
  }
}

export const db = new InventoryDatabase();
