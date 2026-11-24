import i18n from 'i18next';
import { initReactI18next } from 'react-i18next';
import en from './en.json';
import sw from './sw.json';

export const LANGUAGES = ['en', 'sw'] as const;
export type Language = (typeof LANGUAGES)[number];

const stored = localStorage.getItem('gwena.lang');
const initial: Language = stored === 'sw' ? 'sw' : 'en';

// Swahili strings need review by a native speaker familiar with clinical/SHA terms (OQ-UX-01).
void i18n.use(initReactI18next).init({
  resources: { en: { translation: en }, sw: { translation: sw } },
  lng: initial,
  fallbackLng: 'en',
  interpolation: { escapeValue: false },
});

// Keep <html lang> in step so screen readers pronounce Kiswahili correctly.
document.documentElement.lang = initial;
i18n.on('languageChanged', (lng) => {
  document.documentElement.lang = lng;
});

/** Only the language choice is stored in the browser. Never patient data. */
export function setLanguage(lng: Language): void {
  void i18n.changeLanguage(lng);
  localStorage.setItem('gwena.lang', lng);
}

/** Dates for display. Parsed as UTC so a birth date never shifts by a day. */
export function formatDate(iso: string, lng: string): string {
  const d = new Date(`${iso}T00:00:00Z`);
  if (Number.isNaN(d.getTime())) return iso;
  return new Intl.DateTimeFormat(lng === 'sw' ? 'sw-KE' : 'en-KE', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
    timeZone: 'UTC',
  }).format(d);
}

/** Clock time for display, in the facility's local time. */
export function formatTime(iso: string, lng: string): string {
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return '';
  return new Intl.DateTimeFormat(lng === 'sw' ? 'sw-KE' : 'en-KE', {
    hour: '2-digit',
    minute: '2-digit',
  }).format(d);
}

export default i18n;
