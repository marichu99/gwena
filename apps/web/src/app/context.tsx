import { createContext, useContext, useMemo, useState, type ReactNode } from 'react';
import type { PatientDirectory } from '../patients/directory';
import type { Patient } from '../patients/patient';

interface AppContextValue {
  readonly directory: PatientDirectory;
  /** The patient shown in the identity band. Held in memory only. */
  readonly openPatient?: Patient;
  readonly setOpenPatient: (patient?: Patient) => void;
}

const AppContext = createContext<AppContextValue | null>(null);

export function AppProvider({
  directory,
  children,
}: {
  directory: PatientDirectory;
  children: ReactNode;
}) {
  const [openPatient, setOpenPatient] = useState<Patient>();
  const value = useMemo(
    () => ({ directory, openPatient, setOpenPatient }),
    [directory, openPatient],
  );
  return <AppContext.Provider value={value}>{children}</AppContext.Provider>;
}

export function useApp(): AppContextValue {
  const ctx = useContext(AppContext);
  if (!ctx) throw new Error('useApp outside AppProvider');
  return ctx;
}
