import { api } from '../api/client';
import { normalizeIdentifier, type IdentifierKind } from './identifiers';
import {
  isoDateFrom,
  sexFromRegistry,
  type Patient,
  type RegistrationDraft,
  type UnidentifiedDraft,
} from './patient';
import { IG_KIND_FOR, REGISTRY_ID_WIRE, type RegistryIdType } from './registry-ids';

/** A registry lookup by one identifier: the registry API has no name or date-of-birth search (OQ-CR-01). */
export interface SearchQuery {
  readonly type: RegistryIdType;
  readonly value: string;
}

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

/** Never calls the network and says so, so the screens show an honest "not connected" state. */
export const notConnectedDirectory: PatientDirectory = {
  sample: false,
  search: () => Promise.resolve({ status: 'not-connected' }),
  get: () => Promise.resolve(undefined),
  register: () => Promise.resolve({ status: 'not-connected' }),
  registerUnidentified: () => Promise.resolve({ status: 'not-connected' }),
};

/** The registry fields GWENA's API returns (PatientLookupController.PatientView). */
export interface PatientView {
  readonly crId: string;
  readonly firstName?: string | null;
  readonly middleName?: string | null;
  readonly lastName?: string | null;
  readonly gender?: string | null;
  readonly dateOfBirth?: string | null;
  readonly phone?: string | null;
  readonly identifiers: readonly { readonly type?: string | null; readonly number: string }[];
}

/** Maps a registry patient for the screens. {@code key} is an opaque local id for the URL. */
export function fromPatientView(v: PatientView, key: string): Patient {
  const ids = [{ type: REGISTRY_ID_WIRE.CLIENT_REGISTRY_ID, value: v.crId }];
  for (const i of v.identifiers) {
    if (i.number && !(i.type === REGISTRY_ID_WIRE.CLIENT_REGISTRY_ID && i.number === v.crId)) {
      ids.push({ type: i.type ?? '', value: i.number });
    }
  }
  return {
    id: key,
    crId: v.crId,
    givenName: v.firstName ?? '',
    otherNames: v.middleName ?? undefined,
    familyName: v.lastName ?? '',
    sex: sexFromRegistry(v.gender ?? undefined),
    birthDate: isoDateFrom(v.dateOfBirth ?? undefined),
    identifiers: v.phone ? { phone: v.phone } : {},
    registryIds: ids,
  };
}

/**
 * Patients from the national Client Registry, through GWENA's API. Results are kept in memory for
 * this tab only, under an opaque key, so registry numbers never appear in the URL or browser history.
 * After a reload the key is gone and staff search again.
 */
export function apiDirectory(): PatientDirectory {
  const opened = new Map<string, Patient>();
  let n = 0;
  const key = () => `r${++n}${Math.random().toString(36).slice(2, 8)}`;
  return {
    sample: false,
    async search(query) {
      const r = await api<{ patient: PatientView | null }>('POST', '/api/patients/search', {
        idType: query.type,
        idNumber: query.value.trim(),
      });
      if (!r.patient) return { status: 'ok', patients: [] };
      const patient = fromPatientView(r.patient, key());
      opened.set(patient.id, patient);
      return { status: 'ok', patients: [patient] };
    },
    get: (id) => Promise.resolve(opened.get(id)),
    // TODO(DHA-SPEC): registration is not in the public docs read so far (OQ-CR-06).
    register: () => Promise.resolve({ status: 'not-connected' }),
    // TODO(phase-2): local records for unidentified arrivals need GWENA's own patient store.
    registerUnidentified: () => Promise.resolve({ status: 'not-connected' }),
  };
}

const delay = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms));

/** In-memory directory over fictional patients, for design review and demos only. */
export function sampleDirectory(seed: readonly Patient[], latencyMs = 350): PatientDirectory {
  const patients = [...seed];
  let next = patients.length + 1;
  let unidentifiedCount = 1;
  return {
    sample: true,
    async search(query) {
      await delay(latencyMs);
      // Sample patients carry Kenya Core identifiers; only types that map to one can match.
      const kind = IG_KIND_FOR[query.type];
      if (!kind) return { status: 'ok', patients: [] };
      const wanted = normalizeIdentifier(kind, query.value);
      return { status: 'ok', patients: patients.filter((p) => p.identifiers[kind] === wanted) };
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
