import type { ContainerTipo } from './types';

export interface ContainerTypeOption {
  value: ContainerTipo;
  label: string;
}

export const CONTAINER_TYPE_OPTIONS: ContainerTypeOption[] = [
  { value: 'caja', label: 'Caja' },
  { value: 'balde', label: 'Balde' },
  { value: 'estante', label: 'Estante' },
  { value: 'ubicacion', label: 'Ubicación' },
  { value: 'bolsa', label: 'Bolsa / Maleta' },
  { value: 'cajon', label: 'Cajón / Gaveta' },
  { value: 'vehiculo', label: 'Vehículo / Baúl' },
  { value: 'otro', label: 'Otro' },
];

const LABEL_MAP = new Map<ContainerTipo, string>(
  CONTAINER_TYPE_OPTIONS.map((o) => [o.value, o.label])
);

export function getContainerTypeLabel(
  tipo: ContainerTipo,
  tipoPersonalizado?: string
): string {
  if (tipo === 'otro' && tipoPersonalizado?.trim()) {
    return tipoPersonalizado.trim();
  }
  return LABEL_MAP.get(tipo) ?? tipo;
}
