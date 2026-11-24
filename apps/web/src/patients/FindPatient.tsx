import { MagnifyingGlass } from '@phosphor-icons/react';
import { useEffect, useRef, useState, type CSSProperties, type FormEvent } from 'react';
import { Trans, useTranslation } from 'react-i18next';
import { errorCode } from '../api/client';
import { useApp } from '../app/context';
import { href } from '../app/router';
import { useSearchFocusTarget } from '../app/search-focus';
import { formatDate } from '../i18n';
import { TextField } from '../ui/Field';
import { errorKey } from '../ui/errors';
import { Notice } from '../ui/Notice';
import type { SearchOutcome } from './directory';
import { displayIds, displayName } from './display';
import { matchesFormat, normalizeIdentifier } from './identifiers';
import { displayAge, todayIso, type Patient } from './patient';
import { IG_KIND_FOR, REGISTRY_ID_TYPES, type RegistryIdType } from './registry-ids';

type SearchState =
  | { readonly phase: 'idle' }
  | { readonly phase: 'loading' }
  | { readonly phase: 'done'; readonly outcome: SearchOutcome }
  | { readonly phase: 'failed'; readonly code: string };

const NUMERIC: ReadonlySet<RegistryIdType> = new Set(['NATIONAL_ID']);

/** Client Registry search by one identifier (CR-01). The registry API has no name search (OQ-CR-01). */
export function FindPatient() {
  const { t } = useTranslation();
  const { directory } = useApp();
  const [type, setType] = useState<RegistryIdType>('NATIONAL_ID');
  const [value, setValue] = useState('');
  const [missing, setMissing] = useState(false);
  const [formatWarning, setFormatWarning] = useState(false);
  const [state, setState] = useState<SearchState>({ phase: 'idle' });
  const searchRef = useRef<HTMLInputElement>(null);
  const latest = useRef(0);
  useSearchFocusTarget(searchRef);

  // Clear old results when the question changes, so stale matches are never shown against a new query.
  useEffect(() => {
    setState({ phase: 'idle' });
    setMissing(false);
    setFormatWarning(false);
  }, [type]);

  async function onSubmit(e: FormEvent) {
    e.preventDefault();
    if (!value.trim()) {
      setMissing(true);
      searchRef.current?.focus();
      return;
    }
    setMissing(false);
    const kind = IG_KIND_FOR[type];
    setFormatWarning(kind !== undefined && !matchesFormat(kind, normalizeIdentifier(kind, value)));
    const ticket = ++latest.current;
    setState({ phase: 'loading' });
    try {
      const outcome = await directory.search({ type, value });
      if (ticket === latest.current) setState({ phase: 'done', outcome });
    } catch (err) {
      if (ticket === latest.current) setState({ phase: 'failed', code: errorCode(err) });
    }
  }

  const kind = IG_KIND_FOR[type];
  return (
    <div className="find">
      <header className="page__header">
        <h1 className="page__title">{t('find.title')}</h1>
        <p className="page__intro">{t('find.intro')}</p>
      </header>

      <form className="search" onSubmit={onSubmit} noValidate role="search">
        <div className="search__row search__row--typed">
          <div className="field">
            <label className="field__label" htmlFor="find-type">
              {t('find.idType')}
            </label>
            <p className="field__hint" id="find-type-hint">
              {t('find.idTypeHint')}
            </p>
            <select
              id="find-type"
              className="input select"
              aria-describedby="find-type-hint"
              value={type}
              onChange={(e) => setType(e.target.value as RegistryIdType)}
            >
              {REGISTRY_ID_TYPES.map((id) => (
                <option key={id} value={id}>
                  {t(`registryId.${id}`)}
                </option>
              ))}
            </select>
          </div>
          <TextField
            key={type}
            inputRef={searchRef}
            label={t('find.number', { type: t(`registryId.${type}`) })}
            hint={kind ? t(`identifierHint.${kind}`) : t('find.numberHint')}
            mono
            inputMode={NUMERIC.has(type) ? 'numeric' : 'text'}
            value={value}
            onChange={(e) => setValue(e.target.value)}
            error={missing ? t('find.valueRequired') : undefined}
            warning={formatWarning && kind ? t(`identifierWarning.${kind}`) : undefined}
            aria-keyshortcuts="/"
          />
          <button type="submit" className="btn btn--primary search__submit">
            <MagnifyingGlass aria-hidden weight="bold" />
            {t('find.submit')}
          </button>
        </div>
        <p className="search__shortcut">
          <Trans i18nKey="find.shortcut" components={{ kbd: <kbd /> }} />
        </p>
      </form>
      <p className="search__emergency">
        <a href={href.emergency}>{t('emergency.findLink')}</a>
      </p>

      <section className="results" aria-live="polite" aria-busy={state.phase === 'loading'}>
        <Results state={state} />
      </section>
    </div>
  );
}

function Results({ state }: { state: SearchState }) {
  const { t } = useTranslation();
  switch (state.phase) {
    case 'idle':
      return null;
    case 'loading':
      return (
        <div className="skeleton" role="status">
          <span className="visually-hidden">{t('find.searching')}</span>
          {[0, 1].map((i) => (
            <div key={i} className="skeleton__row" aria-hidden>
              <span className="skeleton__bar skeleton__bar--wide" />
              <span className="skeleton__bar" />
            </div>
          ))}
        </div>
      );
    case 'failed':
      return (
        <Notice tone="problem" title={t(`errors.${errorKey(state.code)}.title`)}>
          {t(`errors.${errorKey(state.code)}.body`)}
        </Notice>
      );
    case 'done':
      if (state.outcome.status === 'not-connected') {
        return (
          <Notice tone="attention" title={t('find.notConnectedTitle')}>
            {t('find.notConnectedBody')}
          </Notice>
        );
      }
      if (state.outcome.patients.length === 0) {
        return (
          <Notice
            tone="info"
            title={t('find.noneTitle')}
            action={
              <a className="btn btn--secondary" href={href.register}>
                {t('nav.register')}
              </a>
            }
          >
            {t('find.noneBody')}
          </Notice>
        );
      }
      return <ResultList patients={state.outcome.patients} />;
  }
}

function ResultList({ patients }: { patients: readonly Patient[] }) {
  const { t, i18n } = useTranslation();
  const today = todayIso();
  return (
    <>
      <h2 className="results__count">{t('find.results', { count: patients.length })}</h2>
      <p className="results__hint">{t('find.resultsHint')}</p>
      <ul className="results__list">
        {patients.map((p, i) => {
          const age = displayAge(p, today);
          return (
            <li key={p.id} style={{ '--i': i } as CSSProperties}>
              <a className="result" href={href.patient(p.id)}>
                <span className="result__who">
                  <span className="result__name">{displayName(p, t)}</span>
                  <span className="result__facts">
                    <span>{t(`sex.${p.sex}`)}</span>
                    {age && <span>{t(`age.${age.unit}`, { count: age.count })}</span>}
                    {p.birthDate && (
                      <span>
                        {t('patient.born', { date: formatDate(p.birthDate, i18n.language) })}
                      </span>
                    )}
                  </span>
                </span>
                <span className="result__ids">
                  {displayIds(p, t).map((id) => (
                    <span key={id.key} className="result__id">
                      <span className="label">{id.label}</span>
                      <span className="mono">{id.value}</span>
                    </span>
                  ))}
                </span>
              </a>
            </li>
          );
        })}
      </ul>
    </>
  );
}
