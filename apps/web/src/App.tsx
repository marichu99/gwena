import { useTranslation } from 'react-i18next';
import { AppProvider } from './app/context';
import { href, useRoute } from './app/router';
import { Shell } from './app/Shell';
import type { PatientDirectory } from './patients/directory';
import { FindPatient } from './patients/FindPatient';
import { PatientSummary } from './patients/PatientSummary';
import { RegisterPatient } from './patients/RegisterPatient';
import type { CareService } from './visits/care';
import { EmergencyArrival } from './visits/EmergencyArrival';
import { StartVisit } from './visits/StartVisit';
import { Notice } from './ui/Notice';

export function App({ directory, care }: { directory: PatientDirectory; care: CareService }) {
  return (
    <AppProvider directory={directory} care={care}>
      <Screens />
    </AppProvider>
  );
}

function Screens() {
  const route = useRoute();
  return (
    <Shell route={route}>
      {route.name === 'find' && <FindPatient />}
      {route.name === 'register' && <RegisterPatient />}
      {route.name === 'patient' && <PatientSummary key={route.id} id={route.id} />}
      {route.name === 'startVisit' && <StartVisit key={route.id} id={route.id} />}
      {route.name === 'emergency' && <EmergencyArrival />}
      {route.name === 'notFound' && <NotFound />}
    </Shell>
  );
}

function NotFound() {
  const { t } = useTranslation();
  return (
    <Notice
      tone="info"
      title={t('notFound.title')}
      action={
        <a className="btn btn--secondary" href={href.find}>
          {t('notFound.back')}
        </a>
      }
    >
      {t('notFound.body')}
    </Notice>
  );
}
