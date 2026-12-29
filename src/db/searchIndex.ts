import type { BusquedaRapida } from './types';

/**
 * Normalizes text for accent-insensitive, case-insensitive indexing and matching.
 */
export function normalizeText(value: string): string {
  return value
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase()
    .trim();
}

/**
 * Normalizes a list of tags to lowercase without leading `#`, deduplicated.
 */
export function normalizeTags(etiquetas: string[]): string[] {
  const seen = new Set<string>();
  const result: string[] = [];

  for (const raw of etiquetas) {
    const cleaned = raw.trim().replace(/^#+/, '').toLowerCase();
    if (cleaned && !seen.has(cleaned)) {
      seen.add(cleaned);
      result.push(cleaned);
    }
  }

  return result;
}

/**
 * Splits a string into normalized alphanumeric tokens.
 */
export function tokenizeText(value: string): string[] {
  const normalized = normalizeText(value);
  if (!normalized) return [];
  return normalized.split(/[^a-z0-9]+/).filter(Boolean);
}

export interface SearchIndexSource {
  nombre: string;
  etiquetas: string[];
  busquedaRapida: BusquedaRapida;
}

/**
 * Builds deduplicated searchIndex tokens from nombre, etiquetas, material,
 * funcionalidad, and color.
 */
export function buildSearchIndex(source: SearchIndexSource): string[] {
  const tokens = new Set<string>();

  const fields = [
    source.nombre,
    ...source.etiquetas,
    source.busquedaRapida.material,
    source.busquedaRapida.funcionalidad,
    source.busquedaRapida.color,
  ];

  for (const field of fields) {
    for (const token of tokenizeText(field)) {
      tokens.add(token);
    }
  }

  return Array.from(tokens);
}
