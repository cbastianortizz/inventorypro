export type HistoryEventType =
  | 'scan'
  | 'item_created'
  | 'item_updated'
  | 'container_created';

export interface HistoryEntry {
  id: string;
  type: HistoryEventType;
  title: string;
  subtitle: string;
  containerId?: string;
  itemId?: string;
  codigoQR?: string;
  stockInfo?: string;
  timestamp: number;
}

const HISTORY_STORAGE_KEY = 'inventorypro_recent_history_v1';
const MAX_HISTORY_ITEMS = 30;

function safeReadStorage(): HistoryEntry[] {
  if (typeof window === 'undefined' || !window.localStorage) return [];
  try {
    const raw = window.localStorage.getItem(HISTORY_STORAGE_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? (parsed as HistoryEntry[]) : [];
  } catch {
    return [];
  }
}

function safeWriteStorage(entries: HistoryEntry[]): void {
  if (typeof window === 'undefined' || !window.localStorage) return;
  try {
    window.localStorage.setItem(HISTORY_STORAGE_KEY, JSON.stringify(entries));
  } catch {
    // Ignore storage quota errors
  }
}

export function getHistory(): HistoryEntry[] {
  return safeReadStorage();
}

export function addHistoryEntry(
  entry: Omit<HistoryEntry, 'id' | 'timestamp'>
): HistoryEntry[] {
  const existing = safeReadStorage();
  const newEntry: HistoryEntry = {
    ...entry,
    id: `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`,
    timestamp: Date.now(),
  };

  const next = [newEntry, ...existing].slice(0, MAX_HISTORY_ITEMS);
  safeWriteStorage(next);
  return next;
}

export function getLastScanEntry(): HistoryEntry | null {
  const entries = safeReadStorage();
  return entries.find((e) => e.type === 'scan') ?? entries[0] ?? null;
}

export function clearHistory(): void {
  safeWriteStorage([]);
}
