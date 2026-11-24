import type { IdentifierKind } from './identifiers';

/**
 * The identification types the Client Registry accepts (docs/dha/afyalink-public-api.md §3), by
 * GWENA's API name. DHA prefers the Client Registry ID; the others are fallbacks.
 */
export const REGISTRY_ID_TYPES = [
  'NATIONAL_ID',
  'CLIENT_REGISTRY_ID',
  'BIRTH_CERTIFICATE',
  'BIRTH_NOTIFICATION',
  'ALIEN_ID',
  'REFUGEE_ID',
  'MANDATE_NUMBER',
] as const;
export type RegistryIdType = (typeof REGISTRY_ID_TYPES)[number];

/** DHA's exact wording, as the registry returns it in results. */
export const REGISTRY_ID_WIRE: Record<RegistryIdType, string> = {
  NATIONAL_ID: 'National ID',
  CLIENT_REGISTRY_ID: 'ClientRegistry ID',
  BIRTH_CERTIFICATE: 'Birth Certificate',
  BIRTH_NOTIFICATION: 'Birth Notification',
  ALIEN_ID: 'Alien ID',
  REFUGEE_ID: 'Refugee ID',
  MANDATE_NUMBER: 'Mandate Number',
};

export function registryIdTypeOf(wire: string | undefined): RegistryIdType | undefined {
  return REGISTRY_ID_TYPES.find((t) => REGISTRY_ID_WIRE[t] === wire);
}

/** Types with a Kenya Core IG format rule, so a mistyped number gets a (non-blocking) warning. */
export const IG_KIND_FOR: Partial<Record<RegistryIdType, IdentifierKind>> = {
  NATIONAL_ID: 'nationalId',
  CLIENT_REGISTRY_ID: 'shaNumber',
};
