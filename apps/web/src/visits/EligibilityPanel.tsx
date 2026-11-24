import { ArrowClockwise, Shield } from '@phosphor-icons/react';
import { useCallback, useEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import type { TFunction } from 'i18next';
import { useApp } from '../app/context';
import { formatDate, formatTime } from '../i18n';
import type { Patient } from '../patients/patient';
import { errorCode } from '../api/client';
import { Notice } from '../ui/Notice';
import { errorKey } from '../ui/errors';
import type { EligibilityResult, SchemeCover } from './care';

type Phase = 'idle' | 'checking' | 'not-connected' | { readonly failed: string };

/**
 * Checks and shows a patient's SHA cover (ELG-01, ELG-03). The latest result is kept for the session,
 * so the visit screen and the summary show the same answer.
 */
export function EligibilityPanel({
  patient,
  autoCheck = false,
}: {
  patient: Patient;
  autoCheck?: boolean;
}) {
  const { t } = useTranslation();
  const { care, eligibility, rememberEligibility } = useApp();
  const result = eligibility[patient.id];
  const [phase, setPhase] = useState<Phase>('idle');
  const started = useRef(false);

  const run = useCallback(async () => {
    setPhase('checking');
    try {
      const outcome = await care.checkEligibility(patient);
      if (outcome.status === 'ok') {
        rememberEligibility(patient.id, outcome.result);
        setPhase('idle');
      } else {
        setPhase('not-connected');
      }
    } catch (e) {
      setPhase({ failed: errorCode(e) });
    }
  }, [care, patient, rememberEligibility]);

  useEffect(() => {
    if (autoCheck && !result && !patient.unidentified && !started.current) {
      started.current = true;
      void run();
    }
  }, [autoCheck, result, patient.unidentified, run]);

  if (patient.unidentified) {
    return <p className="section__text">{t('eligibility.unidentifiedBody')}</p>;
  }

  return (
    <div className="cover" aria-live="polite">
      {phase === 'checking' ? (
        <div className="cover__checking" role="status">
          <span className="skeleton__bar skeleton__bar--wide" aria-hidden />
          <span>{t('eligibility.checking')}</span>
        </div>
      ) : phase === 'not-connected' ? (
        <Notice tone="attention" title={t('eligibility.notConnectedTitle')}>
          {t('eligibility.notConnectedBody')}
        </Notice>
      ) : typeof phase === 'object' ? (
        <Notice
          tone="problem"
          title={t(`errors.${errorKey(phase.failed)}.title`)}
          action={
            <button type="button" className="btn btn--secondary" onClick={() => void run()}>
              {t('eligibility.checkAgain')}
            </button>
          }
        >
          {t(`errors.${errorKey(phase.failed)}.body`)}
        </Notice>
      ) : result ? (
        <CoverResult result={result} onRecheck={() => void run()} />
      ) : (
        <div className="cover__start">
          <p className="section__text">{t('eligibility.intro')}</p>
          <button type="button" className="btn btn--secondary" onClick={() => void run()}>
            <Shield aria-hidden />
            {t('eligibility.check')}
          </button>
        </div>
      )}
    </div>
  );
}

function CoverResult({ result, onRecheck }: { result: EligibilityResult; onRecheck: () => void }) {
  const { t, i18n } = useTranslation();
  const detailed = result.schemes.filter((s) => s.reason || s.message || s.possibleSolution);
  return (
    <div className="cover__stack">
      {result.mustBlock && <DeceasedNotice />}
      <div className="cover__result">
        <div className="cover__head">
          {/* AfyaLink's own words: GWENA doesn't judge eligibility until the status values are known. */}
          <p className="verdict">
            <Shield aria-hidden weight="bold" />
            {result.statusDesc ?? t('eligibility.received')}
          </p>
          {result.statusCode && <span className="chip">{result.statusCode}</span>}
          <span className="cover__time">
            {t('eligibility.checkedAt', { time: formatTime(result.checkedAt, i18n.language) })}
          </span>
          <button type="button" className="btn btn--quiet cover__recheck" onClick={onRecheck}>
            <ArrowClockwise aria-hidden />
            {t('eligibility.checkAgain')}
          </button>
        </div>

        {result.schemes.length > 0 ? (
          <table className="cover__table">
            <thead>
              <tr>
                <th scope="col" className="label">
                  {t('eligibility.scheme')}
                </th>
                <th scope="col" className="label">
                  {t('eligibility.status')}
                </th>
                <th scope="col" className="label">
                  {t('eligibility.period')}
                </th>
              </tr>
            </thead>
            <tbody>
              {result.schemes.map((s, i) => (
                <tr key={`${s.name}-${i}`}>
                  <th scope="row">
                    <span className="mono">{s.name}</span>
                    {s.memberType && <span className="cover__member">{s.memberType}</span>}
                  </th>
                  <td>
                    {s.status ? (
                      <span className="chip">{s.status}</span>
                    ) : (
                      t('eligibility.noPeriod')
                    )}
                  </td>
                  <td>{period(s, i18n.language, t)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        ) : (
          <p className="section__text cover__empty">{t('eligibility.noSchemes')}</p>
        )}

        {detailed.map((s, i) => (
          <div key={`${s.name}-why-${i}`} className="cover__why">
            <h3 className="label">{s.name}</h3>
            {(s.reason || s.message) && (
              <p>
                <span className="cover__term">{t('eligibility.why')}</span>{' '}
                {[s.reason, s.message].filter((x, j, all) => x && all.indexOf(x) === j).join('. ')}
              </p>
            )}
            {s.possibleSolution && (
              <p>
                <span className="cover__term">{t('eligibility.whatToDo')}</span>{' '}
                {s.possibleSolution}
              </p>
            )}
          </div>
        ))}
      </div>
    </div>
  );
}

/** DHA: when the registry says the patient is not alive, every SHA transaction must stop. */
export function DeceasedNotice() {
  const { t } = useTranslation();
  return (
    <Notice tone="problem" title={t('eligibility.deceasedTitle')}>
      {t('eligibility.deceasedBody')}
    </Notice>
  );
}

const ISO_PREFIX = /^\d{4}-\d{2}-\d{2}/;
const asDate = (value: string, lng: string) =>
  ISO_PREFIX.test(value) ? formatDate(value.slice(0, 10), lng) : value;

function period(s: SchemeCover, lng: string, t: TFunction): string {
  if (s.from && s.to)
    return t('eligibility.periodRange', { from: asDate(s.from, lng), to: asDate(s.to, lng) });
  if (s.from) return t('eligibility.periodFrom', { date: asDate(s.from, lng) });
  if (s.to) return t('eligibility.periodTo', { date: asDate(s.to, lng) });
  return t('eligibility.noPeriod');
}
