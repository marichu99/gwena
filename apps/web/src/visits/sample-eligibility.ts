import type { EligibilityResult } from './care';

/**
 * Fictional eligibility results for the sample patients (`pnpm dev:sample`), in the shape AfyaLink
 * returns. Every status, reason and suggested fix is invented, marked "Sample", and is not SHA wording.
 */
const covered = (from: string, to: string) => ({ status: 'Sample: active', from, to });

export const SAMPLE_ELIGIBILITY: Readonly<Record<string, EligibilityResult>> = {
  s1: {
    checkedAt: '',
    isAlive: true,
    mustBlock: false,
    statusDesc: 'Sample: member found',
    schemes: [
      { name: 'SHIF', memberType: 'Principal', ...covered('2026-07-01', '2027-06-30') },
      { name: 'ECCIF', memberType: 'Principal', ...covered('2026-07-01', '2027-06-30') },
    ],
  },
  s2: {
    checkedAt: '',
    isAlive: true,
    mustBlock: false,
    statusDesc: 'Sample: member found',
    schemes: [{ name: 'SHIF', memberType: 'Dependant', ...covered('2026-01-01', '2026-12-31') }],
  },
  s3: {
    checkedAt: '',
    isAlive: true,
    mustBlock: false,
    statusDesc: 'Sample: member found',
    schemes: [
      {
        name: 'SHIF',
        status: 'Sample: waiting period',
        from: '2026-12-15',
        reason: 'Sample reason: the waiting period has not ended.',
        possibleSolution: 'Sample: cover starts on 15 Dec 2026.',
      },
      { name: 'ECCIF', ...covered('2026-11-01', '2027-10-31') },
    ],
  },
  s4: {
    checkedAt: '',
    isAlive: true,
    mustBlock: false,
    statusDesc: 'Sample: member found',
    schemes: [
      {
        name: 'SHIF',
        status: 'Sample: inactive',
        reason: 'Sample reason: contributions are not up to date.',
        possibleSolution:
          'Sample: the member should pay outstanding contributions, then check again.',
      },
    ],
  },
  s5: {
    checkedAt: '',
    isAlive: true,
    mustBlock: false,
    statusDesc: 'Sample: member found',
    schemes: [{ name: 'SHIF', memberType: 'Dependant', ...covered('2026-04-01', '2027-03-31') }],
  },
  s6: {
    checkedAt: '',
    isAlive: false,
    mustBlock: true,
    statusDesc: 'Sample: member deceased',
    schemes: [],
  },
};
