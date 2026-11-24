import { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import { useApp } from '../app/context';
import { href } from '../app/router';
import { Notice } from '../ui/Notice';
import { IDENTIFIER_KINDS, matchesFormat } from './identifiers';

type Load = 'loading' | 'missing' | 'ready';

export function PatientSummary({ id }: { id: string }) {
  const { t } = useTranslation();
  const { directory, openPatient, setOpenPatient } = useApp();
  const [load, setLoad] = useState<Load>(openPatient?.id === id ? 'ready' : 'loading');

  useEffect(() => {
    if (openPatient?.id === id) return;
    let live = true;
    setLoad('loading');
    directory.get(id).then(
      (patient) => {
        if (!live) return;
        setOpenPatient(patient);
        setLoad(patient ? 'ready' : 'missing');
      },
      () => live && setLoad('missing'),
    );
    return () => {
      live = false;
    };
  }, [id, directory, openPatient?.id, setOpenPatient]);

  if (load === 'loading') {
    return (
      <p className="page__intro" role="status">
        {t('patient.loading')}
      </p>
    );
  }
  if (load === 'missing' || !openPatient) {
    return (
      <Notice
        tone="info"
        title={t('patient.notFoundTitle')}
        action={
          <a className="btn btn--secondary" href={href.find}>
            {t('nav.find')}
          </a>
        }
      >
        {t('patient.notFoundBody')}
      </Notice>
    );
  }

  const patient = openPatient;
  return (
    <div className="summary">
      <h1 className="page__title">{t('patient.summary')}</h1>

      <section className="summary__section" aria-labelledby="sum-ids">
        <h2 className="section__title" id="sum-ids">
          {t('patient.identifiers')}
        </h2>
        <dl className="facts">
          {IDENTIFIER_KINDS.map((kind) => {
            const value = patient.identifiers[kind];
            return (
              <div key={kind} className="facts__item">
                <dt className="label">{t(`identifier.${kind}`)}</dt>
                <dd>
                  {value ? (
                    <>
                      <span className="mono">{value}</span>
                      {!matchesFormat(kind, value) && (
                        <span className="chip chip--attention">{t('patient.formatWarning')}</span>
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

      <section className="summary__section" aria-labelledby="sum-cover">
        <h2 className="section__title" id="sum-cover">
          {t('patient.coverage')}
        </h2>
        <p className="section__text" id="sum-cover-text">
          {t('patient.coverageBody')}
        </p>
        <button
          type="button"
          className="btn btn--secondary"
          disabled
          aria-describedby="sum-cover-text"
        >
          {t('patient.checkEligibility')}
        </button>
      </section>
    </div>
  );
}
