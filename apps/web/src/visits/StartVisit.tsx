import { useEffect, useRef, useState, type FormEvent } from 'react';
import type { TFunction } from 'i18next';
import { useTranslation } from 'react-i18next';
import { useApp } from '../app/context';
import { href } from '../app/router';
import { formatTime } from '../i18n';
import { RecordLoading, RecordNotFound } from '../patients/RecordNotFound';
import { usePatientRecord } from '../patients/usePatientRecord';
import { CheckField, TextAreaField } from '../ui/Field';
import { Notice } from '../ui/Notice';
import { Segmented } from '../ui/Segmented';
import {
  CARE_SETTINGS,
  checkVisitDraft,
  needsCoverAcknowledgement,
  type CareSetting,
  type Visit,
} from './care';
import { EligibilityPanel } from './EligibilityPanel';

/** Start a visit for an identified patient: cover first, then how they are seen (ELG-01, ELG-02, CLM-13). */
export function StartVisit({ id }: { id: string }) {
  const { t } = useTranslation();
  const record = usePatientRecord(id);
  const { visits, eligibility } = useApp();
  const cover = eligibility[id];
  // The visit started on this screen, so it confirms the start instead of reporting an open visit.
  const [started, setStarted] = useState<Visit>();

  if (record.state === 'loading') return <RecordLoading />;
  if (record.state === 'missing') return <RecordNotFound />;

  const open = visits[id];
  return (
    <div className="visit">
      <header className="page__header">
        <h1 className="page__title">{t('visit.title')}</h1>
        <p className="page__intro">{t('visit.intro')}</p>
      </header>
      {started ? (
        <StartedNotice visit={started} patientId={id} />
      ) : open ? (
        <OpenVisitNotice visit={open} patientId={id} />
      ) : (
        <>
          <section className="visit__step" aria-labelledby="visit-cover">
            <h2 className="section__title" id="visit-cover">
              {t('visit.eligibilityStep')}
            </h2>
            <EligibilityPanel patient={record.patient} autoCheck />
          </section>
          {cover?.mustBlock ? null : <VisitForm patientId={id} onStarted={setStarted} />}
        </>
      )}
    </div>
  );
}

function OpenVisitNotice({ visit, patientId }: { visit: Visit; patientId: string }) {
  const { t, i18n } = useTranslation();
  return (
    <Notice
      tone="info"
      title={t('visit.alreadyOpenTitle')}
      action={
        <a className="btn btn--secondary" href={href.patient(patientId)}>
          {t('visit.backToPatient')}
        </a>
      }
    >
      {t('visit.alreadyOpenBody', {
        reference: visit.reference,
        time: formatTime(visit.startedAt, i18n.language),
      })}
    </Notice>
  );
}

function VisitForm({
  patientId,
  onStarted,
}: {
  patientId: string;
  onStarted: (visit: Visit) => void;
}) {
  const { t } = useTranslation();
  const { care, eligibility, rememberVisit } = useApp();
  const [careSetting, setCareSetting] = useState<CareSetting>('outpatient');
  const [emergency, setEmergency] = useState(false);
  const [reason, setReason] = useState('');
  const [acknowledged, setAcknowledged] = useState(false);
  const [attempted, setAttempted] = useState(false);
  const [saving, setSaving] = useState(false);
  const [notConnected, setNotConnected] = useState(false);
  const noticeRef = useRef<HTMLDivElement>(null);

  const cover = eligibility[patientId];
  const draft = { patientId, careSetting, emergency, reason, coverAcknowledged: acknowledged };
  const errors = attempted ? checkVisitDraft(draft, cover) : {};
  const showAcknowledge = needsCoverAcknowledgement(emergency, cover);

  useEffect(() => {
    if (notConnected) noticeRef.current?.focus();
  }, [notConnected]);

  async function onSubmit(e: FormEvent) {
    e.preventDefault();
    setAttempted(true);
    if (Object.keys(checkVisitDraft(draft, cover)).length > 0) {
      document.getElementById('visit-ack')?.focus();
      return;
    }
    setSaving(true);
    try {
      const outcome = await care.startVisit(draft);
      if (outcome.status === 'ok') {
        rememberVisit(outcome.visit);
        onStarted(outcome.visit);
      } else {
        setNotConnected(true);
      }
    } finally {
      setSaving(false);
    }
  }

  return (
    <form
      className="form visit__step"
      onSubmit={onSubmit}
      noValidate
      aria-labelledby="visit-details"
    >
      <h2 className="section__title" id="visit-details">
        {t('visit.detailsStep')}
      </h2>
      <div className="form__group">
        <Segmented
          legend={t('visit.careSetting')}
          name="careSetting"
          value={careSetting}
          options={CARE_SETTINGS.map((s) => ({ value: s, label: t(`visit.${s}`) }))}
          onChange={setCareSetting}
        />
        <CheckField
          id="visit-emergency"
          label={t('visit.emergency')}
          hint={t('visit.emergencyHint')}
          checked={emergency}
          onChange={setEmergency}
        />
        <TextAreaField
          id="visit-reason"
          label={t('visit.reason')}
          hint={t('visit.reasonHint')}
          optional
          value={reason}
          onChange={(e) => setReason(e.target.value)}
        />
        {showAcknowledge && (
          <CheckField
            id="visit-ack"
            label={t('visit.acknowledge')}
            checked={acknowledged}
            onChange={setAcknowledged}
            error={errors.coverAcknowledged ? t('visit.acknowledgeRequired') : undefined}
          />
        )}
      </div>
      {notConnected && (
        <Notice ref={noticeRef} tone="attention" title={t('visit.notConnectedTitle')}>
          {t('visit.notConnectedBody')}
        </Notice>
      )}
      <div className="form__actions">
        <button type="submit" className="btn btn--primary" disabled={saving}>
          {saving ? t('visit.starting') : t('visit.submit')}
        </button>
        <a className="btn btn--quiet" href={href.patient(patientId)}>
          {t('common.cancel')}
        </a>
      </div>
    </form>
  );
}

function StartedNotice({ visit, patientId }: { visit: Visit; patientId: string }) {
  const { t, i18n } = useTranslation();
  const ref = useRef<HTMLDivElement>(null);
  useEffect(() => ref.current?.focus(), []);
  return (
    <Notice
      ref={ref}
      tone="success"
      title={t('visit.startedTitle')}
      action={
        <a className="btn btn--primary" href={href.patient(patientId)}>
          {t('visit.backToPatient')}
        </a>
      }
    >
      {t('visit.startedBody', {
        setting: settingLabel(t, visit.careSetting, visit.emergency),
        reference: visit.reference,
        time: formatTime(visit.startedAt, i18n.language),
      })}
    </Notice>
  );
}

export function settingLabel(t: TFunction, setting: CareSetting, emergency: boolean): string {
  const base = t(`visit.${setting}`);
  return emergency ? t('visit.emergencySetting', { setting: base }) : base;
}
