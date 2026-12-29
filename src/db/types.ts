export type ContainerTipo =
  | 'caja'
  | 'balde'
  | 'ubicacion'
  | 'estante'
  | 'bolsa'
  | 'cajon'
  | 'vehiculo'
  | 'otro';

export interface Container {
  id: string;
  nombre: string;
  tipo: ContainerTipo;
  tipoPersonalizado?: string;
  codigoQR: string;
  descripcionZona: string;
  parentContainerId: string | null;
  createdAt: number;
  updatedAt: number;
}

export interface CropBox {
  x: number;
  y: number;
  width: number;
  height: number;
}

export interface FotoRecortada {
  localPath: string;
  remoteUrl?: string;
  thumbnailBlobKey?: string;
  cropBox?: CropBox;
}

export interface BusquedaRapida {
  material: string;
  funcionalidad: string;
  color: string;
}

export interface Item {
  id: string;
  containerId: string;
  nombre: string;
  cantidad: number;
  fotoRecortada: FotoRecortada;
  etiquetas: string[];
  busquedaRapida: BusquedaRapida;
  searchIndex: string[];
  createdAt: number;
  updatedAt: number;
}

export interface CreateContainerInput {
  id?: string;
  nombre: string;
  tipo: ContainerTipo;
  tipoPersonalizado?: string;
  codigoQR?: string;
  descripcionZona?: string;
  parentContainerId?: string | null;
}

export interface UpdateContainerInput {
  nombre?: string;
  tipo?: ContainerTipo;
  tipoPersonalizado?: string;
  codigoQR?: string;
  descripcionZona?: string;
  parentContainerId?: string | null;
}

export interface CreateItemInput {
  id?: string;
  containerId: string;
  nombre: string;
  cantidad: number;
  fotoRecortada?: FotoRecortada;
  etiquetas?: string[];
  busquedaRapida: BusquedaRapida;
}

export interface UpdateItemInput {
  containerId?: string;
  nombre?: string;
  cantidad?: number;
  fotoRecortada?: FotoRecortada;
  etiquetas?: string[];
  busquedaRapida?: Partial<BusquedaRapida>;
}
