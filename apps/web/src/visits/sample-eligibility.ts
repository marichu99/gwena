import type { EligibilityResult } from './care';

/**
 * Fictional eligibility results for the sample patients (`pnpm dev:sample`). The reason texts are
 * invented for review and are not SHA wording; real reasons come from the HIE (OQ-ELG-01, OQ-ELG-04).
 */
export const SAMPLE_ELIGIBILITY: Readonly<Record<string, EligibilityResult>> = {
  s1: {
    eligible: true,
    checkedAt: '',
    schemes: [
      { scheme: 'SHIF', status: 'covered', from: '2026-07-01', to: '2027-06-30' },
      { scheme: 'ECCIF', status: 'covered', from: '2026-07-01', to: '2027-06-30' },
      { scheme: 'PCIF', status: 'covered', from: '2026-07-01', to: '2027-06-30' },
    ],
    reasons: [],
  },
  s2: {
    eligible: true,
    checkedAt: '',
    schemes: [
      { scheme: 'SHIF', status: 'covered', from: '2026-01-01', to: '2026-12-31' },
      { scheme: 'ECCIF', status: 'covered', from: '2026-01-01', to: '2026-12-31' },
    ],
    reasons: [],
  },
  s3: {
    eligible: false,
    checkedAt: '',
    schemes: [
      { scheme: 'SHIF', status: 'waiting', waitingUntil: '2026-12-15' },
      { scheme: 'ECCIF', status: 'covered', from: '2026-11-01', to: '2027-10-31' },
    ],
    reasons: ['Sample reason: the waiting period for SHIF has not ended.'],
  },
  s4: {
    eligible: false,
    checkedAt: '',
    schemes: [
      { scheme: 'SHIF', status: 'notCovered' },
      { scheme: 'ECCIF', status: 'notCovered' },
    ],
    reasons: ['Sample reason: contributions are not up to date.'],
  },
  s5: {
    eligible: true,
    checkedAt: '',
    schemes: [{ scheme: 'SHIF', status: 'covered', from: '2026-03-30', to: '2027-03-29' }],
    reasons: [],
  },
  s6: {
    eligible: true,
    checkedAt: '',
    schemes: [
      { scheme: 'SHIF', status: 'covered', from: '2026-07-01', to: '2027-06-30' },
      { scheme: 'ECDF', status: 'covered', from: '2026-07-01', to: '2027-06-30' },
    ],
    reasons: [],
  },
};
