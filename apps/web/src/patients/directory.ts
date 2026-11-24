import { normalizeIdentifier, type IdentifierKind } from './identifiers';
import type { Patient, RegistrationDraft, UnidentifiedDraft } from './patient';

export type SearchQuery =
  | { readonly by: 'identifier'; readonly kind: IdentifierKind; readonly value: string }
  | { readonly by: 'name'; readonly name: string; readonly birthDate?: string };

export type SearchOutcome =
  | { readonly status: 'ok'; readonly patients: readonly Patient[] }
  | { readonly status: 'not-connected' };

export type RegisterOutcome =
  { readonly status: 'ok'; readonly patient: Patient } | { readonly status: 'not-connected' };

/** Where the screens get patients from. The screens don't know which implementation they have. */
export interface PatientDirectory {
  /** True for fictional sample data. The shell shows a banner whenever this is true. */
  readonly sample: boolean;
  search(query: SearchQuery): Promise<SearchOutcome>;
  get(id: string): Promise<Patient | undefined>;
  register(draft: RegistrationDraft): Promise<RegisterOutcome>;
  /** Creates a local record for an emergency arrival who can't be identified yet (CLM-13). */
  registerUnidentified(draft: UnidentifiedDraft): Promise<RegisterOutcome>;
}

/**
 * The default until the GWENA API exposes patient search and registration (Phase 1/2). It never
 * calls the network and says so, so the screens show an honest "not connected" state.
 * TODO(phase-1): replace with a client for GWENA's own API, which reaches the Client Registry
 * through hie-core.
 */
export const notConnectedDirectory: PatientDirectory = {
  sample: false,
  search: () => Promise.resolve({ status: 'not-connected' }),
  get: () => Promise.resolve(undefined),
  register: () => Promise.resolve({ status: 'not-connected' }),
  registerUnidentified: () => Promise.resolve({ status: 'not-connected' }),
};

const delay = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms));
const fold = (s: string) => s.normalize('NFKD').replace(/\p{M}/gu, '').toLowerCase();

/** In-memory directory over fictional patients, for design review and demos only. */
export function sampleDirectory(seed: readonly Patient[], latencyMs = 350): PatientDirectory {
  const patients = [...seed];
  let next = patients.length + 1;
  let unidentifiedCount = 1;
  return {
    sample: true,
    async search(query) {
      await delay(latencyMs);
      if (query.by === 'identifier') {
        const wanted = normalizeIdentifier(query.kind, query.value);
        return {
          status: 'ok',
          patients: patients.filter((p) => p.identifiers[query.kind] === wanted),
        };
      }
      const terms = fold(query.name).split(/\s+/).filter(Boolean);
      const found = patients.filter((p) => {
        const name = fold([p.givenName, p.otherNames, p.familyName].join(' '));
        return (
          terms.every((t) => name.includes(t)) &&
          (!query.birthDate || p.birthDate === query.birthDate)
        );
      });
      return { status: 'ok', patients: found };
    },
    async get(id) {
      await delay(latencyMs / 2);
      return patients.find((p) => p.id === id);
    },
    async register(draft) {
      await delay(latencyMs);
      const identifiers: Patient['identifiers'] = {};
      for (const [kind, raw] of Object.entries(draft.identifiers) as [IdentifierKind, string][]) {
        if (raw.trim()) identifiers[kind] = normalizeIdentifier(kind, raw);
      }
      const patient: Patient = {
        id: `s${next++}`,
        givenName: draft.givenName.trim(),
        otherNames: draft.otherNames.trim() || undefined,
        familyName: draft.familyName.trim(),
        sex: draft.sex || 'unknown',
        birthDate: draft.birthDate,
        identifiers,
      };
      patients.push(patient);
      return { status: 'ok', patient };
    },
    async registerUnidentified(draft) {
      await delay(latencyMs);
      const age = draft.approxAge.trim();
      const day = new Date().toISOString().slice(0, 10).replaceAll('-', '');
      const patient: Patient = {
        id: `s${next++}`,
        givenName: '',
        familyName: '',
        sex: draft.sex || 'unknown',
        birthDate: '',
        identifiers: {},
        unidentified: {
          reference: `U-${day}-${String(unidentifiedCount++).padStart(3, '0')}`,
          approxAgeYears: age ? Number(age) : undefined,
          description: draft.description.trim() || undefined,
        },
      };
      patients.push(patient);
      return { status: 'ok', patient };
    },
  };
}
