import { useCallback, useEffect, useState } from 'react';
import { Camera, Minus, PackagePlus, Plus, QrCode, X } from 'lucide-react';
import {
  CONTAINER_TYPE_OPTIONS,
  createContainer,
  createItem,
  getContainerTypeLabel,
  listItemsByContainer,
  updateItem,
  type Container,
  type ContainerTipo,
  type FotoRecortada,
  type Item,
} from '../db';
import {
  PhotoCropperModal,
  prepareImageForCropper,
} from '../cropper';
import { ItemThumbnail } from '../components/ItemThumbnail';
import { QrLabelGenerator } from './QrLabelGenerator';

interface ContainerScanSheetProps {
  scannedCode: string;
  matchedContainer: Container | null;
  onContainerCreated: (container: Container) => void;
  onClose: () => void;
}

export function ContainerScanSheet({
  scannedCode,
  matchedContainer,
  onContainerCreated,
  onClose,
}: ContainerScanSheetProps) {
  const [container, setContainer] = useState<Container | null>(matchedContainer);
  const [items, setItems] = useState<Item[]>([]);
  const [showQrLabel, setShowQrLabel] = useState(false);

  // New container form state (when QR is not found)
  const [newNombre, setNewNombre] = useState('');
  const [newTipo, setNewTipo] = useState<ContainerTipo>('caja');
  const [newTipoPersonalizado, setNewTipoPersonalizado] = useState('');
  const [newZona, setNewZona] = useState('');

  // Quick add item form state
  const [addingItem, setAddingItem] = useState(false);
  const [itemNombre, setItemNombre] = useState('');
  const [itemCantidad, setItemCantidad] = useState(1);
  const [itemTags, setItemTags] = useState('');
  const [itemMaterial, setItemMaterial] = useState('');
  const [itemFuncionalidad, setItemFuncionalidad] = useState('');
  const [itemColor, setItemColor] = useState('');
  const [itemFoto, setItemFoto] = useState<FotoRecortada>({ localPath: '' });
  const [itemPreviewUrl, setItemPreviewUrl] = useState<string | null>(null);
  const [rawImageSrc, setRawImageSrc] = useState<string | null>(null);

  useEffect(() => {
    setContainer(matchedContainer);
  }, [matchedContainer]);

  const loadItems = useCallback(async (containerId: string) => {
    const loaded = await listItemsByContainer(containerId);
    setItems(loaded);
  }, []);

  useEffect(() => {
    if (container) {
      void loadItems(container.id);
    } else {
      setItems([]);
    }
  }, [container, loadItems]);

  const handleCreateContainer = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!newNombre.trim()) return;
    if (newTipo === 'otro' && !newTipoPersonalizado.trim()) return;

    const created = await createContainer({
      nombre: newNombre,
      tipo: newTipo,
      tipoPersonalizado: newTipo === 'otro' ? newTipoPersonalizado : undefined,
      codigoQR: scannedCode,
      descripcionZona: newZona,
      parentContainerId: null,
    });
    setContainer(created);
    onContainerCreated(created);
  };

  const handleAdjustQuantity = async (item: Item, delta: number) => {
    const nextQty = Math.max(0, item.cantidad + delta);
    if (nextQty === item.cantidad) return;

    const updated = await updateItem(item.id, { cantidad: nextQty });
    setItems((prev) => prev.map((it) => (it.id === item.id ? updated : it)));
  };

  const handlePhotoSelected = async (
    e: React.ChangeEvent<HTMLInputElement>
  ) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;

    try {
      const resizedUrl = await prepareImageForCropper(file, 1280);
      setRawImageSrc((prev) => {
        if (prev) URL.revokeObjectURL(prev);
        return resizedUrl;
      });
    } catch {
      // Ignore invalid image selection
    }
  };

  const closeRawCropper = () => {
    setRawImageSrc((prev) => {
      if (prev) URL.revokeObjectURL(prev);
      return null;
    });
  };

  const handleSaveNewItem = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!container || !itemNombre.trim()) return;

    const parsedTags = itemTags
      .split(',')
      .map((t) => t.trim())
      .filter(Boolean);

    const created = await createItem({
      containerId: container.id,
      nombre: itemNombre,
      cantidad: Math.max(0, Math.floor(itemCantidad)),
      fotoRecortada: itemFoto,
      etiquetas: parsedTags,
      busquedaRapida: {
        material: itemMaterial,
        funcionalidad: itemFuncionalidad,
        color: itemColor,
      },
    });

    setItems((prev) => [created, ...prev]);

    setAddingItem(false);
    setItemNombre('');
    setItemCantidad(1);
    setItemTags('');
    setItemMaterial('');
    setItemFuncionalidad('');
    setItemColor('');
    setItemFoto({ localPath: '' });
    if (itemPreviewUrl) URL.revokeObjectURL(itemPreviewUrl);
    setItemPreviewUrl(null);
  };

  if (!container) {
    return (
      <section className="rounded-2xl border border-sky-200 bg-white p-4 shadow-sm">
        <div className="mb-3 flex items-center justify-between">
          <div>
            <span className="inline-block rounded-full bg-sky-50 px-2.5 py-0.5 text-[11px] font-semibold text-sky-700">
              QR no registrado
            </span>
            <h3 className="mt-1 text-base font-bold text-slate-900">
              Crear contenedor nuevo
            </h3>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg p-1 text-slate-400 hover:bg-slate-100"
            aria-label="Cerrar"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        <form onSubmit={handleCreateContainer} className="space-y-3">
          <div>
            <label className="mb-1 block text-xs font-medium text-slate-600">
              Código QR detectado
            </label>
            <input
              type="text"
              readOnly
              value={scannedCode}
              className="w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2 font-mono text-xs text-slate-600"
            />
          </div>

          <div>
            <label className="mb-1 block text-xs font-medium text-slate-600">
              Nombre del contenedor
            </label>
            <input
              type="text"
              required
              value={newNombre}
              onChange={(e) => setNewNombre(e.target.value)}
              placeholder="Ej. Caja Herramientas"
              className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm focus:border-teal-500 focus:outline-none"
            />
          </div>

          <div className="grid grid-cols-2 gap-2">
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-600">
                Tipo
              </label>
              <select
                value={newTipo}
                onChange={(e) => setNewTipo(e.target.value as ContainerTipo)}
                className="w-full rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm focus:border-teal-500 focus:outline-none"
              >
                {CONTAINER_TYPE_OPTIONS.map((opt) => (
                  <option key={opt.value} value={opt.value}>
                    {opt.label}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-600">
                Zona / Ubicación
              </label>
              <input
                type="text"
                value={newZona}
                onChange={(e) => setNewZona(e.target.value)}
                placeholder="Ej. Garaje"
                className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm focus:border-teal-500 focus:outline-none"
              />
            </div>
          </div>

          {newTipo === 'otro' && (
            <div>
              <label className="mb-1 block text-xs font-medium text-slate-600">
                Nombre del tipo personalizado *
              </label>
              <input
                type="text"
                required
                maxLength={40}
                value={newTipoPersonalizado}
                onChange={(e) => setNewTipoPersonalizado(e.target.value)}
                placeholder="Ej. Vitrina, Maletín, Estuche..."
                className="w-full rounded-xl border border-teal-300 px-3 py-2 text-sm focus:border-teal-500 focus:outline-none"
              />
            </div>
          )}

          <button
            type="submit"
            className="w-full rounded-xl bg-teal-600 py-2.5 text-sm font-semibold text-white hover:bg-teal-700"
          >
            Guardar contenedor
          </button>
        </form>
      </section>
    );
  }

  return (
    <section className="space-y-3 rounded-2xl border border-teal-200 bg-white p-4 shadow-sm">
      <div className="flex items-start justify-between gap-2">
        <div>
          <span className="inline-block rounded-full bg-teal-50 px-2.5 py-0.5 text-[11px] font-semibold text-teal-700 uppercase">
            {getContainerTypeLabel(
              container.tipo,
              container.tipoPersonalizado
            )}
          </span>
          <h3 className="mt-1 text-base font-bold text-slate-900">
            {container.nombre}
          </h3>
          {container.descripcionZona && (
            <p className="text-xs text-slate-500">{container.descripcionZona}</p>
          )}
        </div>
        <div className="flex items-center gap-1">
          <button
            type="button"
            onClick={() => setShowQrLabel((v) => !v)}
            className="rounded-lg p-1.5 text-teal-700 hover:bg-teal-50"
            aria-label="Ver etiqueta QR"
          >
            <QrCode className="h-5 w-5" />
          </button>
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100"
            aria-label="Cerrar ficha"
          >
            <X className="h-5 w-5" />
          </button>
        </div>
      </div>

      {showQrLabel && (
        <QrLabelGenerator
          container={container}
          onClose={() => setShowQrLabel(false)}
        />
      )}

      <div className="flex items-center justify-between border-t border-slate-100 pt-3">
        <span className="text-xs font-semibold text-slate-600">
          Artículos ({items.length})
        </span>
        <button
          type="button"
          onClick={() => setAddingItem((v) => !v)}
          className="inline-flex items-center gap-1 rounded-lg bg-sky-50 px-2.5 py-1.5 text-xs font-semibold text-sky-700 hover:bg-sky-100"
        >
          <PackagePlus className="h-3.5 w-3.5" />
          Agregar objeto
        </button>
      </div>

      {addingItem && (
        <form
          onSubmit={handleSaveNewItem}
          className="space-y-2.5 rounded-xl border border-slate-200 bg-slate-50 p-3"
        >
          <div className="flex items-center gap-3">
            <label className="flex h-14 w-14 shrink-0 cursor-pointer items-center justify-center overflow-hidden rounded-xl border border-dashed border-teal-400 bg-white text-teal-600 hover:bg-teal-50">
              {itemPreviewUrl ? (
                <img
                  src={itemPreviewUrl}
                  alt="Vista previa"
                  className="h-full w-full object-cover"
                />
              ) : (
                <Camera className="h-5 w-5" />
              )}
              <input
                type="file"
                accept="image/*"
                capture="environment"
                onChange={handlePhotoSelected}
                className="hidden"
              />
            </label>
            <div className="flex-1 space-y-2">
              <input
                type="text"
                required
                value={itemNombre}
                onChange={(e) => setItemNombre(e.target.value)}
                placeholder="Nombre del objeto"
                className="w-full rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs focus:border-teal-500 focus:outline-none"
              />
              <div className="flex items-center gap-2">
                <span className="text-[11px] text-slate-500">Cantidad:</span>
                <input
                  type="number"
                  min={0}
                  value={itemCantidad}
                  onChange={(e) => setItemCantidad(Number(e.target.value))}
                  className="w-20 rounded-lg border border-slate-200 bg-white px-2 py-1 text-xs focus:border-teal-500 focus:outline-none"
                />
              </div>
            </div>
          </div>

          <input
            type="text"
            value={itemTags}
            onChange={(e) => setItemTags(e.target.value)}
            placeholder="Etiquetas separadas por coma (ej. taller, cables)"
            className="w-full rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs focus:border-teal-500 focus:outline-none"
          />

          <div className="grid grid-cols-3 gap-1.5">
            <input
              type="text"
              value={itemMaterial}
              onChange={(e) => setItemMaterial(e.target.value)}
              placeholder="Material"
              className="rounded-lg border border-slate-200 bg-white px-2 py-1.5 text-xs focus:border-teal-500 focus:outline-none"
            />
            <input
              type="text"
              value={itemFuncionalidad}
              onChange={(e) => setItemFuncionalidad(e.target.value)}
              placeholder="Función"
              className="rounded-lg border border-slate-200 bg-white px-2 py-1.5 text-xs focus:border-teal-500 focus:outline-none"
            />
            <input
              type="text"
              value={itemColor}
              onChange={(e) => setItemColor(e.target.value)}
              placeholder="Color"
              className="rounded-lg border border-slate-200 bg-white px-2 py-1.5 text-xs focus:border-teal-500 focus:outline-none"
            />
          </div>

          <div className="flex gap-2">
            <button
              type="button"
              onClick={() => setAddingItem(false)}
              className="flex-1 rounded-lg border border-slate-200 bg-white py-1.5 text-xs font-medium text-slate-600"
            >
              Cancelar
            </button>
            <button
              type="submit"
              className="flex-1 rounded-lg bg-teal-600 py-1.5 text-xs font-semibold text-white hover:bg-teal-700"
            >
              Guardar objeto
            </button>
          </div>
        </form>
      )}

      <ul className="space-y-2">
        {items.length === 0 ? (
          <li className="rounded-xl bg-slate-50 py-6 text-center text-xs text-slate-500">
            Este contenedor aún no tiene objetos.
          </li>
        ) : (
          items.map((item) => (
            <li
              key={item.id}
              className="flex items-center justify-between gap-2 rounded-xl border border-slate-100 bg-slate-50/70 p-2.5"
            >
              <div className="flex min-w-0 items-center gap-2.5">
                <ItemThumbnail
                  blobKey={item.fotoRecortada.thumbnailBlobKey}
                  nombre={item.nombre}
                  sizeClass="h-10 w-10"
                />
                <div className="min-w-0">
                  <p className="truncate text-xs font-semibold text-slate-900">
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

              <div className="flex shrink-0 items-center gap-1.5">
                <button
                  type="button"
                  onClick={() => handleAdjustQuantity(item, -1)}
                  disabled={item.cantidad <= 0}
                  className="flex h-7 w-7 items-center justify-center rounded-lg border border-slate-200 bg-white text-slate-700 hover:bg-slate-100 disabled:opacity-40"
                  aria-label={`Restar ${item.nombre}`}
                >
                  <Minus className="h-3.5 w-3.5" />
                </button>
                <span className="w-7 text-center text-xs font-bold text-slate-900">
                  {item.cantidad}
                </span>
                <button
                  type="button"
                  onClick={() => handleAdjustQuantity(item, 1)}
                  className="flex h-7 w-7 items-center justify-center rounded-lg bg-teal-600 text-white hover:bg-teal-700"
                  aria-label={`Sumar ${item.nombre}`}
                >
                  <Plus className="h-3.5 w-3.5" />
                </button>
              </div>
            </li>
          ))
        )}
      </ul>

      {rawImageSrc && (
        <PhotoCropperModal
          imageSrc={rawImageSrc}
          onCancel={closeRawCropper}
          onConfirm={({ fotoRecortada, previewUrl }) => {
            setItemFoto(fotoRecortada);
            setItemPreviewUrl((prev) => {
              if (prev) URL.revokeObjectURL(prev);
              return previewUrl;
            });
            closeRawCropper();
          }}
        />
      )}
    </section>
  );
}
