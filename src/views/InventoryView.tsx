import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  Box,
  ChevronRight,
  FolderPlus,
  Minus,
  PackageOpen,
  Pencil,
  Plus,
  QrCode,
} from 'lucide-react';
import {
  CONTAINER_TYPE_OPTIONS,
  createContainer,
  getContainerTypeLabel,
  listContainers,
  listItems,
  updateItem,
  type Container,
  type ContainerTipo,
  type Item,
} from '../db';
import { QrLabelGenerator } from '../scanner';
import { addHistoryEntry } from '../services';
import { ItemThumbnail } from '../components';

interface InventoryViewProps {
  refreshToken: number;
  selectedContainerId: string | null;
  onSelectContainer: (id: string | null) => void;
  onAddItemInContainer: (containerId: string) => void;
  onEditItem: (item: Item) => void;
  onDataChanged: () => void;
}

interface ContainerNode {
  container: Container;
  depth: number;
}

function buildHierarchyList(containers: Container[]): ContainerNode[] {
  const byParent = new Map<string | null, Container[]>();
  const idSet = new Set(containers.map((c) => c.id));

  for (const c of containers) {
    const parentKey =
      c.parentContainerId && idSet.has(c.parentContainerId)
        ? c.parentContainerId
        : null;
    const list = byParent.get(parentKey) ?? [];
    list.push(c);
    byParent.set(parentKey, list);
  }

  const ordered: ContainerNode[] = [];
  const visited = new Set<string>();

  const walk = (parentId: string | null, depth: number) => {
    const children = byParent.get(parentId) ?? [];
    for (const child of children) {
      if (visited.has(child.id)) continue;
      visited.add(child.id);
      ordered.push({ container: child, depth });
      walk(child.id, depth + 1);
    }
  };

  walk(null, 0);
  return ordered;
}

export function InventoryView({
  refreshToken,
  selectedContainerId,
  onSelectContainer,
  onAddItemInContainer,
  onEditItem,
  onDataChanged,
}: InventoryViewProps) {
  const [containers, setContainers] = useState<Container[]>([]);
  const [items, setItems] = useState<Item[]>([]);
  const [qrContainer, setQrContainer] = useState<Container | null>(null);

  // New container form
  const [showNewForm, setShowNewForm] = useState(false);
  const [nombre, setNombre] = useState('');
  const [tipo, setTipo] = useState<ContainerTipo>('caja');
  const [tipoPersonalizado, setTipoPersonalizado] = useState('');
  const [zona, setZona] = useState('');
  const [parentId, setParentId] = useState<string>('');

  const loadAll = useCallback(async () => {
    const [cList, iList] = await Promise.all([listContainers(), listItems()]);
    setContainers(cList);
    setItems(iList);
  }, []);

  useEffect(() => {
    void loadAll();
  }, [loadAll, refreshToken]);

  const hierarchy = useMemo(() => buildHierarchyList(containers), [containers]);

  const statsByContainer = useMemo(() => {
    const map = new Map<string, { count: number; units: number }>();
    for (const item of items) {
      const current = map.get(item.containerId) ?? { count: 0, units: 0 };
      current.count += 1;
      current.units += item.cantidad;
      map.set(item.containerId, current);
    }
    return map;
  }, [items]);

  const activeContainer = useMemo(
    () => containers.find((c) => c.id === selectedContainerId) ?? null,
    [containers, selectedContainerId]
  );

  const activeItems = useMemo(
    () =>
      selectedContainerId
        ? items.filter((it) => it.containerId === selectedContainerId)
        : [],
    [items, selectedContainerId]
  );

  const handleCreateContainer = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!nombre.trim()) return;
    if (tipo === 'otro' && !tipoPersonalizado.trim()) return;

    const created = await createContainer({
      nombre,
      tipo,
      tipoPersonalizado: tipo === 'otro' ? tipoPersonalizado : undefined,
      descripcionZona: zona,
      parentContainerId: parentId || null,
    });
    const label = getContainerTypeLabel(
      created.tipo,
      created.tipoPersonalizado
    );
    addHistoryEntry({
      type: 'container_created',
      title: created.nombre,
      subtitle: `Contenedor creado (${label})`,
      containerId: created.id,
      codigoQR: created.codigoQR,
    });
    setNombre('');
    setTipoPersonalizado('');
    setZona('');
    setParentId('');
    setShowNewForm(false);
    onDataChanged();
  };

  const handleAdjustQty = async (item: Item, delta: number) => {
    const nextQty = Math.max(0, item.cantidad + delta);
    if (nextQty === item.cantidad) return;
    const updated = await updateItem(item.id, { cantidad: nextQty });
    addHistoryEntry({
      type: 'item_updated',
      title: updated.nombre,
      subtitle: `Stock ajustado a ${updated.cantidad}`,
      containerId: updated.containerId,
      itemId: updated.id,
      stockInfo: `${updated.cantidad} uds`,
    });
    onDataChanged();
  };

  return (
    <div className="space-y-3 pb-4">
      <div className="flex items-center justify-between">
        <div>
          <h2 className="text-base font-bold text-slate-900">
            Contenedores y Stock
          </h2>
          <p className="text-xs text-slate-500">
            {containers.length} contenedores · {items.length} artículos
          </p>
        </div>
        <button
          type="button"
          onClick={() => setShowNewForm((v) => !v)}
          className="inline-flex items-center gap-1.5 rounded-xl bg-teal-600 px-3 py-2 text-xs font-semibold text-white hover:bg-teal-700"
        >
          <FolderPlus className="h-3.5 w-3.5" />
          Nuevo
        </button>
      </div>

      {showNewForm && (
        <form
          onSubmit={handleCreateContainer}
          className="space-y-2.5 rounded-2xl border border-teal-200 bg-white p-3.5 shadow-xs"
        >
          <input
            type="text"
            required
            value={nombre}
            onChange={(e) => setNombre(e.target.value)}
            placeholder="Nombre (ej. Caja Azul)"
            className="w-full rounded-xl border border-slate-200 px-3 py-2 text-xs focus:border-teal-500 focus:outline-none"
          />
          <div className="grid grid-cols-2 gap-2">
            <select
              value={tipo}
              onChange={(e) => setTipo(e.target.value as ContainerTipo)}
              className="rounded-xl border border-slate-200 bg-white px-2.5 py-2 text-xs"
            >
              {CONTAINER_TYPE_OPTIONS.map((opt) => (
                <option key={opt.value} value={opt.value}>
                  {opt.label}
                </option>
              ))}
            </select>
            <input
              type="text"
              value={zona}
              onChange={(e) => setZona(e.target.value)}
              placeholder="Zona / Estante"
              className="rounded-xl border border-slate-200 px-2.5 py-2 text-xs"
            />
          </div>
          {tipo === 'otro' && (
            <input
              type="text"
              required
              maxLength={40}
              value={tipoPersonalizado}
              onChange={(e) => setTipoPersonalizado(e.target.value)}
              placeholder="Nombre del tipo personalizado *"
              className="w-full rounded-xl border border-teal-300 px-3 py-2 text-xs focus:border-teal-500 focus:outline-none"
            />
          )}
          <select
            value={parentId}
            onChange={(e) => setParentId(e.target.value)}
            className="w-full rounded-xl border border-slate-200 bg-white px-2.5 py-2 text-xs"
          >
            <option value="">Sin contenedor padre (raíz)</option>
            {containers.map((c) => (
              <option key={c.id} value={c.id}>
                Dentro de: {c.nombre}
              </option>
            ))}
          </select>
          <div className="flex gap-2">
            <button
              type="button"
              onClick={() => setShowNewForm(false)}
              className="flex-1 rounded-xl border border-slate-200 py-2 text-xs font-medium text-slate-600"
            >
              Cancelar
            </button>
            <button
              type="submit"
              className="flex-1 rounded-xl bg-teal-600 py-2 text-xs font-semibold text-white"
            >
              Crear contenedor
            </button>
          </div>
        </form>
      )}

      {qrContainer && (
        <QrLabelGenerator
          container={qrContainer}
          onClose={() => setQrContainer(null)}
        />
      )}

      {/* Selected Container Detail */}
      {activeContainer && (
        <section className="space-y-2.5 rounded-2xl border border-sky-200 bg-white p-3.5 shadow-xs">
          <div className="flex items-start justify-between gap-2">
            <div>
              <button
                type="button"
                onClick={() => onSelectContainer(null)}
                className="text-[11px] font-semibold text-sky-600 hover:underline"
              >
                ← Todos los contenedores
              </button>
              <h3 className="mt-0.5 text-sm font-bold text-slate-900">
                {activeContainer.nombre}
              </h3>
              <p className="text-[11px] text-slate-500">
                {getContainerTypeLabel(
                  activeContainer.tipo,
                  activeContainer.tipoPersonalizado
                ).toUpperCase()}
                {activeContainer.descripcionZona
                  ? ` · ${activeContainer.descripcionZona}`
                  : ''}
              </p>
            </div>
            <div className="flex gap-1.5">
              <button
                type="button"
                onClick={() => setQrContainer(activeContainer)}
                className="rounded-xl border border-slate-200 p-2 text-teal-700 hover:bg-teal-50"
                aria-label="Abrir etiqueta QR"
              >
                <QrCode className="h-4 w-4" />
              </button>
              <button
                type="button"
                onClick={() => onAddItemInContainer(activeContainer.id)}
                className="rounded-xl bg-sky-600 px-3 py-1.5 text-xs font-semibold text-white hover:bg-sky-700"
              >
                + Objeto
              </button>
            </div>
          </div>

          {activeItems.length === 0 ? (
            <div className="rounded-xl bg-slate-50 py-6 text-center">
              <PackageOpen className="mx-auto h-6 w-6 text-slate-300" />
              <p className="mt-1.5 text-xs text-slate-500">
                Esta caja está vacía. Añade tu primer artículo.
              </p>
            </div>
          ) : (
            <ul className="space-y-2">
              {activeItems.map((item) => (
                <li
                  key={item.id}
                  className="flex items-center justify-between gap-2 rounded-xl border border-slate-100 bg-slate-50/70 p-2.5"
                >
                  <div className="flex min-w-0 items-center gap-2.5">
                    <ItemThumbnail
                      blobKey={item.fotoRecortada.thumbnailBlobKey}
                      nombre={item.nombre}
                    />
                    <div className="min-w-0">
                      <p className="truncate text-xs font-bold text-slate-900">
                        {item.nombre}
                      </p>
                      <p className="truncate text-[11px] text-slate-500">
                        {[
                          item.busquedaRapida.material,
                          item.busquedaRapida.color,
                          ...item.etiquetas.map((t) => `#${t}`),
                        ]
                          .filter(Boolean)
                          .join(' · ')}
                      </p>
                    </div>
                  </div>
                  <div className="flex shrink-0 items-center gap-1">
                    <button
                      type="button"
                      onClick={() => handleAdjustQty(item, -1)}
                      disabled={item.cantidad <= 0}
                      className="flex h-7 w-7 items-center justify-center rounded-lg border border-slate-200 bg-white text-slate-700 disabled:opacity-40"
                      aria-label={`Restar ${item.nombre}`}
                    >
                      <Minus className="h-3 w-3" />
                    </button>
                    <span className="w-6 text-center text-xs font-bold text-slate-900">
                      {item.cantidad}
                    </span>
                    <button
                      type="button"
                      onClick={() => handleAdjustQty(item, 1)}
                      className="flex h-7 w-7 items-center justify-center rounded-lg bg-teal-600 text-white"
                      aria-label={`Sumar ${item.nombre}`}
                    >
                      <Plus className="h-3 w-3" />
                    </button>
                    <button
                      type="button"
                      onClick={() => onEditItem(item)}
                      className="ml-0.5 rounded-lg p-1.5 text-slate-400 hover:bg-slate-200/60 hover:text-slate-700"
                      aria-label={`Editar ${item.nombre}`}
                    >
                      <Pencil className="h-3.5 w-3.5" />
                    </button>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </section>
      )}

      {/* Hierarchy Tree */}
      {hierarchy.length === 0 ? (
        <div className="rounded-2xl border border-dashed border-slate-300 bg-white py-10 text-center">
          <Box className="mx-auto h-8 w-8 text-slate-300" />
          <p className="mt-2 text-xs font-medium text-slate-500">
            No hay contenedores registrados todavía.
          </p>
        </div>
      ) : (
        <ul className="space-y-2">
          {hierarchy.map(({ container, depth }) => {
            const stats = statsByContainer.get(container.id) ?? {
              count: 0,
              units: 0,
            };
            const isSelected = container.id === selectedContainerId;

            return (
              <li
                key={container.id}
                style={{ marginLeft: `${Math.min(depth, 3) * 14}px` }}
                className={`flex items-center justify-between gap-2 rounded-2xl border bg-white p-3 shadow-2xs transition ${
                  isSelected
                    ? 'border-teal-500 ring-1 ring-teal-500/30'
                    : 'border-slate-200 hover:border-teal-300'
                }`}
              >
                <button
                  type="button"
                  onClick={() =>
                    onSelectContainer(isSelected ? null : container.id)
                  }
                  className="flex min-w-0 flex-1 items-center gap-2.5 text-left"
                >
                  <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-teal-50 text-teal-700">
                    <Box className="h-4 w-4" />
                  </div>
                  <div className="min-w-0">
                    <p className="truncate text-xs font-bold text-slate-900">
                      {container.nombre}
                    </p>
                    <p className="truncate text-[11px] text-slate-500">
                      {getContainerTypeLabel(
                        container.tipo,
                        container.tipoPersonalizado
                      )}{' '}
                      · {stats.count} art. ({stats.units} uds)
                    </p>
                  </div>
                </button>

                <div className="flex shrink-0 items-center gap-1">
                  <button
                    type="button"
                    onClick={() => setQrContainer(container)}
                    className="rounded-lg p-1.5 text-slate-500 hover:bg-teal-50 hover:text-teal-700"
                    aria-label={`Etiqueta QR de ${container.nombre}`}
                  >
                    <QrCode className="h-4 w-4" />
                  </button>
                  <button
                    type="button"
                    onClick={() =>
                      onSelectContainer(isSelected ? null : container.id)
                    }
                    className="rounded-lg p-1 text-slate-400"
                    aria-label={`Abrir ${container.nombre}`}
                  >
                    <ChevronRight className="h-4 w-4" />
                  </button>
                </div>
              </li>
            );
          })}
        </ul>
      )}
    </div>
  );
}
