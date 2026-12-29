import { useEffect, useState } from 'react';
import { AlertTriangle, Box, Layers, Package, Plus } from 'lucide-react';
import { listContainers, listItems, updateItem, type Item } from '../db';
import { addHistoryEntry } from '../services';

interface ReportsViewProps {
  refreshToken: number;
  onDataChanged: () => void;
}

export function ReportsView({ refreshToken, onDataChanged }: ReportsViewProps) {
  const [containersCount, setContainersCount] = useState(0);
  const [itemsCount, setItemsCount] = useState(0);
  const [totalUnits, setTotalUnits] = useState(0);
  const [outOfStock, setOutOfStock] = useState<Item[]>([]);

  useEffect(() => {
    Promise.all([listContainers(), listItems()]).then(([containers, items]) => {
      setContainersCount(containers.length);
      setItemsCount(items.length);
      setTotalUnits(items.reduce((acc, it) => acc + it.cantidad, 0));
      setOutOfStock(items.filter((it) => it.cantidad === 0));
    });
  }, [refreshToken]);

  const handleRestockOne = async (item: Item) => {
    const updated = await updateItem(item.id, { cantidad: 1 });
    addHistoryEntry({
      type: 'item_updated',
      title: updated.nombre,
      subtitle: 'Repuesto a 1 unidad',
      containerId: updated.containerId,
      itemId: updated.id,
      stockInfo: '1 uds',
    });
    onDataChanged();
  };

  return (
    <div className="space-y-4 pb-4">
      <div>
        <h2 className="text-base font-bold text-slate-900">Reportes</h2>
        <p className="text-xs text-slate-500">
          Resumen en tiempo real de tu inventario offline
        </p>
      </div>

      <div className="grid grid-cols-2 gap-2.5">
        <div className="rounded-2xl border border-slate-200 bg-white p-3.5 shadow-2xs">
          <div className="flex items-center gap-2 text-teal-600">
            <Box className="h-4 w-4" />
            <span className="text-[11px] font-semibold text-slate-500">
              Contenedores
            </span>
          </div>
          <p className="mt-2 text-2xl font-bold text-slate-900">
            {containersCount}
          </p>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-3.5 shadow-2xs">
          <div className="flex items-center gap-2 text-sky-600">
            <Package className="h-4 w-4" />
            <span className="text-[11px] font-semibold text-slate-500">
              Artículos únicos
            </span>
          </div>
          <p className="mt-2 text-2xl font-bold text-slate-900">{itemsCount}</p>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-3.5 shadow-2xs">
          <div className="flex items-center gap-2 text-teal-600">
            <Layers className="h-4 w-4" />
            <span className="text-[11px] font-semibold text-slate-500">
              Unidades en stock
            </span>
          </div>
          <p className="mt-2 text-2xl font-bold text-slate-900">{totalUnits}</p>
        </div>

        <div className="rounded-2xl border border-amber-200 bg-amber-50/70 p-3.5 shadow-2xs">
          <div className="flex items-center gap-2 text-amber-600">
            <AlertTriangle className="h-4 w-4" />
            <span className="text-[11px] font-semibold text-amber-800">
              Sin stock (0)
            </span>
          </div>
          <p className="mt-2 text-2xl font-bold text-amber-900">
            {outOfStock.length}
          </p>
        </div>
      </div>

      <section className="rounded-2xl border border-slate-200 bg-white p-3.5 shadow-2xs">
        <h3 className="text-xs font-bold text-slate-800">
          Artículos agotados (cantidad = 0)
        </h3>
        {outOfStock.length === 0 ? (
          <p className="mt-3 rounded-xl bg-teal-50/60 py-5 text-center text-xs font-medium text-teal-700">
            Todo tu inventario tiene stock disponible.
          </p>
        ) : (
          <ul className="mt-2.5 space-y-2">
            {outOfStock.map((item) => (
              <li
                key={item.id}
                className="flex items-center justify-between gap-2 rounded-xl border border-slate-100 bg-slate-50 px-3 py-2"
              >
                <span className="truncate text-xs font-semibold text-slate-800">
                  {item.nombre}
                </span>
                <button
                  type="button"
                  onClick={() => handleRestockOne(item)}
                  className="inline-flex shrink-0 items-center gap-1 rounded-lg bg-teal-600 px-2.5 py-1 text-[11px] font-semibold text-white hover:bg-teal-700"
                >
                  <Plus className="h-3 w-3" />
                  Reponer 1
                </button>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  );
}
