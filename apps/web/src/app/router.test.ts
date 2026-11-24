import { describe, expect, it } from 'vitest';
import { parseRoute } from './router';

describe('parseRoute', () => {
  it.each([
    ['', { name: 'find' }],
    ['#/patients', { name: 'find' }],
    ['#/patients/new', { name: 'register' }],
    ['#/patients/s2', { name: 'patient', id: 's2' }],
    ['#/patients/../x', { name: 'notFound' }],
    ['#/billing', { name: 'notFound' }],
  ])('%s', (hash, route) => {
    expect(parseRoute(hash)).toEqual(route);
  });
});
