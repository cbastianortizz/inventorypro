import { useCallback, useEffect, useState } from 'react';
import {
  BadgeCheck,
  BarChart3,
  Boxes,
  DatabaseBackup,
  Home,
  QrCode,
  Settings,
} from 'lucide-react';
import {
  getContainerByQR,
  getContainerTypeLabel,
  listItemsByContainer,
  seedInitialData,
  type Container,
  type Item,
} from './db';
import { ContainerScanSheet } from './scanner';
import {
  addHistoryEntry,
  downloadInventoryBackup,
  getHistory,
  getLastScanEntry,
  type HistoryEntry,
} from './services';
import { HistoryModal, ItemFormModal } from './components';
import { HomeView, InventoryView, ReportsView, SettingsView } from './views';

type TabKey = 'home' | 'inventory' | 'scan' | 'reports' | 'settings';

export default function App() {
  const [activeTab, setActiveTab] = useState<TabKey>('home');
  const [refreshToken, setRefreshToken] = useState(0);

  // Scan sheet state
  const [scannedCode, setScannedCode] = useState<string | null>(null);
  const [matchedContainer, setMatchedContainer] = useState<Container | null>(null);

  // Inventory selection
  const [selectedContainerId, setSelectedContainerId] = useState<string | null>(
    null
  );

  // Modals
  const [itemModalOpen, setItemModalOpen] = useState(false);
  const [editingItem, setEditingItem] = useState<Item | null>(null);
  const [defaultItemContainerId, setDefaultItemContainerId] = useState<
    string | undefined
  >(undefined);
  const [historyModalOpen, setHistoryModalOpen] = useState(false);

  // History state
  const [historyEntries, setHistoryEntries] = useState<HistoryEntry[]>(() =>
    getHistory()
  );
  const [lastScan, setLastScan] = useState<HistoryEntry | null>(() =>
    getLastScanEntry()
  );
  const [quickBackupToast, setQuickBackupToast] = useState<string | null>(null);

  const bumpRefresh = useCallback(() => {
    setRefreshToken((t) => t + 1);
    setHistoryEntries(getHistory());
    setLastScan(getLastScanEntry());
  }, []);

  useEffect(() => {
    void seedInitialData().then((res) => {
      if (res.seeded) bumpRefresh();
    });
  }, [bumpRefresh]);

  const handleScanCode = async (code: string) => {
    const found = await getContainerByQR(code);
    setScannedCode(code);
    setMatchedContainer(found ?? null);

    if (found) {
      const containerItems = await listItemsByContainer(found.id);
      const totalUnits = containerItems.reduce((s, it) => s + it.cantidad, 0);
      const tipoLabel = getContainerTypeLabel(
        found.tipo,
        found.tipoPersonalizado
      ).toUpperCase();
      addHistoryEntry({
        type: 'scan',
        title: found.nombre,
        subtitle: `${tipoLabel} · ${containerItems.length} artículos`,
        containerId: found.id,
        codigoQR: found.codigoQR,
        stockInfo: `${totalUnits} uds`,
      });
    } else {
      addHistoryEntry({
        type: 'scan',
        title: 'QR no registrado',
        subtitle: code,
        codigoQR: code,
      });
    }
    bumpRefresh();
  };

  const openAddItem = (containerId?: string) => {
    setEditingItem(null);
    setDefaultItemContainerId(containerId);
    setItemModalOpen(true);
  };

  const openEditItem = (item: Item) => {
    setEditingItem(item);
    setDefaultItemContainerId(item.containerId);
    setItemModalOpen(true);
  };

  const handleQuickBackup = async () => {
    try {
      const payload = await downloadInventoryBackup();
      setQuickBackupToast(
        `Respaldo descargado: ${payload.containers.length} cont. y ${payload.items.length} art.`
      );
      setTimeout(() => setQuickBackupToast(null), 3500);
    } catch {
      setQuickBackupToast('No se pudo generar el respaldo JSON');
      setTimeout(() => setQuickBackupToast(null), 3500);
    }
  };

  const openContainerInInventory = (containerId: string) => {
    setSelectedContainerId(containerId);
    setActiveTab('inventory');
  };

  const isScannerView = activeTab === 'home' || activeTab === 'scan';

  return (
    <div className="min-h-dvh bg-slate-200/70">
      <div className="mx-auto flex min-h-dvh max-w-[430px] flex-col bg-slate-50 shadow-xl sm:border-x sm:border-slate-200">
        {/* Compact Header */}
        <header className="sticky top-0 z-30 flex items-center justify-between gap-2 border-b border-slate-200/80 bg-white/95 px-4 py-2.5 backdrop-blur-xs print:hidden">
          <div className="flex min-w-0 items-center gap-2.5">
            <img
              src="./icon-192.png"
              alt="InventoryPro"
              className="h-9 w-9 shrink-0 rounded-xl object-cover shadow-xs"
            />
            <div className="min-w-0">
              <div className="flex items-center gap-1">
                <h1 className="truncate text-sm font-bold tracking-tight text-slate-900">
                  InventoryPro
                </h1>
                <BadgeCheck
                  className="h-4 w-4 shrink-0 text-teal-600"
                  aria-label="Verificado offline"
                />
              </div>
              <p className="truncate text-[10px] font-medium text-teal-700">
                100% Offline · Local • Online local | V1.0 · PWA
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={() => void handleQuickBackup()}
            className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl border border-teal-200 bg-teal-50 text-teal-700 hover:bg-teal-100"
            aria-label="Descargar respaldo JSON rápido"
            title="Descargar respaldo JSON"
          >
            <DatabaseBackup className="h-4 w-4" />
          </button>
        </header>

        {quickBackupToast && (
          <div className="mx-4 mt-2 rounded-xl border border-teal-200 bg-teal-50 px-3 py-2 text-center text-xs font-medium text-teal-800">
            {quickBackupToast}
          </div>
        )}

        {/* Main Scrollable Content */}
        <main className="flex-1 overflow-y-auto px-4 pt-3 pb-24">
          {isScannerView && (
            <HomeView
              refreshToken={refreshToken}
              lastScan={lastScan}
              scannerPaused={
                scannedCode !== null || itemModalOpen || historyModalOpen
              }
              onScanCode={handleScanCode}
              onOpenAddItem={() => openAddItem()}
              onEditItem={openEditItem}
              onOpenAllStock={() => {
                setSelectedContainerId(null);
                setActiveTab('inventory');
              }}
              onOpenHistory={() => setHistoryModalOpen(true)}
              onOpenContainerById={openContainerInInventory}
              onDataChanged={bumpRefresh}
            />
          )}

          {activeTab === 'inventory' && (
            <InventoryView
              refreshToken={refreshToken}
              selectedContainerId={selectedContainerId}
              onSelectContainer={setSelectedContainerId}
              onAddItemInContainer={(cid) => openAddItem(cid)}
              onEditItem={openEditItem}
              onDataChanged={bumpRefresh}
            />
          )}

          {activeTab === 'reports' && (
            <ReportsView
              refreshToken={refreshToken}
              onDataChanged={bumpRefresh}
            />
          )}

          {activeTab === 'settings' && (
            <SettingsView onDataChanged={bumpRefresh} />
          )}
        </main>

        {/* Fixed Bottom Navigation Bar */}
        <nav
          aria-label="Navegación principal"
          className="fixed bottom-0 z-30 w-full max-w-[430px] border-t border-slate-200 bg-white/95 px-2 pt-1.5 pb-2 backdrop-blur-xs print:hidden"
        >
          <div className="grid grid-cols-5 items-end gap-1">
            <NavButton
              label="Home"
              icon={<Home className="h-4 w-4" />}
              active={activeTab === 'home'}
              onClick={() => setActiveTab('home')}
            />
            <NavButton
              label="Inventario"
              icon={<Boxes className="h-4 w-4" />}
              active={activeTab === 'inventory'}
              onClick={() => setActiveTab('inventory')}
            />
            <button
              type="button"
              onClick={() => {
                setScannedCode(null);
                setMatchedContainer(null);
                setActiveTab('scan');
              }}
              className="flex flex-col items-center justify-center gap-0.5 py-1"
            >
              <span
                className={`flex h-10 w-10 items-center justify-center rounded-2xl shadow-sm transition ${
                  activeTab === 'scan'
                    ? 'bg-sky-600 text-white'
                    : 'bg-teal-600 text-white hover:bg-teal-700'
                }`}
              >
                <QrCode className="h-5 w-5" />
              </span>
              <span
                className={`text-[10px] font-semibold ${
                  activeTab === 'scan' ? 'text-sky-700' : 'text-teal-700'
                }`}
              >
                Scan
              </span>
            </button>
            <NavButton
              label="Reportes"
              icon={<BarChart3 className="h-4 w-4" />}
              active={activeTab === 'reports'}
              onClick={() => setActiveTab('reports')}
            />
            <NavButton
              label="Ajustes"
              icon={<Settings className="h-4 w-4" />}
              active={activeTab === 'settings'}
              onClick={() => setActiveTab('settings')}
            />
          </div>
        </nav>
      </div>

      {/* Scanned Container Sheet Modal */}
      {scannedCode && (
        <div className="fixed inset-0 z-40 flex items-end justify-center bg-slate-900/60 p-3 backdrop-blur-xs sm:items-center">
          <div className="max-h-[88dvh] w-full max-w-[430px] overflow-y-auto">
            <ContainerScanSheet
              scannedCode={scannedCode}
              matchedContainer={matchedContainer}
              onContainerCreated={(created) => {
                setMatchedContainer(created);
                const tipoLabel = getContainerTypeLabel(
                  created.tipo,
                  created.tipoPersonalizado
                );
                addHistoryEntry({
                  type: 'container_created',
                  title: created.nombre,
                  subtitle: `Contenedor creado (${tipoLabel})`,
                  containerId: created.id,
                  codigoQR: created.codigoQR,
                });
                bumpRefresh();
              }}
              onClose={() => {
                setScannedCode(null);
                setMatchedContainer(null);
                bumpRefresh();
              }}
            />
          </div>
        </div>
      )}

      {/* Create / Edit Item Modal */}
      {itemModalOpen && (
        <ItemFormModal
          initialItem={editingItem}
          defaultContainerId={defaultItemContainerId}
          onSaved={() => {
            setItemModalOpen(false);
            setEditingItem(null);
            bumpRefresh();
          }}
          onClose={() => {
            setItemModalOpen(false);
            setEditingItem(null);
          }}
        />
      )}

      {/* Recent History Modal */}
      {historyModalOpen && (
        <HistoryModal
          entries={historyEntries}
          onSelectEntry={(entry) => {
            setHistoryModalOpen(false);
            if (entry.containerId) {
              openContainerInInventory(entry.containerId);
            }
          }}
          onCleared={bumpRefresh}
          onClose={() => setHistoryModalOpen(false)}
        />
      )}
    </div>
  );
}

interface NavButtonProps {
  label: string;
  icon: React.ReactNode;
  active: boolean;
  onClick: () => void;
}

function NavButton({ label, icon, active, onClick }: NavButtonProps) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`flex flex-col items-center justify-center gap-1 rounded-xl py-1.5 transition ${
        active ? 'text-teal-700' : 'text-slate-500 hover:text-slate-800'
      }`}
    >
      {icon}
      <span className="text-[10px] font-semibold">{label}</span>
    </button>
  );
}
