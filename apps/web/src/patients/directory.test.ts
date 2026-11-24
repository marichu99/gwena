import { describe, expect, it } from 'vitest';
import { emptyDraft } from './patient';
import { notConnectedDirectory, sampleDirectory } from './directory';
import { SAMPLE_PATIENTS } from './sample-patients';

describe('sampleDirectory', () => {
  const dir = () => sampleDirectory(SAMPLE_PATIENTS, 0);

  it('finds by identifier after normalising what was typed', async () => {
    const r = await dir().search({ by: 'identifier', kind: 'phone', value: '0722 904 417' });
    expect(r.status === 'ok' && r.patients.map((p) => p.id)).toEqual(['s2']);
  });

  it('finds by any part of the name, ignoring case and accents, narrowed by birth date', async () => {
    const d = dir();
    const all = await d.search({ by: 'name', name: 'wanjiru' });
    expect(all.status === 'ok' && all.patients.map((p) => p.id)).toEqual(['s2', 's3']);
    const one = await d.search({ by: 'name', name: 'WANJIRU', birthDate: '2001-02-17' });
    expect(one.status === 'ok' && one.patients.map((p) => p.id)).toEqual(['s3']);
  });

  it('registers into memory with normalised identifiers', async () => {
    const d = dir();
    const draft = {
      ...emptyDraft(),
      givenName: ' Achieng ',
      familyName: 'Odhiambo',
      sex: 'female' as const,
    };
    draft.birthDate = '1999-06-01';
    draft.identifiers.phone = '0700 111 222';
    const r = await d.register(draft);
    expect(r.status).toBe('ok');
    if (r.status !== 'ok') return;
    expect(r.patient).toMatchObject({
      givenName: 'Achieng',
      identifiers: { phone: '+254700111222' },
    });
    expect(await d.get(r.patient.id)).toEqual(r.patient);
  });
});

describe('notConnectedDirectory', () => {
  it('reports not connected instead of pretending', async () => {
    expect(await notConnectedDirectory.search({ by: 'name', name: 'x' })).toEqual({
      status: 'not-connected',
    });
    expect(await notConnectedDirectory.register(emptyDraft())).toEqual({ status: 'not-connected' });
  });
});

describe('sampleDirectory unidentified arrivals', () => {
  it('creates a record with a temporary reference and no identifiers', async () => {
    const d = sampleDirectory(SAMPLE_PATIENTS, 0);
    const r = await d.registerUnidentified({
      sex: 'male',
      approxAge: '40',
      description: 'Brought in by ambulance',
    });
    expect(r.status === 'ok' && r.patient).toMatchObject({
      identifiers: {},
      unidentified: { reference: expect.stringMatching(/^U-\d{8}-001$/), approxAgeYears: 40 },
    });
  });
});
