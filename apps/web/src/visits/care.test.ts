import { describe, expect, it } from 'vitest';
import { SAMPLE_PATIENTS } from '../patients/sample-patients';
import {
  checkVisitDraft,
  needsCoverAcknowledgement,
  notConnectedCare,
  sampleCare,
  type VisitDraft,
} from './care';
import { SAMPLE_ELIGIBILITY } from './sample-eligibility';

const eligible = { eligible: true, checkedAt: '', schemes: [], reasons: [] };
const notEligible = { ...eligible, eligible: false };
const draft = (over: Partial<VisitDraft> = {}): VisitDraft => ({
  patientId: 's1',
  careSetting: 'outpatient',
  emergency: false,
  reason: '',
  coverAcknowledged: false,
  ...over,
});

describe('cover acknowledgement (GWENA safeguard)', () => {
  it('is needed when cover is not confirmed or not checked, unless it is an emergency', () => {
    expect(needsCoverAcknowledgement(false, eligible)).toBe(false);
    expect(needsCoverAcknowledgement(false, notEligible)).toBe(true);
    expect(needsCoverAcknowledgement(false, undefined)).toBe(true);
    expect(needsCoverAcknowledgement(true, notEligible)).toBe(false);
  });

  it('blocks starting the visit until acknowledged', () => {
    expect(checkVisitDraft(draft(), notEligible)).toEqual({ coverAcknowledged: 'required' });
    expect(checkVisitDraft(draft({ coverAcknowledged: true }), notEligible)).toEqual({});
    expect(checkVisitDraft(draft(), eligible)).toEqual({});
  });
});

describe('sampleCare', () => {
  const care = sampleCare(SAMPLE_ELIGIBILITY, 0);

  it('returns the sample result with a fresh check time', async () => {
    const r = await care.checkEligibility(SAMPLE_PATIENTS[3]!);
    expect(r.status === 'ok' && r.result.eligible).toBe(false);
    expect(r.status === 'ok' && r.result.checkedAt).not.toBe('');
  });

  it('reports no membership for patients it does not know', async () => {
    const r = await care.checkEligibility({ ...SAMPLE_PATIENTS[0]!, id: 'new' });
    expect(r.status === 'ok' && r.result).toMatchObject({ eligible: false, schemes: [] });
  });

  it('numbers visits', async () => {
    const r = await care.startVisit(draft({ emergency: true }));
    expect(r.status === 'ok' && r.visit).toMatchObject({ reference: 'V-000001', emergency: true });
  });
});

it('notConnectedCare says so', async () => {
  expect(await notConnectedCare.startVisit(draft())).toEqual({ status: 'not-connected' });
});
