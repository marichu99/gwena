import type { Patient } from '../patients/patient';

/*
 * GWENA's own view model for eligibility and visits. It is provisional: the AfyaLink eligibility and
 * visit APIs are not yet documented to us, so nothing here claims to be their payload.
 * TODO(DHA-SPEC): map from the real responses once known (OQ-ELG-01 reasons and codes, OQ-ELG-02 visit
 * parameters and confirmation, OQ-ELG-03 scheme detail including limits and balances).
 */

/** Scheme names as listed in the DHA HMIS-SHA integration checklist (ELG-03). Shown as acronyms only. */
export const SCHEMES = ['SHIF', 'ECCIF', 'PCIF', 'POMF', 'ECDF'] as const;
export type Scheme = (typeof SCHEMES)[number];

export type SchemeStatus = 'covered' | 'notCovered' | 'waiting';

export interface SchemeCover {
  readonly scheme: Scheme;
  readonly status: SchemeStatus;
  /** ISO dates when known. */
  readonly from?: string;
  readonly to?: string;
  readonly waitingUntil?: string;
}

export interface EligibilityResult {
  readonly eligible: boolean;
  /** ISO date-time of the check. */
  readonly checkedAt: string;
  readonly schemes: readonly SchemeCover[];
  /** Reasons as text, shown exactly as the HIE returns them, until reason codes are known (OQ-ELG-01). */
  readonly reasons: readonly string[];
}

/** Care scenarios from the DHA readiness questionnaire Q12 (CLM-13). Emergency is a separate flag. */
export const CARE_SETTINGS = ['outpatient', 'inpatient'] as const;
export type CareSetting = (typeof CARE_SETTINGS)[number];

export interface VisitDraft {
  patientId: string;
  careSetting: CareSetting;
  emergency: boolean;
  reason: string;
  /** Staff confirm they told the patient SHA cover isn't confirmed. See checkVisitDraft. */
  coverAcknowledged: boolean;
}

export interface Visit {
  readonly id: string;
  readonly patientId: string;
  /** GWENA's visit number. The SHA visit reference, if any, is OQ-ELG-02. */
  readonly reference: string;
  readonly careSetting: CareSetting;
  readonly emergency: boolean;
  /** ISO date-time. */
  readonly startedAt: string;
}

export type EligibilityOutcome =
  | { readonly status: 'ok'; readonly result: EligibilityResult }
  | { readonly status: 'not-connected' };

export type VisitOutcome =
  { readonly status: 'ok'; readonly visit: Visit } | { readonly status: 'not-connected' };

export interface CareService {
  checkEligibility(patient: Patient): Promise<EligibilityOutcome>;
  startVisit(draft: VisitDraft): Promise<VisitOutcome>;
}

/**
 * Whether staff must confirm they told the patient SHA cover isn't confirmed. This is GWENA's own
 * safeguard, not an SHA rule: it never blocks care, it makes sure the patient knows. Emergencies are
 * exempt. Whether SHA allows a visit to start without confirmed cover is OQ-ELG-06.
 */
export function needsCoverAcknowledgement(
  emergency: boolean,
  eligibility: EligibilityResult | undefined,
): boolean {
  return !emergency && !eligibility?.eligible;
}

export function checkVisitDraft(
  draft: VisitDraft,
  eligibility: EligibilityResult | undefined,
): Partial<Record<'coverAcknowledged', 'required'>> {
  return needsCoverAcknowledgement(draft.emergency, eligibility) && !draft.coverAcknowledged
    ? { coverAcknowledged: 'required' }
    : {};
}

/** Until the GWENA API offers eligibility and visits. Never calls the network. */
export const notConnectedCare: CareService = {
  checkEligibility: () => Promise.resolve({ status: 'not-connected' }),
  startVisit: () => Promise.resolve({ status: 'not-connected' }),
};

const delay = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms));

/** In-memory eligibility and visits over sample patients, for design review only. */
export function sampleCare(
  results: Readonly<Record<string, EligibilityResult>>,
  latencyMs = 600,
): CareService {
  let next = 1;
  return {
    async checkEligibility(patient) {
      await delay(latencyMs);
      const known = results[patient.id];
      const checkedAt = new Date().toISOString();
      if (known) return { status: 'ok', result: { ...known, checkedAt } };
      return {
        status: 'ok',
        result: {
          eligible: false,
          checkedAt,
          schemes: [],
          reasons: ['No SHA membership found for these identifiers.'],
        },
      };
    },
    async startVisit(draft) {
      await delay(latencyMs / 2);
      const n = next++;
      return {
        status: 'ok',
        visit: {
          id: `v${n}`,
          patientId: draft.patientId,
          reference: `V-${String(n).padStart(6, '0')}`,
          careSetting: draft.careSetting,
          emergency: draft.emergency,
          startedAt: new Date().toISOString(),
        },
      };
    },
  };
}
