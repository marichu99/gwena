import { useEffect, useState } from 'react';
import { useApp } from '../app/context';
import type { Patient } from './patient';

export type RecordLoad =
  | { readonly state: 'loading' }
  | { readonly state: 'missing' }
  | { readonly state: 'ready'; readonly patient: Patient };

/** Opens the patient with this local id, reusing the open patient when it is the same one. */
export function usePatientRecord(id: string): RecordLoad {
  const { directory, openPatient, setOpenPatient } = useApp();
  const [missing, setMissing] = useState(false);
  const isOpen = openPatient?.id === id;

  useEffect(() => {
    if (isOpen) return;
    let live = true;
    setMissing(false);
    directory.get(id).then(
      (patient) => {
        if (!live) return;
        if (patient) setOpenPatient(patient);
        else setMissing(true);
      },
      () => live && setMissing(true),
    );
    return () => {
      live = false;
    };
  }, [id, isOpen, directory, setOpenPatient]);

  if (isOpen && openPatient) return { state: 'ready', patient: openPatient };
  return missing ? { state: 'missing' } : { state: 'loading' };
}
