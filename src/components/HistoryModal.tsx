import { Clock, Package, QrCode, Trash2, X } from 'lucide-react';
import { clearHistory, type HistoryEntry } from '../services';

interface HistoryModalProps {
  entries: HistoryEntry[];
  onSelectEntry: (entry: HistoryEntry) => void;
  onCleared: () => void;
  onClose: () => void;
}

function formatRelativeTime(timestamp: number): string {
  const diffMin = Math.floor((Date.now() - timestamp) / 60000);
  if (diffMin < 1) return 'Ahora';
  if (diffMin < 60) return `Hace ${diffMin} min`;
  const diffHr = Math.floor(diffMin / 60);
  if (diffHr < 24) return `Hace ${diffHr} h`;
  return new Date(timestamp).toLocaleDateString('es');
}

export function HistoryModal({
  entries,
  onSelectEntry,
  onCleared,
  onClose,
}: HistoryModalProps) {
  const handleClear = () => {
    clearHistory();
    onCleared();
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-slate-900/60 backdrop-blur-xs sm:items-center"
      role="dialog"
      aria-modal="true"
      aria-label="Historial reciente"
    >
      <div className="max-h-[85dvh] w-full max-w-[430px] overflow-y-auto rounded-t-3xl bg-white p-5 shadow-2xl sm:rounded-3xl">
        <header className="mb-4 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <Clock className="h-5 w-5 text-teal-600" />
            <h2 className="text-base font-bold text-slate-900">
              Historial reciente
            </h2>
          </div>
          <div className="flex items-center gap-1">
            {entries.length > 0 && (
              <button
                type="button"
                onClick={handleClear}
                className="rounded-lg p-1.5 text-slate-400 hover:bg-red-50 hover:text-red-600"
                aria-label="Limpiar historial"
              >
                <Trash2 className="h-4 w-4" />
              </button>
            )}
            <button
              type="button"
              onClick={onClose}
              className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100"
              aria-label="Cerrar historial"
            >
              <X className="h-5 w-5" />
            </button>
          </div>
        </header>

        {entries.length === 0 ? (
          <div className="rounded-2xl bg-slate-50 py-10 text-center">
            <Clock className="mx-auto h-8 w-8 text-slate-300" />
            <p className="mt-2 text-xs font-medium text-slate-500">
              Aún no hay escaneos ni movimientos recientes.
            </p>
          </div>
        ) : (
          <ul className="space-y-2">
            {entries.map((entry) => (
              <li key={entry.id}>
                <button
                  type="button"
                  onClick={() => onSelectEntry(entry)}
                  className="flex w-full items-center justify-between gap-3 rounded-2xl border border-slate-100 bg-slate-50/70 p-3 text-left transition hover:border-teal-200 hover:bg-teal-50/40"
                >
                  <div className="flex min-w-0 items-center gap-3">
                    <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-white text-teal-600 shadow-2xs">
                      {entry.type === 'scan' ? (
                        <QrCode className="h-4 w-4" />
                      ) : (
                        <Package className="h-4 w-4 text-sky-600" />
                      )}
                    </div>
                    <div className="min-w-0">
                      <p className="truncate text-xs font-bold text-slate-900">
                        {entry.title}
                      </p>
                      <p className="truncate text-[11px] text-slate-500">
                        {entry.subtitle}
                      </p>
                    </div>
                  </div>
                  <span className="shrink-0 text-[10px] font-medium text-slate-400">
                    {formatRelativeTime(entry.timestamp)}
                  </span>
                </button>
              </li>
            ))}
          </ul>
        )}
      </div>
    </div>
  );
}
