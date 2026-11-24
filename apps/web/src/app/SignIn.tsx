import { useEffect, useRef, useState, type FormEvent } from 'react';
import { useTranslation } from 'react-i18next';
import { LANGUAGES, setLanguage, type Language } from '../i18n';
import { TextField } from '../ui/Field';
import { Notice } from '../ui/Notice';
import { useSession } from './session';

const LANGUAGE_NAMES: Record<Language, string> = { en: 'English', sw: 'Kiswahili' };

/** Staff sign-in. Staff credentials may be saved by the browser; patient fields never are. */
export function SignIn({ expired }: { expired?: boolean }) {
  const { t, i18n } = useTranslation();
  const { signIn } = useSession();
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [busy, setBusy] = useState(false);
  const [problem, setProblem] = useState<'required' | 'invalid' | 'error'>();
  const userRef = useRef<HTMLInputElement>(null);
  const problemRef = useRef<HTMLDivElement>(null);

  useEffect(() => userRef.current?.focus(), []);
  useEffect(() => {
    if (problem) problemRef.current?.focus();
  }, [problem]);

  async function onSubmit(e: FormEvent) {
    e.preventDefault();
    if (!username.trim() || !password) {
      setProblem('required');
      return;
    }
    setBusy(true);
    setProblem(undefined);
    const result = await signIn(username.trim(), password);
    setBusy(false);
    if (result !== 'ok') {
      setPassword('');
      setProblem(result);
    }
  }

  return (
    <div className="signin">
      <main className="signin__card" id="main">
        <p className="brand">
          <span className="brand__name">GWENA</span>
          <span className="brand__vendor">{t('app.vendor')}</span>
        </p>
        <h1 className="page__title">{t('signIn.title')}</h1>
        <p className="page__intro">{t('signIn.intro')}</p>
        {expired && !problem && (
          <Notice tone="info" title={t('signIn.expiredTitle')}>
            {t('signIn.expiredBody')}
          </Notice>
        )}
        {problem && <Notice ref={problemRef} tone="problem" title={t(`signIn.${problem}`)} />}
        <form className="signin__form" onSubmit={onSubmit} noValidate>
          <TextField
            inputRef={userRef}
            label={t('signIn.username')}
            autoComplete="username"
            autoCapitalize="none"
            value={username}
            onChange={(e) => setUsername(e.target.value)}
          />
          <TextField
            type="password"
            label={t('signIn.password')}
            autoComplete="current-password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />
          <button type="submit" className="btn btn--primary" disabled={busy}>
            {busy ? t('signIn.signingIn') : t('signIn.submit')}
          </button>
        </form>
        <div className="lang signin__lang" role="group" aria-label={t('common.language')}>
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
      </main>
    </div>
  );
}
