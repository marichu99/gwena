import { describe, expect, it } from 'vitest';
import { matchesFormat, normalizeIdentifier } from './identifiers';

describe('normalizeIdentifier', () => {
  it.each([
    ['0712 345 678', '+254712345678'],
    ['0112-345-678', '+254112345678'],
    ['254712345678', '+254712345678'],
    ['+254 712 345 678', '+254712345678'],
    ['712345678', '712345678'],
  ])('phone %s -> %s', (raw, expected) => {
    expect(normalizeIdentifier('phone', raw)).toBe(expected);
  });

  it('upper-cases SHA and household prefixes and strips spaces', () => {
    expect(normalizeIdentifier('shaNumber', ' cr2026080100001-1 ')).toBe('CR2026080100001-1');
    expect(normalizeIdentifier('householdNumber', 'hh 1715234500012-3')).toBe('HH1715234500012-3');
  });
});

describe('matchesFormat (Kenya Core IG invariants)', () => {
  it.each([
    ['nationalId', '23456781', true],
    ['nationalId', '2345678', false],
    ['phone', '+254712345678', true],
    ['phone', '+25471234567', false],
    ['shaNumber', 'CR2026080100001-1', true],
    ['shaNumber', 'CR202608010000-1', false],
    ['householdNumber', 'HH1715234500012-3', true],
    ['householdNumber', 'HH1715234500012', false],
  ] as const)('%s %s -> %s', (kind, value, ok) => {
    expect(matchesFormat(kind, value)).toBe(ok);
  });
});
