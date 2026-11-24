/**
 * Patient identifier rules from the Kenya Core IG 1.0.0 (ke.fhir.core, profile kenya-core-patient;
 * invariants in input/fsh/invariant-rules/rules-set.fsh at commit 8682a6a).
 *
 * The IG marks every format rule as a warning, so GWENA does too: a value in an unexpected format is
 * flagged but never blocked. The only identifier error is having none at all
 * (sha-patient-min-identifier).
 */
export const IDENTIFIER_KINDS = ['shaNumber', 'nationalId', 'phone', 'householdNumber'] as const;
export type IdentifierKind = (typeof IDENTIFIER_KINDS)[number];

/** Identifier systems the profile slices on. */
export const IDENTIFIER_SYSTEMS: Record<IdentifierKind, string> = {
  shaNumber: 'https://fhir.sha.go.ke/fhir/identifier/shanumber',
  nationalId: 'https://fhir.sha.go.ke/fhir/identifier/nationalid',
  phone: 'https://fhir.sha.go.ke/fhir/identifier/phonenumber',
  householdNumber: 'https://fhir.sha.go.ke/fhir/identifier/householdnumber',
};

const FORMATS: Record<IdentifierKind, RegExp> = {
  shaNumber: /^CR\d{13}-\d+$/, // sha-number-format
  nationalId: /^\d{8}$/, // national-id-format
  phone: /^\+254\d{9}$/, // kenya-phone-format
  householdNumber: /^HH\d{13}-\d+$/, // household-number-format
};

/**
 * Turns what staff type into the stored form: no spaces, upper-case prefixes, and phone numbers in
 * +254 form. Local formats (0712…, 254712…) are converted; anything else is returned as typed so the
 * format warning can show it.
 */
export function normalizeIdentifier(kind: IdentifierKind, raw: string): string {
  const compact = raw.trim().replace(/\s+/g, '');
  switch (kind) {
    case 'phone': {
      const digits = compact.replace(/[-().]/g, '');
      if (/^0\d{9}$/.test(digits)) return `+254${digits.slice(1)}`;
      if (/^254\d{9}$/.test(digits)) return `+${digits}`;
      return digits;
    }
    case 'shaNumber':
    case 'householdNumber':
      return compact.toUpperCase();
    case 'nationalId':
      return compact;
  }
}

/** True when a normalised value matches the IG format for its kind. */
export function matchesFormat(kind: IdentifierKind, value: string): boolean {
  return FORMATS[kind].test(value);
}
