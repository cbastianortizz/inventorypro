import { useEffect, useId, useRef, useState } from 'react';
import { Html5Qrcode } from 'html5-qrcode';
import { AlertCircle, Camera, Flashlight, FlashlightOff, RefreshCw } from 'lucide-react';

interface QrScannerProps {
  onScan: (decodedText: string) => void;
  paused?: boolean;
}

function stopVideoTracksInElement(elementId: string): void {
  const el = document.getElementById(elementId);
  if (!el) return;
  const videos = el.querySelectorAll('video');
  videos.forEach((video) => {
    const stream = video.srcObject as MediaStream | null;
    if (stream) {
      stream.getTracks().forEach((track) => {
        try {
          track.stop();
        } catch {
          // Ignore track stop errors
        }
      });
      video.srcObject = null;
    }
  });
  el.innerHTML = '';
}

function mapCameraError(err: unknown): string {
  const message = err instanceof Error ? err.message : String(err);
  if (message.includes('NotAllowedError') || message.toLowerCase().includes('permission')) {
    return 'Permiso de cámara denegado. Habilita el acceso a la cámara en tu navegador para escanear códigos QR.';
  }
  if (message.includes('NotFoundError') || message.toLowerCase().includes('not found')) {
    return 'No se detectó ninguna cámara disponible en este dispositivo.';
  }
  if (message.includes('NotReadableError')) {
    return 'La cámara está siendo usada por otra aplicación.';
  }
  return 'No se pudo iniciar el escáner QR. Verifica los permisos e intenta de nuevo.';
}

export function QrScanner({ onScan, paused = false }: QrScannerProps) {
  const rawId = useId().replace(/:/g, '');
  const elementId = `qr-reader-${rawId}`;

  const scannerRef = useRef<Html5Qrcode | null>(null);
  const lastScanRef = useRef<{ text: string; at: number }>({ text: '', at: 0 });
  const onScanRef = useRef(onScan);
  onScanRef.current = onScan;

  const [status, setStatus] = useState<'starting' | 'active' | 'error'>('starting');
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [torchSupported, setTorchSupported] = useState(false);
  const [torchOn, setTorchOn] = useState(false);
  const [manualCode, setManualCode] = useState('');
  const [retryCount, setRetryCount] = useState(0);

  useEffect(() => {
    if (paused) return;

    const hostEl = document.getElementById(elementId);
    if (hostEl) {
      hostEl.innerHTML = '';
    }

    let cancelled = false;
    let started = false;
    const scanner = new Html5Qrcode(elementId, { verbose: false });
    scannerRef.current = scanner;

    setStatus('starting');
    setErrorMsg(null);
    setTorchSupported(false);
    setTorchOn(false);

    const startPromise = scanner
      .start(
        { facingMode: 'environment' },
        {
          fps: 10,
          qrbox: { width: 220, height: 220 },
        },
        (decodedText) => {
          if (cancelled) return;
          const now = Date.now();
          if (
            lastScanRef.current.text === decodedText &&
            now - lastScanRef.current.at < 2000
          ) {
            return;
          }
          lastScanRef.current = { text: decodedText, at: now };
          onScanRef.current(decodedText.trim());
        },
        () => {
          // Ignore per-frame decode misses
        }
      )
      .then(() => {
        started = true;
        if (cancelled) {
          return scanner
            .stop()
            .then(() => scanner.clear())
            .catch(() => {});
        }
        setStatus('active');
        try {
          const caps = scanner.getRunningTrackCameraCapabilities();
          const torch = caps.torchFeature();
          setTorchSupported(torch.isSupported());
        } catch {
          setTorchSupported(false);
        }
      })
      .catch((err) => {
        if (cancelled) return;
        setStatus('error');
        setErrorMsg(mapCameraError(err));
      });

    return () => {
      cancelled = true;
      scannerRef.current = null;

      if (started && scanner.isScanning) {
        scanner
          .stop()
          .then(() => scanner.clear())
          .catch(() => {})
          .finally(() => stopVideoTracksInElement(elementId));
      } else {
        void startPromise.finally(() => {
          if (scanner.isScanning) {
            scanner
              .stop()
              .then(() => scanner.clear())
              .catch(() => {})
              .finally(() => stopVideoTracksInElement(elementId));
          } else {
            try {
              scanner.clear();
            } catch {
              // Ignore if already cleared
            }
            stopVideoTracksInElement(elementId);
          }
        });
      }
    };
  }, [elementId, paused, retryCount]);

  const toggleTorch = async () => {
    const scanner = scannerRef.current;
    if (!scanner || !torchSupported) return;

    try {
      const torch = scanner.getRunningTrackCameraCapabilities().torchFeature();
      const next = !torchOn;
      await torch.apply(next);
      setTorchOn(next);
    } catch {
      setTorchSupported(false);
    }
  };

  const handleManualSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const cleaned = manualCode.trim();
    if (!cleaned) return;
    onScan(cleaned);
    setManualCode('');
  };

  return (
    <div className="flex flex-col gap-3">
      <div className="relative aspect-square w-full overflow-hidden rounded-2xl border border-teal-200 bg-slate-950 shadow-sm">
        <div id={elementId} className="qr-scanner-viewport" />

        {/* Single centered QR guide overlay */}
        {status === 'active' && (
          <div className="pointer-events-none absolute inset-0 flex items-center justify-center">
            <div className="relative h-56 w-56 rounded-2xl shadow-[0_0_0_9999px_rgba(2,6,23,0.45)]">
              <span className="absolute top-0 left-0 h-7 w-7 rounded-tl-2xl border-t-4 border-l-4 border-white" />
              <span className="absolute top-0 right-0 h-7 w-7 rounded-tr-2xl border-t-4 border-r-4 border-white" />
              <span className="absolute bottom-0 left-0 h-7 w-7 rounded-bl-2xl border-b-4 border-l-4 border-white" />
              <span className="absolute right-0 bottom-0 h-7 w-7 rounded-br-2xl border-r-4 border-b-4 border-white" />
            </div>
          </div>
        )}

        {status === 'starting' && (
          <div className="absolute inset-0 flex flex-col items-center justify-center gap-2 bg-slate-950/80 text-white">
            <Camera className="h-7 w-7 animate-pulse text-teal-400" />
            <p className="text-xs font-medium">Iniciando cámara trasera...</p>
          </div>
        )}

        {status === 'error' && (
          <div className="absolute inset-0 flex flex-col items-center justify-center gap-3 bg-slate-900/95 p-5 text-center text-white">
            <AlertCircle className="h-8 w-8 text-amber-400" />
            <p className="text-xs leading-relaxed text-slate-200">{errorMsg}</p>
            <button
              type="button"
              onClick={() => setRetryCount((c) => c + 1)}
              className="inline-flex items-center gap-1.5 rounded-xl bg-teal-600 px-3.5 py-2 text-xs font-semibold text-white hover:bg-teal-700"
            >
              <RefreshCw className="h-3.5 w-3.5" />
              Reintentar cámara
            </button>
          </div>
        )}

        {status === 'active' && torchSupported && (
          <button
            type="button"
            onClick={toggleTorch}
            className="absolute right-3 bottom-3 z-10 inline-flex items-center gap-1.5 rounded-full bg-slate-900/75 px-3 py-2 text-xs font-medium text-white backdrop-blur-xs hover:bg-slate-900"
            aria-label={torchOn ? 'Apagar linterna' : 'Encender linterna'}
          >
            {torchOn ? (
              <FlashlightOff className="h-4 w-4 text-amber-300" />
            ) : (
              <Flashlight className="h-4 w-4 text-teal-300" />
            )}
            {torchOn ? 'Apagar' : 'Linterna'}
          </button>
        )}
      </div>

      <form onSubmit={handleManualSubmit} className="flex gap-2">
        <input
          type="text"
          value={manualCode}
          onChange={(e) => setManualCode(e.target.value)}
          placeholder="O ingresa código QR (ej. inv://c/...)"
          className="flex-1 rounded-xl border border-slate-200 bg-white px-3 py-2 text-xs text-slate-900 placeholder:text-slate-400 focus:border-teal-500 focus:outline-none"
        />
        <button
          type="submit"
          className="rounded-xl bg-sky-600 px-3 py-2 text-xs font-semibold text-white hover:bg-sky-700"
        >
          Abrir
        </button>
      </form>
    </div>
  );
}
