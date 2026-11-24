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
import './styles/tokens.css';
import './styles/app.css';

/** Sample patients only on the dev server, and only when asked for. Production builds never include them. */
async function chooseDirectory(): Promise<PatientDirectory> {
  if (import.meta.env.DEV && import.meta.env.VITE_SAMPLE_DATA === 'true') {
    const { SAMPLE_PATIENTS } = await import('./patients/sample-patients');
    return sampleDirectory(SAMPLE_PATIENTS);
  }
  return notConnectedDirectory;
}

void chooseDirectory().then((directory) => {
  createRoot(document.getElementById('root')!).render(
    <StrictMode>
      <IconContext.Provider value={{ size: 18, weight: 'regular' }}>
        <App directory={directory} />
      </IconContext.Provider>
    </StrictMode>,
  );
});
