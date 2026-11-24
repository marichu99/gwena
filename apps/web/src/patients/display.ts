import { fullName, type Patient } from './patient';

/** The name to show: the registered name, or "Unidentified patient" for an emergency arrival. */
export const displayName = (p: Patient, t: (key: string) => string): string =>
  p.unidentified ? t('unidentified.name') : fullName(p);
