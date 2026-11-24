import { createContext, useCallback, useContext, useMemo, useState, type ReactNode } from 'react';
import type { PatientDirectory } from '../patients/directory';
import type { Patient } from '../patients/patient';
import type { CareService, EligibilityResult, Visit } from '../visits/care';

interface AppContextValue {
  readonly directory: PatientDirectory;
  readonly care: CareService;
  /** True when the screens run on fictional sample data. */
  readonly sample: boolean;
  /** The patient shown in the identity band. Held in memory only. */
  readonly openPatient?: Patient;
  readonly setOpenPatient: (patient?: Patient) => void;
  /** Latest eligibility result per patient id, for this session only. */
  readonly eligibility: Readonly<Record<string, EligibilityResult>>;
  readonly rememberEligibility: (patientId: string, result: EligibilityResult) => void;
  /** Open visit per patient id. */
  readonly visits: Readonly<Record<string, Visit>>;
  readonly rememberVisit: (visit: Visit) => void;
}

const AppContext = createContext<AppContextValue | null>(null);

interface ProviderProps {
  directory: PatientDirectory;
  care: CareService;
  children: ReactNode;
}

export function AppProvider({ directory, care, children }: ProviderProps) {
  const [openPatient, setOpenPatient] = useState<Patient>();
  const [eligibility, setEligibility] = useState<Record<string, EligibilityResult>>({});
  const [visits, setVisits] = useState<Record<string, Visit>>({});
  const rememberEligibility = useCallback(
    (id: string, result: EligibilityResult) => setEligibility((e) => ({ ...e, [id]: result })),
    [],
  );
  const rememberVisit = useCallback(
    (visit: Visit) => setVisits((v) => ({ ...v, [visit.patientId]: visit })),
    [],
  );
  const value = useMemo(
    () => ({
      directory,
      care,
      sample: directory.sample,
      openPatient,
      setOpenPatient,
      eligibility,
      rememberEligibility,
      visits,
      rememberVisit,
    }),
    [directory, care, openPatient, eligibility, rememberEligibility, visits, rememberVisit],
  );
  return <AppContext.Provider value={value}>{children}</AppContext.Provider>;
}

export function useApp(): AppContextValue {
  const ctx = useContext(AppContext);
  if (!ctx) throw new Error('useApp outside AppProvider');
  return ctx;
}
