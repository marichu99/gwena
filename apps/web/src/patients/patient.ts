import {
  IDENTIFIER_KINDS,
  matchesFormat,
  normalizeIdentifier,
  type IdentifierKind,
} from './identifiers';

/** Administrative gender codes required by kenya-core-patient (gender 1..1). */
export const SEXES = ['female', 'male', 'other', 'unknown'] as const;
export type Sex = (typeof SEXES)[number];

export interface Patient {
  /** Opaque local id. Never an identifier, so URLs and history carry no PHI. */
  readonly id: string;
  readonly givenName: string;
  readonly otherNames?: string;
  readonly familyName: string;
  readonly sex: Sex;
  /** ISO date, YYYY-MM-DD. */
  readonly birthDate: string;
  readonly identifiers: Partial<Record<IdentifierKind, string>>;
  /**
   * Set for an emergency arrival who can't be identified yet (CLM-13, ECCIF unknown patient). Names and
   * birth date are then empty. Linking to a registry record later is OQ-CLM-10.
   */
  readonly unidentified?: UnidentifiedDetails;
  /** The Client Registry id, when the patient came from the registry. Used for eligibility. */
  readonly crId?: string;
  /** Identifiers exactly as the registry returned them ({@code type} is DHA's wording). */
  readonly registryIds?: readonly { readonly type: string; readonly value: string }[];
}

export interface UnidentifiedDetails {
  /** GWENA's own temporary reference, e.g. U-20261124-001. Not a registry identifier. */
  readonly reference: string;
  readonly approxAgeYears?: number;
  readonly description?: string;
}

export interface UnidentifiedDraft {
  sex: Sex | '';
  approxAge: string;
  description: string;
}

export type UnidentifiedError = 'sexRequired' | 'ageInvalid';

/** Sex is required (choose "Unknown" if need be); an approximate age is optional but must be 0 to 120. */
export function checkUnidentified(
  draft: UnidentifiedDraft,
): Partial<Record<'sex' | 'approxAge', UnidentifiedError>> {
  const errors: Partial<Record<'sex' | 'approxAge', UnidentifiedError>> = {};
  if (!draft.sex) errors.sex = 'sexRequired';
  const age = draft.approxAge.trim();
  if (age && !(/^\d{1,3}$/.test(age) && Number(age) <= 120)) errors.approxAge = 'ageInvalid';
  return errors;
}

export interface RegistrationDraft {
  givenName: string;
  otherNames: string;
  familyName: string;
  sex: Sex | '';
  birthDate: string;
  identifiers: Record<IdentifierKind, string>;
}

export type DraftField =
  'givenName' | 'familyName' | 'sex' | 'birthDate' | 'identifiers' | IdentifierKind;
export type ErrorCode = 'required' | 'invalidDate' | 'futureDate' | 'noIdentifier';

export interface DraftCheck {
  readonly errors: Partial<Record<DraftField, ErrorCode>>;
  /** Identifier kinds whose value is not in the IG format. Warnings never block saving. */
  readonly formatWarnings: readonly IdentifierKind[];
}

export const emptyDraft = (): RegistrationDraft => ({
  givenName: '',
  otherNames: '',
  familyName: '',
  sex: '',
  birthDate: '',
  identifiers: { shaNumber: '', nationalId: '', phone: '', householdNumber: '' },
});

const ISO_DATE = /^(\d{4})-(\d{2})-(\d{2})$/;

/** Parses YYYY-MM-DD strictly (rejects 2026-02-30). */
export function parseIsoDate(value: string): Date | undefined {
  const m = ISO_DATE.exec(value);
  if (!m) return undefined;
  const d = new Date(Date.UTC(Number(m[1]), Number(m[2]) - 1, Number(m[3])));
  return d.toISOString().slice(0, 10) === value ? d : undefined;
}

/** Today as YYYY-MM-DD in the facility's local time. */
export function todayIso(now = new Date()): string {
  const local = new Date(now.getTime() - now.getTimezoneOffset() * 60_000);
  return local.toISOString().slice(0, 10);
}

export function checkDraft(draft: RegistrationDraft, today: string): DraftCheck {
  const errors: Partial<Record<DraftField, ErrorCode>> = {};
  if (!draft.givenName.trim()) errors.givenName = 'required';
  if (!draft.familyName.trim()) errors.familyName = 'required';
  if (!draft.sex) errors.sex = 'required';

  if (!draft.birthDate) errors.birthDate = 'required';
  else if (!parseIsoDate(draft.birthDate)) errors.birthDate = 'invalidDate';
  else if (draft.birthDate > today) errors.birthDate = 'futureDate'; // valid-birth-date

  const filled = IDENTIFIER_KINDS.filter((k) => draft.identifiers[k].trim() !== '');
  if (filled.length === 0) errors.identifiers = 'noIdentifier'; // sha-patient-min-identifier

  const formatWarnings = filled.filter(
    (k) => !matchesFormat(k, normalizeIdentifier(k, draft.identifiers[k])),
  );
  return { errors, formatWarnings };
}

/** Age at `today` as whole years, or whole months under one year. */
export function ageOf(
  birthDate: string,
  today: string,
): { unit: 'years' | 'months'; count: number } {
  const b = parseIsoDate(birthDate);
  const t = parseIsoDate(today);
  if (!b || !t) return { unit: 'years', count: 0 };
  let months = (t.getUTCFullYear() - b.getUTCFullYear()) * 12 + (t.getUTCMonth() - b.getUTCMonth());
  if (t.getUTCDate() < b.getUTCDate()) months -= 1;
  months = Math.max(0, months);
  return months < 12
    ? { unit: 'months', count: months }
    : { unit: 'years', count: Math.floor(months / 12) };
}

export const fullName = (p: Pick<Patient, 'givenName' | 'otherNames' | 'familyName'>): string =>
  [p.givenName, p.otherNames, p.familyName].filter(Boolean).join(' ');

/** Sex from the registry's text. TODO(DHA-SPEC): the registry's gender values are not published (OQ-CR-01). */
export function sexFromRegistry(gender: string | undefined): Sex {
  const g = gender?.trim().toLowerCase();
  if (g === 'male' || g === 'm') return 'male';
  if (g === 'female' || g === 'f') return 'female';
  if (g === 'other') return 'other';
  return 'unknown';
}

/** A YYYY-MM-DD date from the start of a registry value, or '' when it isn't one. */
export function isoDateFrom(value: string | undefined): string {
  const head = value?.trim().slice(0, 10) ?? '';
  return parseIsoDate(head) ? head : '';
}

/** Age for display: from the birth date, or the estimate for an unidentified patient. */
export function displayAge(
  p: Patient,
  today: string,
): { unit: 'years' | 'months'; count: number } | undefined {
  if (p.birthDate) return ageOf(p.birthDate, today);
  const approx = p.unidentified?.approxAgeYears;
  return approx === undefined ? undefined : { unit: 'years', count: approx };
}
