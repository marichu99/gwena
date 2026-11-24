import { api } from '../api/client';
import type { Patient } from '../patients/patient';

/*
 * Eligibility as AfyaLink returns it (docs/dha/afyalink-public-api.md §4), and GWENA's provisional
 * visit model. Visits are reworked in step 2b for consent (OTP or biometrics) and POST /claims/visit.
 */

/** One scheme's cover, in AfyaLink's own words. */
export interface SchemeCover {
  readonly name: string;
  readonly memberType?: string;
  /** TODO(DHA-SPEC): the status values are not published (OQ-ELG-01); shown as sent, never coloured. */
  readonly status?: string;
  readonly from?: string;
  readonly to?: string;
  readonly reason?: string;
  readonly message?: string;
  /** AfyaLink's suggested fix, shown to staff as is (OQ-ELG-04). */
  readonly possibleSolution?: string;
}

export interface EligibilityResult {
  /** ISO date-time of the check. */
  readonly checkedAt: string;
  readonly isAlive?: boolean;
  /** AfyaLink says the patient is not alive: DHA requires every transaction to be blocked. */
  readonly mustBlock: boolean;
  readonly statusCode?: string;
  readonly statusDesc?: string;
  readonly schemes: readonly SchemeCover[];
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
  /** GWENA's visit number. */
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
 * Whether GWENA can treat cover as confirmed. Never yet: AfyaLink's status values are not published,
 * so GWENA doesn't interpret them. TODO(DHA-SPEC): decide from real sandbox values (OQ-ELG-01).
 */
export function coverConfirmed(_result: EligibilityResult | undefined): boolean {
  return false;
}

/**
 * Whether staff must confirm they told the patient SHA cover isn't confirmed. GWENA's own safeguard,
 * not an SHA rule: it never blocks care, and emergencies are exempt (OQ-ELG-06).
 */
export function needsCoverAcknowledgement(
  emergency: boolean,
  eligibility: EligibilityResult | undefined,
): boolean {
  return !emergency && !coverConfirmed(eligibility);
}

export function checkVisitDraft(
  draft: VisitDraft,
  eligibility: EligibilityResult | undefined,
): Partial<Record<'coverAcknowledged', 'required'>> {
  return needsCoverAcknowledgement(draft.emergency, eligibility) && !draft.coverAcknowledged
    ? { coverAcknowledged: 'required' }
    : {};
}

/** Never calls the network. */
export const notConnectedCare: CareService = {
  checkEligibility: () => Promise.resolve({ status: 'not-connected' }),
  startVisit: () => Promise.resolve({ status: 'not-connected' }),
};

/** GWENA's API response (PatientLookupController.EligibilityView). */
export interface EligibilityView {
  readonly checkedAt: string;
  readonly isAlive?: boolean | null;
  readonly mustBlockTransactions: boolean;
  readonly statusCode?: string | null;
  readonly statusDesc?: string | null;
  readonly schemes: readonly {
    readonly name?: string | null;
    readonly memberType?: string | null;
    readonly coverageStatus?: string | null;
    readonly coverageStart?: string | null;
    readonly coverageEnd?: string | null;
    readonly reason?: string | null;
    readonly message?: string | null;
    readonly possibleSolution?: string | null;
  }[];
}

const opt = (v: string | null | undefined) => (v == null || v === '' ? undefined : v);

export function fromEligibilityView(v: EligibilityView): EligibilityResult {
  return {
    checkedAt: v.checkedAt,
    isAlive: v.isAlive ?? undefined,
    mustBlock: v.mustBlockTransactions,
    statusCode: opt(v.statusCode),
    statusDesc: opt(v.statusDesc),
    schemes: v.schemes.map((s) => ({
      name: s.name ?? '',
      memberType: opt(s.memberType),
      status: opt(s.coverageStatus),
      from: opt(s.coverageStart),
      to: opt(s.coverageEnd),
      reason: opt(s.reason),
      message: opt(s.message),
      possibleSolution: opt(s.possibleSolution),
    })),
  };
}

/** Eligibility through GWENA's API. Visits are not connected until step 2b. */
export function apiCare(): CareService {
  return {
    async checkEligibility(patient) {
      if (!patient.crId) return { status: 'not-connected' };
      const v = await api<EligibilityView>('POST', '/api/patients/eligibility', {
        crId: patient.crId,
      });
      return { status: 'ok', result: fromEligibilityView(v) };
    },
    // TODO(step-2b): consent by OTP or biometrics, then POST /claims/visit through GWENA's API.
    startVisit: () => Promise.resolve({ status: 'not-connected' }),
  };
}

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
      const checkedAt = new Date().toISOString();
      const known = results[patient.id];
      return {
        status: 'ok',
        result: known
          ? { ...known, checkedAt }
          : {
              checkedAt,
              mustBlock: false,
              statusDesc: 'Sample: no SHA membership found',
              schemes: [],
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
