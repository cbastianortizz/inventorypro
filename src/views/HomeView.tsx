import { useCallback, useEffect, useState } from 'react';
import {
  Clock,
  Layers,
  Minus,
  PackagePlus,
  Pencil,
  Plus,
  QrCode,
  Search,
  SlidersHorizontal,
  X,
} from 'lucide-react';
import {
  updateItem,
  type Container,
  type Item,
} from '../db';
import {
  getQuickFilterOptions,
  searchInventory,
  type QuickFilterOptions,
  type SearchResultItem,
} from '../search';
import { QrScanner } from '../scanner';
import { addHistoryEntry, type HistoryEntry } from '../services';
import { ItemThumbnail } from '../components';

interface HomeViewProps {
  refreshToken: number;
  lastScan: HistoryEntry | null;
  scannerPaused: boolean;
  onScanCode: (code: string) => void;
  onOpenAddItem: () => void;
  onEditItem: (item: Item) => void;
  onOpenAllStock: () => void;
  onOpenHistory: () => void;
  onOpenContainerById: (containerId: string) => void;
  onDataChanged: () => void;
}

export function HomeView({
  refreshToken,
  lastScan,
  scannerPaused,
  onScanCode,
  onOpenAddItem,
  onEditItem,
  onOpenAllStock,
  onOpenHistory,
  onOpenContainerById,
  onDataChanged,
}: HomeViewProps) {
  const [query, setQuery] = useState('');
  const [showFilters, setShowFilters] = useState(false);
  const [material, setMaterial] = useState('');
  const [funcionalidad, setFuncionalidad] = useState('');
  const [color, setColor] = useState('');
  const [filterOptions, setFilterOptions] = useState<QuickFilterOptions>({
    materiales: [],
    funcionalidades: [],
    colores: [],
    etiquetas: [],
  });
  const [results, setResults] = useState<SearchResultItem[]>([]);
  const [searchMs, setSearchMs] = useState<number | null>(null);

  const hasActiveSearch = Boolean(
    query.trim() || material || funcionalidad || color
  );

  const loadOptions = useCallback(async () => {
    const opts = await getQuickFilterOptions();
    setFilterOptions(opts);
  }, []);

  useEffect(() => {
    void loadOptions();
  }, [loadOptions, refreshToken]);

  useEffect(() => {
    if (!hasActiveSearch) {
      setResults([]);
      setSearchMs(null);
      return;
    }

    let active = true;
    searchInventory({
      query: query.trim() || undefined,
      material: material || undefined,
      funcionalidad: funcionalidad || undefined,
      color: color || undefined,
    }).then((res) => {
      if (!active) return;
      setResults(res.results);
      setSearchMs(res.durationMs);
    });

    return () => {
      active = false;
    };
  }, [query, material, funcionalidad, color, hasActiveSearch, refreshToken]);

  const handleQuickAdjust = async (item: Item, delta: number) => {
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

  const clearFilters = () => {
    setQuery('');
    setMaterial('');
    setFuncionalidad('');
    setColor('');
  };

  return (
    <div className="flex flex-col gap-3.5 pb-4">
      {/* Search bar + quick filter toggle */}
      <div className="space-y-2">
        <div className="flex items-center gap-2">
          <div className="relative flex-1">
            <Search className="pointer-events-none absolute top-1/2 left-3 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              type="search"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Buscar objeto, #etiqueta o ID..."
              className="w-full rounded-2xl border border-slate-200 bg-white py-2.5 pr-8 pl-9 text-sm text-slate-900 shadow-2xs placeholder:text-slate-400 focus:border-teal-500 focus:outline-none"
            />
            {query && (
              <button
                type="button"
                onClick={() => setQuery('')}
                className="absolute top-1/2 right-2.5 -translate-y-1/2 rounded-full p-0.5 text-slate-400 hover:bg-slate-100"
                aria-label="Limpiar búsqueda"
              >
                <X className="h-3.5 w-3.5" />
              </button>
            )}
          </div>
          <button
            type="button"
            onClick={() => setShowFilters((v) => !v)}
            className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-2xl border transition ${
              showFilters || material || funcionalidad || color
                ? 'border-teal-500 bg-teal-50 text-teal-700'
                : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
            }`}
            aria-label="Filtros rápidos"
          >
            <SlidersHorizontal className="h-4 w-4" />
          </button>
        </div>

        {showFilters && (
          <div className="grid grid-cols-3 gap-2 rounded-2xl border border-slate-200 bg-white p-2.5 shadow-xs">
            <select
              value={material}
              onChange={(e) => setMaterial(e.target.value)}
              aria-label="Filtrar por material"
              className="rounded-xl border border-slate-200 bg-slate-50 px-2 py-1.5 text-xs text-slate-700 focus:border-teal-500 focus:outline-none"
            >
              <option value="">Material</option>
              {filterOptions.materiales.map((m) => (
                <option key={m} value={m}>
                  {m}
                </option>
              ))}
            </select>
            <select
              value={funcionalidad}
              onChange={(e) => setFuncionalidad(e.target.value)}
              aria-label="Filtrar por funcionalidad"
              className="rounded-xl border border-slate-200 bg-slate-50 px-2 py-1.5 text-xs text-slate-700 focus:border-teal-500 focus:outline-none"
            >
              <option value="">Función</option>
              {filterOptions.funcionalidades.map((f) => (
                <option key={f} value={f}>
                  {f}
                </option>
              ))}
            </select>
            <select
              value={color}
              onChange={(e) => setColor(e.target.value)}
              aria-label="Filtrar por color"
              className="rounded-xl border border-slate-200 bg-slate-50 px-2 py-1.5 text-xs text-slate-700 focus:border-teal-500 focus:outline-none"
            >
              <option value="">Color</option>
              {filterOptions.colores.map((c) => (
                <option key={c} value={c}>
                  {c}
                </option>
              ))}
            </select>
          </div>
        )}
      </div>

      {/* Live Search Results OR Central QR Scanner */}
      {hasActiveSearch ? (
        <section className="space-y-2 rounded-2xl border border-slate-200 bg-white p-3 shadow-xs">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-600">
              {results.length} resultado{results.length === 1 ? '' : 's'}
              {searchMs !== null ? ` (${searchMs.toFixed(1)} ms)` : ''}
            </span>
            <button
              type="button"
              onClick={clearFilters}
              className="text-xs font-semibold text-sky-600 hover:text-sky-700"
            >
              Volver al escáner
            </button>
          </div>

          {results.length === 0 ? (
            <div className="rounded-xl bg-slate-50 py-8 text-center">
              <Search className="mx-auto h-7 w-7 text-slate-300" />
              <p className="mt-2 text-xs font-medium text-slate-500">
                No se encontraron objetos que coincidan con tu búsqueda.
              </p>
            </div>
          ) : (
            <ul className="space-y-2">
              {results.map(({ item, containerPath }) => (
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
                      <button
                        type="button"
                        onClick={() => onOpenContainerById(item.containerId)}
                        className="truncate text-[11px] font-medium text-teal-700 hover:underline"
                      >
                        {containerPath}
                      </button>
                      <p className="truncate text-[10px] text-slate-400">
                        {item.etiquetas.map((t) => `#${t}`).join(' ')}
                      </p>
                    </div>
                  </div>

                  <div className="flex shrink-0 items-center gap-1">
                    <button
                      type="button"
                      onClick={() => handleQuickAdjust(item, -1)}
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
                      onClick={() => handleQuickAdjust(item, 1)}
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
      ) : (
        <div className="relative space-y-3">
          {!scannerPaused ? (
            <QrScanner onScan={onScanCode} />
          ) : (
            <div className="flex aspect-square w-full flex-col items-center justify-center gap-2 rounded-2xl border border-teal-200 bg-slate-900 text-white">
              <QrCode className="h-8 w-8 text-teal-400" />
              <p className="text-xs font-medium text-slate-300">
                Cámara en pausa mientras editas
              </p>
            </div>
          )}

          {/* Floating card: last scanned container / item */}
          <div className="rounded-2xl border border-teal-200/80 bg-white/95 p-3 shadow-sm backdrop-blur-xs">
            {lastScan ? (
              <button
                type="button"
                onClick={() => {
                  if (lastScan.containerId) {
                    onOpenContainerById(lastScan.containerId);
                  }
                }}
                className="flex w-full items-center justify-between gap-3 text-left"
              >
                <div className="flex min-w-0 items-center gap-2.5">
                  <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-teal-50 text-teal-600">
                    <QrCode className="h-4 w-4" />
                  </div>
                  <div className="min-w-0">
                    <p className="text-[10px] font-semibold tracking-wide text-teal-700 uppercase">
                      Último escaneo
                    </p>
                    <p className="truncate text-xs font-bold text-slate-900">
                      {lastScan.title}
                    </p>
                    <p className="truncate text-[11px] text-slate-500">
                      {lastScan.subtitle}
                    </p>
                  </div>
                </div>
                {lastScan.stockInfo && (
                  <span className="shrink-0 rounded-full bg-sky-50 px-2.5 py-1 text-[11px] font-semibold text-sky-700">
                    {lastScan.stockInfo}
                  </span>
                )}
              </button>
            ) : (
              <div className="flex items-center gap-2.5 text-slate-500">
                <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-slate-100 text-slate-400">
                  <QrCode className="h-4 w-4" />
                </div>
                <div>
                  <p className="text-xs font-semibold text-slate-700">
                    Listo para escanear
                  </p>
                  <p className="text-[11px] text-slate-500">
                    Apunta a la etiqueta QR de una caja o balde
                  </p>
                </div>
              </div>
            )}
          </div>
        </div>
      )}

      {/* 3 Quick Action Buttons */}
      <div className="grid grid-cols-3 gap-2">
        <button
          type="button"
          onClick={onOpenAddItem}
          className="flex flex-col items-center justify-center gap-1.5 rounded-2xl bg-teal-600 px-2 py-3 text-center text-white shadow-xs transition hover:bg-teal-700"
        >
          <PackagePlus className="h-4 w-4" />
          <span className="text-[11px] leading-tight font-semibold">
            Añadir artículo
          </span>
        </button>

        <button
          type="button"
          onClick={onOpenAllStock}
          className="flex flex-col items-center justify-center gap-1.5 rounded-2xl border border-sky-200 bg-sky-50 px-2 py-3 text-center text-sky-800 transition hover:bg-sky-100"
        >
          <Layers className="h-4 w-4 text-sky-600" />
          <span className="text-[11px] leading-tight font-semibold">
            Ver todo el stock
          </span>
        </button>

        <button
          type="button"
          onClick={onOpenHistory}
          className="flex flex-col items-center justify-center gap-1.5 rounded-2xl border border-slate-200 bg-white px-2 py-3 text-center text-slate-700 transition hover:bg-slate-50"
        >
          <Clock className="h-4 w-4 text-teal-600" />
          <span className="text-[11px] leading-tight font-semibold">
            Historial reciente
          </span>
        </button>
      </div>
    </div>
  );
}
export type { Container };
