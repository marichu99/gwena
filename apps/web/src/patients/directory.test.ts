import { describe, expect, it } from 'vitest';
import { emptyDraft } from './patient';
import { fromPatientView, notConnectedDirectory, sampleDirectory } from './directory';
import { SAMPLE_PATIENTS } from './sample-patients';

describe('sampleDirectory', () => {
  const dir = () => sampleDirectory(SAMPLE_PATIENTS, 0);

  it('finds by a registry ID type that maps to a Kenya Core identifier', async () => {
    const d = dir();
    const withId = SAMPLE_PATIENTS.find((p) => p.identifiers.nationalId)!;
    const id = withId.identifiers.nationalId!;
    const r = await d.search({ type: 'NATIONAL_ID', value: ` ${id} ` });
    expect(r.status === 'ok' && r.patients.map((p) => p.id)).toEqual([withId.id]);
    const none = await d.search({ type: 'REFUGEE_ID', value: id });
    expect(none.status === 'ok' && none.patients).toEqual([]);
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
    expect(await notConnectedDirectory.search({ type: 'NATIONAL_ID', value: '1' })).toEqual({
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

describe('fromPatientView', () => {
  it('maps the registry patient, keeping the CR id out of the local key', () => {
    const p = fromPatientView(
      {
        crId: 'CR123',
        firstName: 'Amina',
        middleName: null,
        lastName: 'Otieno',
        gender: 'FEMALE',
        dateOfBirth: '1990-04-02T00:00:00',
        phone: null,
        identifiers: [
          { type: 'ClientRegistry ID', number: 'CR123' },
          { type: 'National ID', number: '12345678' },
        ],
      },
      'r1abc',
    );
    expect(p).toMatchObject({
      id: 'r1abc',
      crId: 'CR123',
      sex: 'female',
      birthDate: '1990-04-02',
      registryIds: [
        { type: 'ClientRegistry ID', value: 'CR123' },
        { type: 'National ID', value: '12345678' },
      ],
    });
    expect(p.otherNames).toBeUndefined();
  });

  it('drops dates and sexes it cannot read instead of guessing', () => {
    const p = fromPatientView(
      { crId: 'x', gender: 'dunno', dateOfBirth: '02/04/1990', identifiers: [] },
      'k',
    );
    expect(p.sex).toBe('unknown');
    expect(p.birthDate).toBe('');
  });
});
