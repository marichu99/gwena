import { MagnifyingGlass } from '@phosphor-icons/react';
import { useEffect, useRef, useState, type CSSProperties, type FormEvent } from 'react';
import { Trans, useTranslation } from 'react-i18next';
import { useApp } from '../app/context';
import { href } from '../app/router';
import { useSearchFocusTarget } from '../app/search-focus';
import { formatDate } from '../i18n';
import { Notice } from '../ui/Notice';
import { Segmented } from '../ui/Segmented';
import { TextField } from '../ui/Field';
import type { SearchOutcome, SearchQuery } from './directory';
import {
  IDENTIFIER_KINDS,
  matchesFormat,
  normalizeIdentifier,
  type IdentifierKind,
} from './identifiers';
import { ageOf, fullName, todayIso, type Patient } from './patient';

type Mode = 'id' | 'name';
type SearchState =
  | { readonly phase: 'idle' }
  | { readonly phase: 'loading' }
  | { readonly phase: 'done'; readonly outcome: SearchOutcome }
  | { readonly phase: 'failed' };

const INPUT_MODE: Record<IdentifierKind, 'numeric' | 'tel' | 'text'> = {
  shaNumber: 'text',
  nationalId: 'numeric',
  phone: 'tel',
  householdNumber: 'text',
};

export function FindPatient() {
  const { t } = useTranslation();
  const { directory } = useApp();
  const [mode, setMode] = useState<Mode>('id');
  const [kind, setKind] = useState<IdentifierKind>('nationalId');
  const [value, setValue] = useState('');
  const [name, setName] = useState('');
  const [birthDate, setBirthDate] = useState('');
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
  }, [mode, kind]);

  async function onSubmit(e: FormEvent) {
    e.preventDefault();
    const query: SearchQuery | undefined =
      mode === 'id'
        ? value.trim()
          ? { by: 'identifier', kind, value }
          : undefined
        : name.trim()
          ? { by: 'name', name, birthDate: birthDate || undefined }
          : undefined;
    if (!query) {
      setMissing(true);
      searchRef.current?.focus();
      return;
    }
    setMissing(false);
    setFormatWarning(mode === 'id' && !matchesFormat(kind, normalizeIdentifier(kind, value)));
    const ticket = ++latest.current;
    setState({ phase: 'loading' });
    try {
      const outcome = await directory.search(query);
      if (ticket === latest.current) setState({ phase: 'done', outcome });
    } catch {
      if (ticket === latest.current) setState({ phase: 'failed' });
    }
  }

  return (
    <div className="find">
      <header className="page__header">
        <h1 className="page__title">{t('find.title')}</h1>
        <p className="page__intro">{t('find.intro')}</p>
      </header>

      <form className="search" onSubmit={onSubmit} noValidate role="search">
        <Segmented<Mode>
          legend={t('find.mode')}
          name="mode"
          value={mode}
          onChange={setMode}
          options={[
            { value: 'id', label: t('find.byId') },
            { value: 'name', label: t('find.byName') },
          ]}
        />

        {mode === 'id' ? (
          <>
            <Segmented<IdentifierKind>
              legend={t('find.idType')}
              name="kind"
              value={kind}
              onChange={setKind}
              options={IDENTIFIER_KINDS.map((k) => ({ value: k, label: t(`identifier.${k}`) }))}
            />
            <div className="search__row">
              <TextField
                key={kind}
                inputRef={searchRef}
                label={t(`identifier.${kind}`)}
                hint={t(`identifierHint.${kind}`)}
                mono
                inputMode={INPUT_MODE[kind]}
                value={value}
                onChange={(e) => setValue(e.target.value)}
                error={missing ? t('find.valueRequired') : undefined}
                warning={formatWarning ? t(`identifierWarning.${kind}`) : undefined}
                aria-keyshortcuts="/"
              />
              <SearchButton />
            </div>
          </>
        ) : (
          <div className="search__row search__row--name">
            <TextField
              inputRef={searchRef}
              label={t('find.name')}
              hint={t('find.nameHint')}
              value={name}
              onChange={(e) => setName(e.target.value)}
              error={missing ? t('find.nameRequired') : undefined}
              aria-keyshortcuts="/"
            />
            <TextField
              type="date"
              label={t('find.birthDate')}
              hint={t('find.birthDateHint')}
              optional
              max={todayIso()}
              value={birthDate}
              onChange={(e) => setBirthDate(e.target.value)}
            />
            <SearchButton />
          </div>
        )}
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

function SearchButton() {
  const { t } = useTranslation();
  return (
    <button type="submit" className="btn btn--primary search__submit">
      <MagnifyingGlass aria-hidden weight="bold" />
      {t('find.submit')}
    </button>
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
          {[0, 1, 2].map((i) => (
            <div key={i} className="skeleton__row" aria-hidden>
              <span className="skeleton__bar skeleton__bar--wide" />
              <span className="skeleton__bar" />
            </div>
          ))}
        </div>
      );
    case 'failed':
      return <Notice tone="problem" title={t('find.notConnectedTitle')} />;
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
          const age = ageOf(p.birthDate, today);
          return (
            <li key={p.id} style={{ '--i': i } as CSSProperties}>
              <a className="result" href={href.patient(p.id)}>
                <span className="result__who">
                  <span className="result__name">{fullName(p)}</span>
                  <span className="result__facts">
                    <span>{t(`sex.${p.sex}`)}</span>
                    <span>{t(`age.${age.unit}`, { count: age.count })}</span>
                    <span>
                      {t('patient.born', { date: formatDate(p.birthDate, i18n.language) })}
                    </span>
                  </span>
                </span>
                <span className="result__ids">
                  {IDENTIFIER_KINDS.filter((k) => p.identifiers[k]).map((k) => (
                    <span key={k} className="result__id">
                      <span className="label">{t(`identifier.${k}`)}</span>
                      <span className="mono">{p.identifiers[k]}</span>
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
