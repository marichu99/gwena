import { describe, expect, it } from 'vitest';
import { ageOf, checkDraft, emptyDraft, parseIsoDate, todayIso } from './patient';

const TODAY = '2026-11-24';

const valid = () => ({
  ...emptyDraft(),
  givenName: 'Wanjiru',
  familyName: 'Kamau',
  sex: 'female' as const,
  birthDate: '1984-11-02',
  identifiers: { ...emptyDraft().identifiers, nationalId: '23456781' },
});

describe('checkDraft', () => {
  it('accepts a complete draft', () => {
    expect(checkDraft(valid(), TODAY)).toEqual({ errors: {}, formatWarnings: [] });
  });

  it('requires names, sex, birth date and at least one identifier', () => {
    expect(checkDraft(emptyDraft(), TODAY).errors).toEqual({
      givenName: 'required',
      familyName: 'required',
      sex: 'required',
      birthDate: 'required',
      identifiers: 'noIdentifier',
    });
  });

  it('rejects a future or impossible birth date', () => {
    expect(checkDraft({ ...valid(), birthDate: '2026-11-25' }, TODAY).errors.birthDate).toBe(
      'futureDate',
    );
    expect(checkDraft({ ...valid(), birthDate: '2026-02-30' }, TODAY).errors.birthDate).toBe(
      'invalidDate',
    );
  });

  it('warns, but does not block, on identifier formats', () => {
    const draft = valid();
    draft.identifiers.nationalId = '2345678';
    draft.identifiers.phone = '0712 345 678';
    const result = checkDraft(draft, TODAY);
    expect(result.errors).toEqual({});
    expect(result.formatWarnings).toEqual(['nationalId']);
  });
});

describe('dates and age', () => {
  it('parses strict ISO dates', () => {
    expect(parseIsoDate('2024-02-29')).toBeDefined();
    expect(parseIsoDate('2023-02-29')).toBeUndefined();
    expect(parseIsoDate('24/11/2026')).toBeUndefined();
  });

  it('gives months under one year and whole years after', () => {
    expect(ageOf('2026-03-24', TODAY)).toEqual({ unit: 'months', count: 8 });
    expect(ageOf('1990-11-25', TODAY)).toEqual({ unit: 'years', count: 35 });
    expect(ageOf('1990-11-24', TODAY)).toEqual({ unit: 'years', count: 36 });
  });

  it('formats today in local time', () => {
    expect(todayIso(new Date(2026, 10, 24, 23, 30))).toBe('2026-11-24');
  });
});

describe('unidentified emergency arrivals', () => {
  it('needs a sex (unknown is allowed) and a sensible approximate age if given', async () => {
    const { checkUnidentified } = await import('./patient');
    expect(checkUnidentified({ sex: '', approxAge: '', description: '' })).toEqual({
      sex: 'sexRequired',
    });
    expect(checkUnidentified({ sex: 'unknown', approxAge: '', description: '' })).toEqual({});
    expect(checkUnidentified({ sex: 'male', approxAge: '35', description: '' })).toEqual({});
    expect(checkUnidentified({ sex: 'male', approxAge: '130', description: '' })).toEqual({
      approxAge: 'ageInvalid',
    });
    expect(checkUnidentified({ sex: 'male', approxAge: 'about 30', description: '' })).toEqual({
      approxAge: 'ageInvalid',
    });
  });
});
