import { ArrowClockwise, CheckCircle, ShieldCheck, XCircle } from '@phosphor-icons/react';
import { useCallback, useEffect, useRef, useState } from 'react';
import { useTranslation } from 'react-i18next';
import type { TFunction } from 'i18next';
import { useApp } from '../app/context';
import { formatDate, formatTime } from '../i18n';
import type { Patient } from '../patients/patient';
import { Notice } from '../ui/Notice';
import type { EligibilityResult, SchemeCover } from './care';

type Phase = 'idle' | 'checking' | 'not-connected' | 'failed';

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
    } catch {
      setPhase('failed');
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
      ) : phase === 'failed' ? (
        <Notice
          tone="problem"
          title={t('eligibility.failedTitle')}
          action={
            <button type="button" className="btn btn--secondary" onClick={() => void run()}>
              {t('eligibility.checkAgain')}
            </button>
          }
        >
          {t('eligibility.failedBody')}
        </Notice>
      ) : result ? (
        <CoverResult result={result} onRecheck={() => void run()} />
      ) : (
        <div className="cover__start">
          <p className="section__text">{t('eligibility.intro')}</p>
          <button type="button" className="btn btn--secondary" onClick={() => void run()}>
            <ShieldCheck aria-hidden />
            {t('eligibility.check')}
          </button>
        </div>
      )}
    </div>
  );
}

function CoverResult({ result, onRecheck }: { result: EligibilityResult; onRecheck: () => void }) {
  const { t, i18n } = useTranslation();
  const Icon = result.eligible ? CheckCircle : XCircle;
  return (
    <div className="cover__result">
      <div className="cover__head">
        <p className={`verdict verdict--${result.eligible ? 'ok' : 'bad'}`}>
          <Icon aria-hidden weight="fill" />
          {result.eligible ? t('eligibility.eligible') : t('eligibility.notEligible')}
        </p>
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
            {result.schemes.map((s) => (
              <tr key={s.scheme}>
                <th scope="row" className="mono">
                  {s.scheme}
                </th>
                <td>
                  <span className={`chip ${CHIP[s.status]}`}>{t(`scheme.status.${s.status}`)}</span>
                </td>
                <td>{period(s, i18n.language, t)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      ) : (
        <p className="section__text">{t('eligibility.noSchemes')}</p>
      )}

      {!result.eligible && (
        <div className="cover__why">
          {result.reasons.length > 0 && (
            <>
              <h3 className="label">{t('eligibility.reasons')}</h3>
              <ul>
                {result.reasons.map((r) => (
                  <li key={r}>{r}</li>
                ))}
              </ul>
            </>
          )}
          {/* TODO(DHA-SPEC): official guidance per reason (OQ-ELG-04). */}
          <h3 className="label">{t('eligibility.nextTitle')}</h3>
          <p>{t('eligibility.nextSteps')}</p>
        </div>
      )}
    </div>
  );
}

const CHIP = { covered: 'chip--ok', notCovered: 'chip--bad', waiting: 'chip--attention' } as const;

function period(s: SchemeCover, lng: string, t: TFunction): string {
  if (s.status === 'waiting' && s.waitingUntil) {
    return t('eligibility.waitingUntil', { date: formatDate(s.waitingUntil, lng) });
  }
  if (s.from && s.to) {
    return t('eligibility.periodRange', {
      from: formatDate(s.from, lng),
      to: formatDate(s.to, lng),
    });
  }
  return t('eligibility.noPeriod');
}
