import { useEffect, useRef, useState } from 'react';
import { Camera, FolderPlus, Save, X } from 'lucide-react';
import {
  CONTAINER_TYPE_OPTIONS,
  createContainer,
  createItem,
  getContainerTypeLabel,
  listContainers,
  updateItem,
  type Container,
  type ContainerTipo,
  type FotoRecortada,
  type Item,
} from '../db';
import {
  getThumbnailObjectUrl,
  PhotoCropperModal,
  prepareImageForCropper,
} from '../cropper';
import { addHistoryEntry } from '../services';

interface ItemFormModalProps {
  initialItem?: Item | null;
  defaultContainerId?: string;
  onSaved: (item: Item) => void;
  onClose: () => void;
}

export function ItemFormModal({
  initialItem,
  defaultContainerId,
  onSaved,
  onClose,
}: ItemFormModalProps) {
  const isEditing = Boolean(initialItem);
  const initialContainerRef = useRef(
    initialItem?.containerId ?? defaultContainerId ?? ''
  );

  const [containers, setContainers] = useState<Container[]>([]);
  const [containerId, setContainerId] = useState(initialContainerRef.current);

  // Inline new container state
  const [creatingContainer, setCreatingContainer] = useState(false);
  const [newContainerNombre, setNewContainerNombre] = useState('');
  const [newContainerTipo, setNewContainerTipo] =
    useState<ContainerTipo>('caja');
  const [newContainerTipoPersonalizado, setNewContainerTipoPersonalizado] =
    useState('');
  const [newContainerZona, setNewContainerZona] = useState('');

  // Item fields
  const [nombre, setNombre] = useState(initialItem?.nombre ?? '');
  const [cantidad, setCantidad] = useState<number>(initialItem?.cantidad ?? 1);
  const [etiquetasInput, setEtiquetasInput] = useState(
    initialItem?.etiquetas.map((t) => `#${t}`).join(' ') ?? ''
  );
  const [material, setMaterial] = useState(
    initialItem?.busquedaRapida.material ?? ''
  );
  const [funcionalidad, setFuncionalidad] = useState(
    initialItem?.busquedaRapida.funcionalidad ?? ''
  );
  const [color, setColor] = useState(initialItem?.busquedaRapida.color ?? '');

  // Photo & cropper
  const [fotoRecortada, setFotoRecortada] = useState<FotoRecortada>(
    initialItem?.fotoRecortada ?? { localPath: '' }
  );
  const [previewUrl, setPreviewUrl] = useState<string | null>(null);
  const [rawImageSrc, setRawImageSrc] = useState<string | null>(null);

  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  // Load containers once on mount
  useEffect(() => {
    let active = true;
    listContainers().then((list) => {
      if (!active) return;
      setContainers(list);
      if (!initialContainerRef.current && list.length > 0) {
        setContainerId(list[0].id);
      }
    });
    return () => {
      active = false;
    };
  }, []);

  // Load existing thumbnail preview and revoke on cleanup
  useEffect(() => {
    const key = initialItem?.fotoRecortada.thumbnailBlobKey;
    if (!key) return;
    let active = true;
    let createdUrl: string | null = null;
    getThumbnailObjectUrl(key).then((url) => {
      if (!active) {
        if (url) URL.revokeObjectURL(url);
        return;
      }
      createdUrl = url;
      if (url) setPreviewUrl(url);
    });
    return () => {
      active = false;
      if (createdUrl) URL.revokeObjectURL(createdUrl);
    };
  }, [initialItem]);

  // Revoke any temporary object URLs on unmount
  useEffect(() => {
    return () => {
      if (rawImageSrc) URL.revokeObjectURL(rawImageSrc);
    };
  }, [rawImageSrc]);

  const handlePhotoSelect = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;

    setError(null);
    try {
      const resizedUrl = await prepareImageForCropper(file, 1280);
      setRawImageSrc((prev) => {
        if (prev) URL.revokeObjectURL(prev);
        return resizedUrl;
      });
    } catch (err) {
      setError(
        err instanceof Error ? err.message : 'No se pudo procesar la foto'
      );
    }
  };

  const closeRawCropper = () => {
    setRawImageSrc((prev) => {
      if (prev) URL.revokeObjectURL(prev);
      return null;
    });
  };

  const handleCreateInlineContainer = async () => {
    if (!newContainerNombre.trim()) {
      setError('El nombre del contenedor es obligatorio');
      return;
    }
    if (
      newContainerTipo === 'otro' &&
      !newContainerTipoPersonalizado.trim()
    ) {
      setError('Especifica el nombre del tipo personalizado');
      return;
    }

    setError(null);
    const created = await createContainer({
      nombre: newContainerNombre,
      tipo: newContainerTipo,
      tipoPersonalizado:
        newContainerTipo === 'otro' ? newContainerTipoPersonalizado : undefined,
      descripcionZona: newContainerZona,
      parentContainerId: null,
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
    setContainers((prev) => [...prev, created]);
    setContainerId(created.id);
    setCreatingContainer(false);
    setNewContainerNombre('');
    setNewContainerTipoPersonalizado('');
    setNewContainerZona('');
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!nombre.trim()) {
      setError('El nombre del objeto es obligatorio');
      return;
    }
    if (!containerId) {
      setError('Selecciona o crea un contenedor primero');
      return;
    }

    setSaving(true);
    setError(null);

    try {
      const parsedTags = etiquetasInput
        .split(/[\s,]+/)
        .map((t) => t.trim())
        .filter(Boolean);

      const safeQty = Math.max(0, Math.floor(Number(cantidad) || 0));

      let saved: Item;
      if (isEditing && initialItem) {
        saved = await updateItem(initialItem.id, {
          containerId,
          nombre,
          cantidad: safeQty,
          fotoRecortada,
          etiquetas: parsedTags,
          busquedaRapida: {
            material,
            funcionalidad,
            color,
          },
        });
        addHistoryEntry({
          type: 'item_updated',
          title: saved.nombre,
          subtitle: `Actualizado · Stock: ${saved.cantidad}`,
          containerId: saved.containerId,
          itemId: saved.id,
          stockInfo: `${saved.cantidad} uds`,
        });
      } else {
        saved = await createItem({
          containerId,
          nombre,
          cantidad: safeQty,
          fotoRecortada,
          etiquetas: parsedTags,
          busquedaRapida: {
            material,
            funcionalidad,
            color,
          },
        });
        addHistoryEntry({
          type: 'item_created',
          title: saved.nombre,
          subtitle: `Añadido · Stock: ${saved.cantidad}`,
          containerId: saved.containerId,
          itemId: saved.id,
          stockInfo: `${saved.cantidad} uds`,
        });
      }

      onSaved(saved);
    } catch (err) {
      setError(
        err instanceof Error ? err.message : 'Error al guardar el objeto'
      );
    } finally {
      setSaving(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-slate-900/60 backdrop-blur-xs sm:items-center"
      role="dialog"
      aria-modal="true"
      aria-label={isEditing ? 'Editar objeto' : 'Añadir objeto'}
    >
      <div className="max-h-[92dvh] w-full max-w-[430px] overflow-y-auto rounded-t-3xl bg-white p-5 shadow-2xl sm:rounded-3xl">
        <header className="mb-4 flex items-center justify-between">
          <div>
            <span className="text-[11px] font-semibold tracking-wide text-teal-600 uppercase">
              {isEditing ? 'Editar artículo' : 'Nuevo artículo'}
            </span>
            <h2 className="text-lg font-bold text-slate-900">
              {isEditing ? initialItem?.nombre : 'Registrar en inventario'}
            </h2>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="rounded-full p-1.5 text-slate-400 hover:bg-slate-100"
            aria-label="Cerrar formulario"
          >
            <X className="h-5 w-5" />
          </button>
        </header>

        <form onSubmit={handleSubmit} className="space-y-4">
          {/* Photo & name */}
          <div className="flex items-center gap-3">
            <label className="flex h-20 w-20 shrink-0 cursor-pointer flex-col items-center justify-center overflow-hidden rounded-2xl border-2 border-dashed border-teal-300 bg-teal-50/50 text-teal-700 hover:bg-teal-50">
              {previewUrl ? (
                <img
                  src={previewUrl}
                  alt="Foto del objeto"
                  className="h-full w-full object-cover"
                />
              ) : (
                <>
                  <Camera className="h-5 w-5" />
                  <span className="mt-1 text-[10px] font-semibold">Foto</span>
                </>
              )}
              <input
                type="file"
                accept="image/*"
                capture="environment"
                onChange={handlePhotoSelect}
                className="hidden"
              />
            </label>

            <div className="flex-1 space-y-2">
              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-600">
                  Nombre *
                </label>
                <input
                  type="text"
                  required
                  value={nombre}
                  onChange={(e) => setNombre(e.target.value)}
                  placeholder="Ej. Destornillador Phillips"
                  className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm focus:border-teal-500 focus:outline-none"
                />
              </div>
              <div>
                <label className="mb-1 block text-xs font-semibold text-slate-600">
                  Cantidad (≥ 0)
                </label>
                <input
                  type="number"
                  min={0}
                  step={1}
                  value={cantidad}
                  onChange={(e) => setCantidad(Number(e.target.value))}
                  className="w-28 rounded-xl border border-slate-200 px-3 py-1.5 text-sm font-semibold focus:border-teal-500 focus:outline-none"
                />
              </div>
            </div>
          </div>

          {/* Container selector */}
          <div>
            <div className="mb-1 flex items-center justify-between">
              <label className="text-xs font-semibold text-slate-600">
                Contenedor *
              </label>
              <button
                type="button"
                onClick={() => setCreatingContainer((v) => !v)}
                className="inline-flex items-center gap-1 text-xs font-semibold text-sky-600 hover:text-sky-700"
              >
                <FolderPlus className="h-3.5 w-3.5" />
                {creatingContainer ? 'Elegir existente' : 'Crear nuevo'}
              </button>
            </div>

            {creatingContainer ? (
              <div className="space-y-2 rounded-xl border border-sky-200 bg-sky-50/50 p-3">
                <input
                  type="text"
                  value={newContainerNombre}
                  onChange={(e) => setNewContainerNombre(e.target.value)}
                  placeholder="Nombre de caja / balde"
                  className="w-full rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs focus:border-teal-500 focus:outline-none"
                />
                <div className="grid grid-cols-2 gap-2">
                  <select
                    value={newContainerTipo}
                    onChange={(e) =>
                      setNewContainerTipo(e.target.value as ContainerTipo)
                    }
                    className="rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs"
                  >
                    {CONTAINER_TYPE_OPTIONS.map((opt) => (
                      <option key={opt.value} value={opt.value}>
                        {opt.label}
                      </option>
                    ))}
                  </select>
                  <input
                    type="text"
                    value={newContainerZona}
                    onChange={(e) => setNewContainerZona(e.target.value)}
                    placeholder="Zona (ej. Garaje)"
                    className="rounded-lg border border-slate-200 bg-white px-2.5 py-1.5 text-xs"
                  />
                </div>
                {newContainerTipo === 'otro' && (
                  <input
                    type="text"
                    maxLength={40}
                    value={newContainerTipoPersonalizado}
                    onChange={(e) =>
                      setNewContainerTipoPersonalizado(e.target.value)
                    }
                    placeholder="Nombre del tipo personalizado *"
                    className="w-full rounded-lg border border-teal-300 bg-white px-2.5 py-1.5 text-xs focus:border-teal-500 focus:outline-none"
                  />
                )}
                <button
                  type="button"
                  onClick={handleCreateInlineContainer}
                  className="w-full rounded-lg bg-sky-600 py-1.5 text-xs font-semibold text-white hover:bg-sky-700"
                >
                  Guardar contenedor y seleccionar
                </button>
              </div>
            ) : (
              <select
                value={containerId}
                onChange={(e) => setContainerId(e.target.value)}
                className="w-full rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm focus:border-teal-500 focus:outline-none"
              >
                {containers.length === 0 ? (
                  <option value="">Sin contenedores disponibles</option>
                ) : (
                  containers.map((c) => (
                    <option key={c.id} value={c.id}>
                      {c.nombre} (
                      {getContainerTypeLabel(c.tipo, c.tipoPersonalizado)})
                    </option>
                  ))
                )}
              </select>
            )}
          </div>

          {/* Tags */}
          <div>
            <label className="mb-1 block text-xs font-semibold text-slate-600">
              Etiquetas (#)
            </label>
            <input
              type="text"
              value={etiquetasInput}
              onChange={(e) => setEtiquetasInput(e.target.value)}
              placeholder="Ej. #herramienta #taller #manual"
              className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm focus:border-teal-500 focus:outline-none"
            />
          </div>

          {/* 3 quick search questions */}
          <div className="rounded-2xl border border-slate-100 bg-slate-50 p-3">
            <p className="mb-2 text-xs font-semibold text-slate-700">
              Filtros rápidos (material, funcionalidad, color)
            </p>
            <div className="grid grid-cols-3 gap-2">
              <div>
                <label className="mb-1 block text-[11px] text-slate-500">
                  Material
                </label>
                <input
                  type="text"
                  value={material}
                  onChange={(e) => setMaterial(e.target.value)}
                  placeholder="Acero"
                  className="w-full rounded-lg border border-slate-200 bg-white px-2 py-1.5 text-xs focus:border-teal-500 focus:outline-none"
                />
              </div>
              <div>
                <label className="mb-1 block text-[11px] text-slate-500">
                  Funcionalidad
                </label>
                <input
                  type="text"
                  value={funcionalidad}
                  onChange={(e) => setFuncionalidad(e.target.value)}
                  placeholder="Atornillar"
                  className="w-full rounded-lg border border-slate-200 bg-white px-2 py-1.5 text-xs focus:border-teal-500 focus:outline-none"
                />
              </div>
              <div>
                <label className="mb-1 block text-[11px] text-slate-500">
                  Color
                </label>
                <input
                  type="text"
                  value={color}
                  onChange={(e) => setColor(e.target.value)}
                  placeholder="Rojo"
                  className="w-full rounded-lg border border-slate-200 bg-white px-2 py-1.5 text-xs focus:border-teal-500 focus:outline-none"
                />
              </div>
            </div>
          </div>

          {error && (
            <p className="rounded-xl bg-red-50 px-3 py-2 text-xs font-medium text-red-700">
              {error}
            </p>
          )}

          <button
            type="submit"
            disabled={saving}
            className="flex w-full items-center justify-center gap-2 rounded-2xl bg-teal-600 py-3 text-sm font-semibold text-white shadow-sm hover:bg-teal-700 disabled:opacity-50"
          >
            <Save className="h-4 w-4" />
            {saving
              ? 'Guardando...'
              : isEditing
                ? 'Actualizar artículo'
                : 'Guardar artículo'}
          </button>
        </form>
      </div>

      {rawImageSrc && (
        <PhotoCropperModal
          imageSrc={rawImageSrc}
          onCancel={closeRawCropper}
          onConfirm={({ fotoRecortada: nextFoto, previewUrl: nextPreview }) => {
            setFotoRecortada(nextFoto);
            setPreviewUrl((prev) => {
              if (prev) URL.revokeObjectURL(prev);
              return nextPreview;
            });
            closeRawCropper();
          }}
        />
      )}
    </div>
  );
}
