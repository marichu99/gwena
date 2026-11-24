import { Play } from '@phosphor-icons/react';
import { useTranslation } from 'react-i18next';
import { useApp } from '../app/context';
import { href } from '../app/router';
import { formatTime } from '../i18n';
import { Notice } from '../ui/Notice';
import { EligibilityPanel } from '../visits/EligibilityPanel';
import { settingLabel } from '../visits/StartVisit';
import { displayIds } from './display';
import { IDENTIFIER_KINDS, matchesFormat } from './identifiers';
import { RecordLoading, RecordNotFound } from './RecordNotFound';
import { usePatientRecord } from './usePatientRecord';

export function PatientSummary({ id }: { id: string }) {
  const { t, i18n } = useTranslation();
  const record = usePatientRecord(id);
  const { visits, eligibility } = useApp();

  if (record.state === 'loading') return <RecordLoading />;
  if (record.state === 'missing') return <RecordNotFound />;

  const patient = record.patient;
  const visit = visits[id];
  return (
    <div className="summary">
      <h1 className="page__title">{t('patient.summary')}</h1>

      {patient.unidentified && (
        <Notice tone="info" title={t('unidentified.title')}>
          {t('unidentified.body')}
        </Notice>
      )}

      <section className="summary__section" aria-labelledby="sum-visit">
        <h2 className="section__title" id="sum-visit">
          {t('visit.section')}
        </h2>
        {visit ? (
          <dl className="facts">
            <div className="facts__item">
              <dt className="label">{t('visit.reference')}</dt>
              <dd>
                <span className="mono">{visit.reference}</span>
                {visit.emergency && (
                  <span className="chip chip--bad">{t('visit.emergencyChip')}</span>
                )}
              </dd>
            </div>
            <div className="facts__item">
              <dt className="label">{t('visit.startedAt')}</dt>
              <dd>
                {settingLabel(t, visit.careSetting, false)},{' '}
                {formatTime(visit.startedAt, i18n.language)}
              </dd>
            </div>
          </dl>
        ) : (
          <div className="summary__row">
            <p className="section__text">{t('visit.none')}</p>
            {!patient.unidentified && !eligibility[id]?.mustBlock && (
              <a className="btn btn--primary" href={href.startVisit(id)}>
                <Play aria-hidden weight="fill" />
                {t('visit.start')}
              </a>
            )}
          </div>
        )}
      </section>

      <section className="summary__section" aria-labelledby="sum-cover">
        <h2 className="section__title" id="sum-cover">
          {t('visit.eligibilityStep')}
        </h2>
        <EligibilityPanel patient={patient} />
      </section>

      <section className="summary__section" aria-labelledby="sum-ids">
        <h2 className="section__title" id="sum-ids">
          {t('patient.identifiers')}
        </h2>
        <dl className="facts">
          {patient.unidentified && (
            <div className="facts__item">
              <dt className="label">{t('unidentified.reference')}</dt>
              <dd>
                <span className="mono">{patient.unidentified.reference}</span>
              </dd>
            </div>
          )}
          {patient.registryIds
            ? displayIds(patient, t).map((id) => (
                <div key={id.key} className="facts__item">
                  <dt className="label">{id.label}</dt>
                  <dd>
                    <span className="mono">{id.value}</span>
                  </dd>
                </div>
              ))
            : IDENTIFIER_KINDS.map((kind) => {
                const value = patient.identifiers[kind];
                return (
                  <div key={kind} className="facts__item">
                    <dt className="label">{t(`identifier.${kind}`)}</dt>
                    <dd>
                      {value ? (
                        <>
                          <span className="mono">{value}</span>
                          {!matchesFormat(kind, value) && (
                            <span className="chip chip--attention">
                              {t('patient.formatWarning')}
                            </span>
                          )}
                        </>
                      ) : (
                        <span className="facts__empty">{t('patient.notRecorded')}</span>
                      )}
                    </dd>
                  </div>
                );
              })}
        </dl>
      </section>
    </div>
  );
}
