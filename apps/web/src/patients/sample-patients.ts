import type { Patient } from './patient';

/**
 * Fictional patients for design review (`pnpm dev:sample`). Not real people. Identifier values follow
 * the Kenya Core IG formats; the first is the IG's own example patient. Only bundled when sample data
 * is switched on (see directory selection in main.tsx).
 */
export const SAMPLE_PATIENTS: readonly Patient[] = [
  {
    id: 's1',
    givenName: 'Amina',
    familyName: 'Hassan',
    sex: 'female',
    birthDate: '1990-05-14',
    identifiers: { shaNumber: 'CR2026080100001-1', phone: '+254712345678' },
  },
  {
    id: 's2',
    givenName: 'Wanjiru',
    familyName: 'Kamau',
    sex: 'female',
    birthDate: '1984-11-02',
    identifiers: { shaNumber: 'CR1715234567890-1', nationalId: '23456781', phone: '+254722904417' },
  },
  {
    id: 's3',
    givenName: 'Mary',
    otherNames: 'Wanjiru',
    familyName: 'Mwangi',
    sex: 'female',
    birthDate: '2001-02-17',
    identifiers: { nationalId: '38810452', phone: '+254745210983' },
  },
  {
    id: 's4',
    givenName: 'Kevin',
    otherNames: 'Otieno',
    familyName: 'Ouma',
    sex: 'male',
    birthDate: '1978-03-21',
    identifiers: {
      nationalId: '14829307',
      phone: '+254733118205',
      householdNumber: 'HH1715234500012-3',
    },
  },
  {
    id: 's5',
    givenName: 'Faith',
    otherNames: 'Chebet',
    familyName: 'Kiprono',
    sex: 'female',
    birthDate: '2026-03-30',
    identifiers: { householdNumber: 'HH1702001234567-2' },
  },
  {
    id: 's6',
    givenName: 'Mohamed',
    otherNames: 'Abdi',
    familyName: 'Noor',
    sex: 'male',
    birthDate: '1962-01-09',
    identifiers: { shaNumber: 'CR1702001234567-5', nationalId: '10482215', phone: '+254110482215' },
  },
];
