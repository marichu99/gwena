/** API error codes with their own message; anything else gets the generic one. */
const KNOWN = [
  'HIE_UNAVAILABLE',
  'HIE_AUTH',
  'HIE_REJECTED',
  'NO_FACILITY',
  'NETWORK',
  'FORBIDDEN',
] as const;

/** The i18n key under `errors.` for an API error code. */
export const errorKey = (code: string): string =>
  (KNOWN as readonly string[]).includes(code) ? code : 'GENERIC';
