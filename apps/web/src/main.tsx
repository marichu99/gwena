import '@fontsource/fraunces/latin-500.css';
import '@fontsource/fraunces/latin-600.css';
import '@fontsource/space-grotesk/latin-400.css';
import '@fontsource/space-grotesk/latin-500.css';
import '@fontsource/space-grotesk/latin-600.css';
import '@fontsource/ibm-plex-mono/latin-400.css';
import '@fontsource/ibm-plex-mono/latin-500.css';
import { IconContext } from '@phosphor-icons/react';
import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { App } from './App';
import './i18n';
import {
  notConnectedDirectory,
  sampleDirectory,
  type PatientDirectory,
} from './patients/directory';
import { notConnectedCare, sampleCare, type CareService } from './visits/care';
import './styles/tokens.css';
import './styles/app.css';

/** Sample patients only on the dev server, and only when asked for. Production builds never include them. */
async function chooseServices(): Promise<{ directory: PatientDirectory; care: CareService }> {
  if (import.meta.env.DEV && import.meta.env.VITE_SAMPLE_DATA === 'true') {
    const [{ SAMPLE_PATIENTS }, { SAMPLE_ELIGIBILITY }] = await Promise.all([
      import('./patients/sample-patients'),
      import('./visits/sample-eligibility'),
    ]);
    return { directory: sampleDirectory(SAMPLE_PATIENTS), care: sampleCare(SAMPLE_ELIGIBILITY) };
  }
  return { directory: notConnectedDirectory, care: notConnectedCare };
}

void chooseServices().then(({ directory, care }) => {
  createRoot(document.getElementById('root')!).render(
    <StrictMode>
      <IconContext.Provider value={{ size: 18, weight: 'regular' }}>
        <App directory={directory} care={care} />
      </IconContext.Provider>
    </StrictMode>,
  );
});
