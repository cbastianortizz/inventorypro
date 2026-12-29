import { useEffect, useState } from 'react';
import QRCode from 'qrcode';
import { Download, Printer, QrCode, X } from 'lucide-react';
import { getContainerTypeLabel, type Container } from '../db';

interface QrLabelGeneratorProps {
  container: Container;
  onClose?: () => void;
}

export function QrLabelGenerator({ container, onClose }: QrLabelGeneratorProps) {
  const [qrDataUrl, setQrDataUrl] = useState<string>('');
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    QRCode.toDataURL(container.codigoQR, {
      width: 320,
      margin: 2,
      color: {
        dark: '#0f172a',
        light: '#ffffff',
      },
    })
      .then((url) => {
        if (active) setQrDataUrl(url);
      })
      .catch(() => {
        if (active) setError('No se pudo generar el código QR');
      });

    return () => {
      active = false;
    };
  }, [container.codigoQR]);

  const handleDownloadPng = async () => {
    if (!qrDataUrl) return;

    const canvas = document.createElement('canvas');
    canvas.width = 480;
    canvas.height = 580;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    ctx.fillStyle = '#ffffff';
    ctx.fillRect(0, 0, canvas.width, canvas.height);

    ctx.strokeStyle = '#0d9488';
    ctx.lineWidth = 6;
    ctx.strokeRect(12, 12, canvas.width - 24, canvas.height - 24);

    ctx.fillStyle = '#0f172a';
    ctx.font = 'bold 26px system-ui, sans-serif';
    ctx.textAlign = 'center';
    ctx.fillText(container.nombre.slice(0, 28), canvas.width / 2, 62);

    ctx.fillStyle = '#0d9488';
    ctx.font = '600 18px system-ui, sans-serif';
    const tipoLabel = getContainerTypeLabel(
      container.tipo,
      container.tipoPersonalizado
    ).toUpperCase();
    ctx.fillText(
      `${tipoLabel}${container.descripcionZona ? ` · ${container.descripcionZona.slice(0, 24)}` : ''}`,
      canvas.width / 2,
      94
    );

    const img = new Image();
    img.src = qrDataUrl;
    await new Promise<void>((resolve) => {
      img.onload = () => resolve();
    });
    ctx.drawImage(img, 80, 120, 320, 320);

    ctx.fillStyle = '#64748b';
    ctx.font = '14px monospace';
    ctx.fillText(container.codigoQR, canvas.width / 2, 480);

    ctx.fillStyle = '#0284c7';
    ctx.font = 'bold 16px system-ui, sans-serif';
    ctx.fillText('InventoryPro', canvas.width / 2, 536);

    const link = document.createElement('a');
    const safeName = container.nombre.toLowerCase().replace(/[^a-z0-9]+/g, '-');
    link.download = `etiqueta-${safeName || container.id}.png`;
    link.href = canvas.toDataURL('image/png');
    link.click();
  };

  const handlePrint = () => {
    window.print();
  };

  return (
    <div className="rounded-2xl border border-teal-200 bg-white p-4 shadow-sm">
      <div className="mb-3 flex items-center justify-between">
        <div className="flex items-center gap-2 text-slate-900">
          <QrCode className="h-4 w-4 text-teal-600" />
          <h3 className="text-sm font-semibold">Etiqueta QR</h3>
        </div>
        {onClose && (
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg p-1 text-slate-500 hover:bg-slate-100"
            aria-label="Cerrar etiqueta"
          >
            <X className="h-4 w-4" />
          </button>
        )}
      </div>

      <div className="flex flex-col items-center rounded-xl border border-dashed border-slate-300 bg-slate-50 p-4 text-center print:border-solid print:bg-white">
        <p className="text-sm font-bold text-slate-900">{container.nombre}</p>
        <p className="text-xs font-medium text-teal-700 uppercase">
          {getContainerTypeLabel(container.tipo, container.tipoPersonalizado)}
          {container.descripcionZona ? ` · ${container.descripcionZona}` : ''}
        </p>

        {error ? (
          <p className="my-6 text-xs text-red-600">{error}</p>
        ) : qrDataUrl ? (
          <img
            src={qrDataUrl}
            alt={`QR de ${container.nombre}`}
            className="my-3 h-48 w-48 rounded-lg bg-white p-2 shadow-xs"
          />
        ) : (
          <div className="my-3 h-48 w-48 animate-pulse rounded-lg bg-slate-200" />
        )}

        <code className="max-w-full truncate text-[11px] text-slate-500">
          {container.codigoQR}
        </code>
      </div>

      <div className="mt-3 flex gap-2 print:hidden">
        <button
          type="button"
          onClick={handleDownloadPng}
          disabled={!qrDataUrl}
          className="flex flex-1 items-center justify-center gap-1.5 rounded-xl bg-teal-600 px-3 py-2 text-xs font-semibold text-white hover:bg-teal-700 disabled:opacity-50"
        >
          <Download className="h-4 w-4" />
          Descargar PNG
        </button>
        <button
          type="button"
          onClick={handlePrint}
          disabled={!qrDataUrl}
          className="flex flex-1 items-center justify-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3 py-2 text-xs font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-50"
        >
          <Printer className="h-4 w-4" />
          Imprimir
        </button>
      </div>
    </div>
  );
}
