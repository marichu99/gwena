import { describe, expect, it } from 'vitest';
import en from './en.json';
import sw from './sw.json';

function keys(obj: object, prefix = ''): string[] {
  return Object.entries(obj).flatMap(([k, v]) =>
    typeof v === 'object' && v !== null ? keys(v, `${prefix}${k}.`) : [`${prefix}${k}`],
  );
}

describe('i18n catalogs', () => {
  it('Swahili has every English key', () => {
    expect(keys(sw).sort()).toEqual(keys(en).sort());
  });
});
