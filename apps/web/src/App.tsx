import { useTranslation } from 'react-i18next';
import { AppProvider } from './app/context';
import { href, useRoute } from './app/router';
import { Shell } from './app/Shell';
import { SessionProvider, useSession } from './app/session';
import { SignIn } from './app/SignIn';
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
    <SessionProvider sample={directory.sample}>
      <Gate directory={directory} care={care} />
    </SessionProvider>
  );
}

/**
 * Shows sign-in until there is a session. Patient state lives inside the signed-in tree, so signing
 * out (or the session expiring) unmounts it and nothing shown stays in memory.
 */
function Gate({ directory, care }: { directory: PatientDirectory; care: CareService }) {
  const { t } = useTranslation();
  const { session } = useSession();
  if (session.state === 'loading') {
    return (
      <p className="signin__loading" role="status">
        {t('signIn.checking')}
      </p>
    );
  }
  if (session.state === 'signedOut') return <SignIn expired={session.expired} />;
  return (
    <AppProvider
      key={session.state === 'signedIn' ? session.me.username : 'sample'}
      directory={directory}
      care={care}
    >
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
