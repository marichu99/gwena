import { X } from '@phosphor-icons/react';
import { useTranslation } from 'react-i18next';
import { useApp } from '../app/context';
import { href, navigate } from '../app/router';
import { formatDate } from '../i18n';
import { IDENTIFIER_KINDS } from './identifiers';
import { displayName } from './display';
import { displayAge, todayIso, type Patient } from './patient';

/**
 * Shows whose record is open, on every screen, until the patient is closed. Like a wristband or
 * the header of a paper chart: it is there so nobody enters data into the wrong record.
 */
export function IdentityBand({ patient }: { patient: Patient }) {
  const { t, i18n } = useTranslation();
  const { setOpenPatient } = useApp();
  const age = displayAge(patient, todayIso());
  const visit = useApp().visits[patient.id];

  return (
    <section className="band" aria-label={t('patient.band')}>
      <div className="band__who">
        <p className="band__name">
          {displayName(patient, t)}
          {visit?.emergency && <span className="chip chip--bad">{t('visit.emergencyChip')}</span>}
        </p>
        <p className="band__facts">
          <span>{t(`sex.${patient.sex}`)}</span>
          {age &&
            (patient.unidentified ? (
              <span>{t('unidentified.approxAge', { count: age.count })}</span>
            ) : (
              <span>{t(`age.${age.unit}`, { count: age.count })}</span>
            ))}
          {patient.birthDate && (
            <span>{t('patient.born', { date: formatDate(patient.birthDate, i18n.language) })}</span>
          )}
        </p>
      </div>
      <dl className="band__ids">
        {patient.unidentified && (
          <div>
            <dt className="label">{t('unidentified.reference')}</dt>
            <dd className="mono">{patient.unidentified.reference}</dd>
          </div>
        )}
        {IDENTIFIER_KINDS.filter((k) => patient.identifiers[k]).map((kind) => (
          <div key={kind}>
            <dt className="label">{t(`identifier.${kind}`)}</dt>
            <dd className="mono">{patient.identifiers[kind]}</dd>
          </div>
        ))}
      </dl>
      <button
        type="button"
        className="btn btn--quiet band__close"
        onClick={() => {
          setOpenPatient(undefined);
          navigate(href.find);
        }}
      >
        <X aria-hidden weight="bold" />
        {t('patient.close')}
      </button>
    </section>
  );
}
