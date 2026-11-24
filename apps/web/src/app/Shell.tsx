import { List, MagnifyingGlass, Plugs, Siren, UserPlus } from '@phosphor-icons/react';
import { useEffect, useState, type ReactNode } from 'react';
import { useTranslation } from 'react-i18next';
import { LANGUAGES, setLanguage, type Language } from '../i18n';
import { IdentityBand } from '../patients/IdentityBand';
import { useApp } from './context';
import { href, navigate, type Route } from './router';
import { isTyping, requestSearchFocus } from './search-focus';

const LATER = ['consultation', 'orders', 'pharmacy', 'billing', 'claims', 'reports'] as const;
const LANGUAGE_NAMES: Record<Language, string> = { en: 'English', sw: 'Kiswahili' };

export function Shell({ route, children }: { route: Route; children: ReactNode }) {
  const { t, i18n } = useTranslation();
  const { directory, openPatient } = useApp();
  const [menuOpen, setMenuOpen] = useState(false);

  // "/" jumps to patient search from anywhere, unless the user is typing.
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key !== '/' || e.ctrlKey || e.metaKey || e.altKey || isTyping(e.target)) return;
      e.preventDefault();
      if (route.name !== 'find') navigate(href.find);
      requestSearchFocus();
    };
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [route.name]);

  const current = (name: Route['name']) => (route.name === name ? 'page' : undefined);

  return (
    <div className="shell" data-menu={menuOpen ? 'open' : undefined}>
      <a
        className="skip"
        href="#main"
        onClick={(e) => {
          e.preventDefault(); // hash routing: focus instead of changing the hash
          document.getElementById('main')?.focus();
        }}
      >
        {t('shell.skip')}
      </a>

      <aside className="sidebar" id="sidebar">
        <p className="brand">
          <span className="brand__name">GWENA</span>
          <span className="brand__vendor">{t('app.vendor')}</span>
        </p>
        <nav aria-label={t('shell.mainNav')} onClick={() => setMenuOpen(false)}>
          <h2 className="nav__group label" id="nav-patients">
            {t('shell.patients')}
          </h2>
          <ul className="nav__list" aria-labelledby="nav-patients">
            <li>
              <a className="nav__link" href={href.find} aria-current={current('find')}>
                <MagnifyingGlass aria-hidden />
                {t('nav.find')}
              </a>
            </li>
            <li>
              <a className="nav__link" href={href.register} aria-current={current('register')}>
                <UserPlus aria-hidden />
                {t('nav.register')}
              </a>
            </li>
            <li>
              <a className="nav__link" href={href.emergency} aria-current={current('emergency')}>
                <Siren aria-hidden />
                {t('nav.emergency')}
              </a>
            </li>
          </ul>
          <h2 className="nav__group label" id="nav-later">
            {t('shell.later')}
          </h2>
          <ul className="nav__list nav__list--later" aria-labelledby="nav-later">
            {LATER.map((key) => (
              <li key={key}>{t(`nav.${key}`)}</li>
            ))}
          </ul>
        </nav>
      </aside>

      <div className="workspace">
        <header className="masthead">
          <div className="topbar">
            <button
              type="button"
              className="btn btn--quiet topbar__menu"
              aria-expanded={menuOpen}
              aria-controls="sidebar"
              onClick={() => setMenuOpen((open) => !open)}
            >
              <List aria-hidden />
              {t('shell.menu')}
            </button>
            <span className="topbar__brand">GWENA</span>
            {/* TODO(phase-1): read the real connection state from the API health endpoint. */}
            <span className="chip chip--attention topbar__status">
              <Plugs aria-hidden weight="bold" />
              {t('shell.hieNotConnected')}
            </span>
            <div className="lang" role="group" aria-label={t('common.language')}>
              {LANGUAGES.map((lng) => (
                <button
                  key={lng}
                  type="button"
                  lang={lng}
                  className="lang__option"
                  aria-pressed={i18n.language === lng}
                  onClick={() => setLanguage(lng)}
                >
                  {LANGUAGE_NAMES[lng]}
                </button>
              ))}
            </div>
          </div>
          {directory.sample && (
            <p className="sample-banner" role="note">
              {t('shell.sampleBanner')}
            </p>
          )}
        </header>
        {openPatient && <IdentityBand patient={openPatient} />}

        <main id="main" className="page" tabIndex={-1}>
          {children}
        </main>
      </div>
    </div>
  );
}
