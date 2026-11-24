import { describe, expect, it } from 'vitest';
import { SAMPLE_PATIENTS } from '../patients/sample-patients';
import {
  checkVisitDraft,
  needsCoverAcknowledgement,
  notConnectedCare,
  sampleCare,
  fromEligibilityView,
  type EligibilityResult,
  type VisitDraft,
} from './care';
import { SAMPLE_ELIGIBILITY } from './sample-eligibility';

const result: EligibilityResult = { checkedAt: '', mustBlock: false, statusDesc: 'x', schemes: [] };
const draft = (over: Partial<VisitDraft> = {}): VisitDraft => ({
  patientId: 's1',
  careSetting: 'outpatient',
  emergency: false,
  reason: '',
  coverAcknowledged: false,
  ...over,
});

describe('cover acknowledgement (GWENA safeguard)', () => {
  it('is needed until GWENA can read cover statuses, except in an emergency', () => {
    expect(needsCoverAcknowledgement(false, result)).toBe(true);
    expect(needsCoverAcknowledgement(false, undefined)).toBe(true);
    expect(needsCoverAcknowledgement(true, result)).toBe(false);
  });

  it('blocks starting the visit until acknowledged', () => {
    expect(checkVisitDraft(draft(), result)).toEqual({ coverAcknowledged: 'required' });
    expect(checkVisitDraft(draft({ coverAcknowledged: true }), result)).toEqual({});
    expect(checkVisitDraft(draft({ emergency: true }), result)).toEqual({});
  });
});

describe('fromEligibilityView', () => {
  it('keeps AfyaLink words, drops empty values and carries the deceased block', () => {
    const r = fromEligibilityView({
      checkedAt: '2026-11-24T08:00:00Z',
      isAlive: false,
      mustBlockTransactions: true,
      statusCode: '',
      statusDesc: 'statusDesc',
      schemes: [{ name: 'SHIF', coverageStatus: 'status', reason: null, possibleSolution: 'fix' }],
    });
    expect(r).toEqual({
      checkedAt: '2026-11-24T08:00:00Z',
      isAlive: false,
      mustBlock: true,
      statusCode: undefined,
      statusDesc: 'statusDesc',
      schemes: [
        {
          name: 'SHIF',
          memberType: undefined,
          status: 'status',
          from: undefined,
          to: undefined,
          reason: undefined,
          message: undefined,
          possibleSolution: 'fix',
        },
      ],
    });
  });
});

describe('sampleCare', () => {
  const care = sampleCare(SAMPLE_ELIGIBILITY, 0);

  it('returns the sample result with a fresh check time', async () => {
    const r = await care.checkEligibility(SAMPLE_PATIENTS[5]!);
    expect(r.status === 'ok' && r.result.mustBlock).toBe(true);
    expect(r.status === 'ok' && r.result.checkedAt).not.toBe('');
  });

  it('reports no membership for patients it does not know', async () => {
    const r = await care.checkEligibility({ ...SAMPLE_PATIENTS[0]!, id: 'new' });
    expect(r.status === 'ok' && r.result).toMatchObject({ mustBlock: false, schemes: [] });
  });

  it('numbers visits', async () => {
    const r = await care.startVisit(draft({ emergency: true }));
    expect(r.status === 'ok' && r.visit).toMatchObject({ reference: 'V-000001', emergency: true });
  });
});

it('notConnectedCare says so', async () => {
  expect(await notConnectedCare.startVisit(draft())).toEqual({ status: 'not-connected' });
});
