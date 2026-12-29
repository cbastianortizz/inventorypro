import {
  db,
  normalizeTags,
  normalizeText,
  tokenizeText,
  type Container,
  type InventoryDatabase,
  type Item,
} from '../db';

export interface SearchFilters {
  query?: string;
  etiquetas?: string[];
  material?: string;
  funcionalidad?: string;
  color?: string;
  containerId?: string;
}

export interface SearchResultItem {
  item: Item;
  containerName: string;
  containerPath: string;
}

export interface SearchResult {
  results: SearchResultItem[];
  durationMs: number;
  totalCount: number;
}

export interface QuickFilterOptions {
  materiales: string[];
  funcionalidades: string[];
  colores: string[];
  etiquetas: string[];
}

export interface ParsedQuery {
  textTokens: string[];
  inlineTags: string[];
}

/**
 * Splits a raw search query into inline #tags and free-text tokens.
 */
export function parseSearchQuery(rawQuery: string): ParsedQuery {
  const inlineTags: string[] = [];
  const remainingParts: string[] = [];

  for (const part of rawQuery.trim().split(/\s+/)) {
    if (!part) continue;
    if (part.startsWith('#') && part.length > 1) {
      inlineTags.push(part);
    } else {
      remainingParts.push(part);
    }
  }

  return {
    textTokens: tokenizeText(remainingParts.join(' ')),
    inlineTags: normalizeTags(inlineTags),
  };
}

/**
 * Resolves the display name and full hierarchical path for a container.
 */
export function resolveContainerPath(
  containerId: string,
  containerMap: Map<string, Container>
): { containerName: string; containerPath: string } {
  const start = containerMap.get(containerId);
  if (!start) {
    return {
      containerName: 'Contenedor desconocido',
      containerPath: 'Contenedor desconocido',
    };
  }

  const segments: string[] = [];
  const visited = new Set<string>();
  let current: Container | undefined = start;

  while (current && !visited.has(current.id)) {
    visited.add(current.id);
    segments.unshift(current.nombre);
    current = current.parentContainerId
      ? containerMap.get(current.parentContainerId)
      : undefined;
  }

  return {
    containerName: start.nombre,
    containerPath: segments.join(' > '),
  };
}

/**
 * Fast synchronous in-memory filtering over precomputed searchIndex tokens,
 * exact quick filters (material, funcionalidad, color), and #etiquetas.
 */
export function filterItemsInMemory(
  items: Item[],
  containerMap: Map<string, Container>,
  filters: SearchFilters
): SearchResultItem[] {
  const { textTokens, inlineTags } = parseSearchQuery(filters.query ?? '');
  const requiredTags = normalizeTags([
    ...(filters.etiquetas ?? []),
    ...inlineTags,
  ]);

  const materialFilter = filters.material ? normalizeText(filters.material) : '';
  const funcionalidadFilter = filters.funcionalidad
    ? normalizeText(filters.funcionalidad)
    : '';
  const colorFilter = filters.color ? normalizeText(filters.color) : '';

  const results: SearchResultItem[] = [];

  for (const item of items) {
    if (filters.containerId && item.containerId !== filters.containerId) {
      continue;
    }

    if (
      materialFilter &&
      normalizeText(item.busquedaRapida.material) !== materialFilter
    ) {
      continue;
    }

    if (
      funcionalidadFilter &&
      normalizeText(item.busquedaRapida.funcionalidad) !== funcionalidadFilter
    ) {
      continue;
    }

    if (colorFilter && normalizeText(item.busquedaRapida.color) !== colorFilter) {
      continue;
    }

    if (requiredTags.length > 0) {
      const itemTagSet = new Set(item.etiquetas.map((t) => normalizeText(t)));
      const hasAllTags = requiredTags.every((tag) =>
        itemTagSet.has(normalizeText(tag))
      );
      if (!hasAllTags) {
        continue;
      }
    }

    if (textTokens.length > 0) {
      const matchesAllTokens = textTokens.every((qToken) =>
        item.searchIndex.some((idxToken) => idxToken.startsWith(qToken))
      );
      if (!matchesAllTokens) {
        continue;
      }
    }

    const { containerName, containerPath } = resolveContainerPath(
      item.containerId,
      containerMap
    );

    results.push({
      item,
      containerName,
      containerPath,
    });
  }

  return results;
}

/**
 * Executes an offline search against IndexedDB and returns matching items
 * enriched with their container name and hierarchy path.
 */
export async function searchInventory(
  filters: SearchFilters = {},
  database: InventoryDatabase = db
): Promise<SearchResult> {
  const start = performance.now();

  const [items, containers] = await Promise.all([
    database.items.toArray(),
    database.containers.toArray(),
  ]);

  const containerMap = new Map<string, Container>(
    containers.map((c) => [c.id, c])
  );

  const results = filterItemsInMemory(items, containerMap, filters);
  results.sort((a, b) => b.item.updatedAt - a.item.updatedAt);

  const durationMs = performance.now() - start;

  return {
    results,
    durationMs,
    totalCount: results.length,
  };
}

/**
 * Returns sorted distinct values for quick filter chips and tag suggestions.
 */
export async function getQuickFilterOptions(
  database: InventoryDatabase = db
): Promise<QuickFilterOptions> {
  const items = await database.items.toArray();
  const materiales = new Set<string>();
  const funcionalidades = new Set<string>();
  const colores = new Set<string>();
  const etiquetas = new Set<string>();

  for (const item of items) {
    if (item.busquedaRapida.material) {
      materiales.add(item.busquedaRapida.material);
    }
    if (item.busquedaRapida.funcionalidad) {
      funcionalidades.add(item.busquedaRapida.funcionalidad);
    }
    if (item.busquedaRapida.color) {
      colores.add(item.busquedaRapida.color);
    }
    for (const tag of item.etiquetas) {
      etiquetas.add(tag);
    }
  }

  const sortAlpha = (set: Set<string>) =>
    Array.from(set).sort((a, b) => a.localeCompare(b, 'es'));

  return {
    materiales: sortAlpha(materiales),
    funcionalidades: sortAlpha(funcionalidades),
    colores: sortAlpha(colores),
    etiquetas: sortAlpha(etiquetas),
  };
}
