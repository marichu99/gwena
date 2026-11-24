import { useTranslation } from 'react-i18next';

const NAV = [
  'registration',
  'eligibility',
  'visits',
  'consultation',
  'orders',
  'pharmacy',
  'billing',
  'claims',
  'reports',
  'hieStatus',
] as const;

export function App() {
  const { t, i18n } = useTranslation();

  const setLang = (lng: 'en' | 'sw') => {
    void i18n.changeLanguage(lng);
    localStorage.setItem('gwena.lang', lng);
  };

  return (
    <div className="shell">
      <header>
        <strong>{t('app.title')}</strong> <small>{t('app.vendor')}</small>
        <label className="lang">
          {t('common.language')}{' '}
          <select value={i18n.language} onChange={(e) => setLang(e.target.value as 'en' | 'sw')}>
            <option value="en">English</option>
            <option value="sw">Kiswahili</option>
          </select>
        </label>
      </header>
      <nav>
        {NAV.map((key) => (
          <a key={key} href={`#${key}`} title={t('common.comingSoon')}>
            {t(`nav.${key}`)}
          </a>
        ))}
      </nav>
      <main>
        <p>{t('common.comingSoon')}</p>
      </main>
    </div>
  );
}
