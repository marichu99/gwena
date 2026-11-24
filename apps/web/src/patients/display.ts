import { IDENTIFIER_KINDS } from './identifiers';
import { fullName, type Patient } from './patient';
import { registryIdTypeOf } from './registry-ids';

/** The name to show: the registered name, or "Unidentified patient" for an emergency arrival. */
export const displayName = (p: Patient, t: (key: string) => string): string =>
  p.unidentified ? t('unidentified.name') : fullName(p);

/**
 * The patient's identifiers with their labels: the registry's, as returned, for registry patients;
 * otherwise the Kenya Core identifiers recorded in GWENA.
 */
export function displayIds(
  p: Patient,
  t: (key: string) => string,
): { key: string; label: string; value: string }[] {
  const out: { key: string; label: string; value: string }[] = [];
  if (p.registryIds) {
    p.registryIds.forEach((id, i) => {
      const known = registryIdTypeOf(id.type);
      out.push({
        key: `r${i}`,
        label: known ? t(`registryId.${known}`) : id.type,
        value: id.value,
      });
    });
    if (p.identifiers.phone)
      out.push({ key: 'phone', label: t('identifier.phone'), value: p.identifiers.phone });
    return out;
  }
  for (const k of IDENTIFIER_KINDS) {
    const value = p.identifiers[k];
    if (value) out.push({ key: k, label: t(`identifier.${k}`), value });
  }
  return out;
}
