import { describe, expect, it } from 'vitest';
import {
  buildSearchIndex,
  normalizeTags,
  normalizeText,
  recalculateItemMetadata,
} from '../index';
import type { Item } from '../types';

describe('searchIndex', () => {
  it('normaliza texto eliminando acentos y mayúsculas', () => {
    expect(normalizeText('  Cinta Métrica  ')).toBe('cinta metrica');
    expect(normalizeText('Plástico')).toBe('plastico');
  });

  it('normaliza etiquetas en minúsculas sin # y sin duplicados', () => {
    expect(
      normalizeTags(['#Herramienta', 'MANUAL', ' #herramienta ', ''])
    ).toEqual(['herramienta', 'manual']);
  });

  it('genera tokens únicos de nombre, etiquetas y busquedaRapida', () => {
    const tokens = buildSearchIndex({
      nombre: 'Destornillador Phillips #2',
      etiquetas: ['herramienta', 'taller'],
      busquedaRapida: {
        material: 'Acero',
        funcionalidad: 'Atornillar',
        color: 'Rojo',
      },
    });

    expect(tokens).toEqual(
      expect.arrayContaining([
        'destornillador',
        'phillips',
        '2',
        'herramienta',
        'taller',
        'acero',
        'atornillar',
        'rojo',
      ])
    );
    expect(new Set(tokens).size).toBe(tokens.length);
  });

  it('recalcula searchIndex y updatedAt automáticamente', () => {
    const item: Item = {
      id: 'item-1',
      containerId: 'cont-1',
      nombre: 'Llave Inglesa',
      cantidad: 1,
      fotoRecortada: { localPath: '' },
      etiquetas: ['#Plomería', 'TALLER'],
      busquedaRapida: {
        material: 'Acero ',
        funcionalidad: ' Ajustar',
        color: 'Plateado',
      },
      searchIndex: [],
      createdAt: 1000,
      updatedAt: 1000,
    };

    const updated = recalculateItemMetadata(item, 2500);

    expect(updated.updatedAt).toBe(2500);
    expect(updated.etiquetas).toEqual(['plomería', 'taller']);
    expect(updated.busquedaRapida).toEqual({
      material: 'Acero',
      funcionalidad: 'Ajustar',
      color: 'Plateado',
    });
    expect(updated.searchIndex).toEqual(
      expect.arrayContaining(['llave', 'inglesa', 'plomeria', 'taller', 'acero', 'ajustar', 'plateado'])
    );
  });
});
