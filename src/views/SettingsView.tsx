import { useState } from 'react';
import { CheckCircle2, Download, Upload, AlertCircle } from 'lucide-react';
import { downloadInventoryBackup, importInventoryBackup } from '../services';

interface SettingsViewProps {
  onDataChanged: () => void;
}

export function SettingsView({ onDataChanged }: SettingsViewProps) {
  const [importMode, setImportMode] = useState<'merge' | 'replace'>('merge');
  const [status, setStatus] = useState<{
    type: 'success' | 'error';
    text: string;
  } | null>(null);
  const [busy, setBusy] = useState(false);

  const handleExport = async () => {
    setBusy(true);
    setStatus(null);
    try {
      const payload = await downloadInventoryBackup();
      setStatus({
        type: 'success',
        text: `Respaldo exportado: ${payload.containers.length} contenedores y ${payload.items.length} artículos.`,
      });
    } catch (err) {
      setStatus({
        type: 'error',
        text:
          err instanceof Error ? err.message : 'Error al exportar el respaldo',
      });
    } finally {
      setBusy(false);
    }
  };

  const handleImportFile = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;

    setBusy(true);
    setStatus(null);
    try {
      const text = await file.text();
      const parsed: unknown = JSON.parse(text);
      const result = await importInventoryBackup(parsed, importMode);
      onDataChanged();
      setStatus({
        type: 'success',
        text: `Importación (${importMode === 'replace' ? 'sobrescrito' : 'fusionado'}) completada: ${result.containersCount} contenedores y ${result.itemsCount} artículos.`,
      });
    } catch (err) {
      setStatus({
        type: 'error',
        text:
          err instanceof Error
            ? err.message
            : 'Archivo JSON inválido o dañado',
      });
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="space-y-4 pb-4">
      <div>
        <h2 className="text-base font-bold text-slate-900">
          Ajustes y Respaldo
        </h2>
        <p className="text-xs text-slate-500">
          100 % offline · Tus datos viven localmente en IndexedDB
        </p>
      </div>

      {/* Export JSON */}
      <section className="space-y-2.5 rounded-2xl border border-slate-200 bg-white p-4 shadow-2xs">
        <h3 className="text-sm font-bold text-slate-900">
          Exportar inventario (.json)
        </h3>
        <p className="text-xs text-slate-500">
          Descarga una copia completa de tus contenedores y artículos para
          respaldo o migración a otro dispositivo.
        </p>
        <button
          type="button"
          onClick={handleExport}
          disabled={busy}
          className="flex w-full items-center justify-center gap-2 rounded-xl bg-teal-600 py-2.5 text-xs font-semibold text-white hover:bg-teal-700 disabled:opacity-50"
        >
          <Download className="h-4 w-4" />
          Descargar respaldo JSON
        </button>
      </section>

      {/* Import JSON */}
      <section className="space-y-3 rounded-2xl border border-slate-200 bg-white p-4 shadow-2xs">
        <div>
          <h3 className="text-sm font-bold text-slate-900">
            Restaurar desde JSON
          </h3>
          <p className="mt-0.5 text-xs text-slate-500">
            Valida la estructura del archivo y recalcula los índices de
            búsqueda automáticamente.
          </p>
        </div>

        <div className="grid grid-cols-2 gap-2">
          <button
            type="button"
            onClick={() => setImportMode('merge')}
            className={`rounded-xl border px-3 py-2 text-xs font-semibold transition ${
              importMode === 'merge'
                ? 'border-sky-500 bg-sky-50 text-sky-800'
                : 'border-slate-200 bg-white text-slate-600'
            }`}
          >
            Fusionar datos
          </button>
          <button
            type="button"
            onClick={() => setImportMode('replace')}
            className={`rounded-xl border px-3 py-2 text-xs font-semibold transition ${
              importMode === 'replace'
                ? 'border-amber-500 bg-amber-50 text-amber-800'
                : 'border-slate-200 bg-white text-slate-600'
            }`}
          >
            Sobrescribir todo
          </button>
        </div>

        <label className="flex w-full cursor-pointer items-center justify-center gap-2 rounded-xl border border-dashed border-sky-400 bg-sky-50/50 py-3 text-xs font-semibold text-sky-700 hover:bg-sky-50">
          <Upload className="h-4 w-4" />
          Seleccionar archivo .json
          <input
            type="file"
            accept="application/json,.json"
            onChange={handleImportFile}
            disabled={busy}
            className="hidden"
          />
        </label>
      </section>

      {status && (
        <div
          className={`flex items-start gap-2 rounded-2xl p-3.5 text-xs font-medium ${
            status.type === 'success'
              ? 'border border-teal-200 bg-teal-50 text-teal-800'
              : 'border border-red-200 bg-red-50 text-red-800'
          }`}
        >
          {status.type === 'success' ? (
            <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-teal-600" />
          ) : (
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-red-600" />
          )}
          <span>{status.text}</span>
        </div>
      )}
    </div>
  );
}
