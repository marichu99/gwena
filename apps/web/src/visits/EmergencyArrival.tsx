import { Siren } from '@phosphor-icons/react';
import { useEffect, useRef, useState, type FormEvent } from 'react';
import { useTranslation } from 'react-i18next';
import { useApp } from '../app/context';
import { href, navigate } from '../app/router';
import { checkUnidentified, SEXES, type Sex, type UnidentifiedDraft } from '../patients/patient';
import { FieldMessage, TextAreaField, TextField } from '../ui/Field';
import { Notice } from '../ui/Notice';
import { Segmented } from '../ui/Segmented';
import { CARE_SETTINGS, type CareSetting } from './care';

/**
 * Emergency arrival who can't be identified yet (CLM-13, readiness Q12 "ECCIF unknown patient").
 * Care starts first; identification follows. How SHA expects this visit and its claim to be raised,
 * and how the record is linked later, are OQ-CLM-10.
 */
export function EmergencyArrival() {
  const { t } = useTranslation();
  const { directory, care, setOpenPatient, rememberVisit } = useApp();
  const [draft, setDraft] = useState<UnidentifiedDraft>({
    sex: '',
    approxAge: '',
    description: '',
  });
  const [careSetting, setCareSetting] = useState<CareSetting>('outpatient');
  const [attempted, setAttempted] = useState(false);
  const [saving, setSaving] = useState(false);
  const [notConnected, setNotConnected] = useState(false);
  const noticeRef = useRef<HTMLDivElement>(null);

  // Like registration, this is never about the patient who was open.
  useEffect(() => setOpenPatient(undefined), [setOpenPatient]);

  const errors = attempted ? checkUnidentified(draft) : {};
  const set = <K extends keyof UnidentifiedDraft>(key: K, value: UnidentifiedDraft[K]) =>
    setDraft((d) => ({ ...d, [key]: value }));

  async function onSubmit(e: FormEvent) {
    e.preventDefault();
    setAttempted(true);
    setNotConnected(false);
    const found = checkUnidentified(draft);
    if (found.sex) return document.getElementById(`em-sex-${SEXES[0]}`)?.focus();
    if (found.approxAge) return document.getElementById('em-age')?.focus();
    setSaving(true);
    try {
      const registered = await directory.registerUnidentified(draft);
      if (registered.status !== 'ok') {
        setNotConnected(true);
        requestAnimationFrame(() => noticeRef.current?.focus());
        return;
      }
      const patient = registered.patient;
      const started = await care.startVisit({
        patientId: patient.id,
        careSetting,
        emergency: true,
        reason: '',
        coverAcknowledged: false,
      });
      if (started.status === 'ok') rememberVisit(started.visit);
      setOpenPatient(patient);
      navigate(href.patient(patient.id));
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className="emergency">
      <header className="page__header">
        <h1 className="page__title page__title--icon">
          <Siren aria-hidden weight="bold" />
          {t('emergency.title')}
        </h1>
        <p className="page__intro">{t('emergency.intro')}</p>
        <p className="page__intro">
          <a href={href.find}>{t('emergency.knownLink')}</a>
        </p>
      </header>

      {notConnected && (
        <Notice ref={noticeRef} tone="attention" title={t('visit.notConnectedTitle')}>
          {t('visit.notConnectedBody')}
        </Notice>
      )}

      <form className="form" onSubmit={onSubmit} noValidate>
        <fieldset className="form__group">
          <legend className="section__title">{t('emergency.about')}</legend>
          <div className="form__row">
            <fieldset
              className="choice"
              data-state={errors.sex ? 'error' : undefined}
              aria-describedby={errors.sex ? 'em-sex-msg' : undefined}
            >
              <legend className="field__label">{t('register.sex')}</legend>
              <div className="choice__options">
                {SEXES.map((sex: Sex) => (
                  <label key={sex} className="choice__option">
                    <input
                      id={`em-sex-${sex}`}
                      type="radio"
                      name="sex"
                      value={sex}
                      checked={draft.sex === sex}
                      onChange={() => set('sex', sex)}
                    />
                    <span>{t(`sex.${sex}`)}</span>
                  </label>
                ))}
              </div>
              <FieldMessage
                id="em-sex-msg"
                error={errors.sex ? t('emergency.sexRequired') : undefined}
              />
            </fieldset>
            <TextField
              id="em-age"
              label={t('emergency.approxAge')}
              hint={t('emergency.approxAgeHint')}
              optional
              inputMode="numeric"
              value={draft.approxAge}
              onChange={(e) => set('approxAge', e.target.value)}
              error={errors.approxAge ? t('emergency.ageInvalid') : undefined}
            />
          </div>
          <TextAreaField
            id="em-description"
            label={t('emergency.description')}
            hint={t('emergency.descriptionHint')}
            optional
            value={draft.description}
            onChange={(e) => set('description', e.target.value)}
          />
          <Segmented
            legend={t('visit.careSetting')}
            name="careSetting"
            value={careSetting}
            options={CARE_SETTINGS.map((s) => ({ value: s, label: t(`visit.${s}`) }))}
            onChange={setCareSetting}
          />
        </fieldset>
        <div className="form__actions">
          <button type="submit" className="btn btn--primary" disabled={saving}>
            {saving ? t('emergency.starting') : t('emergency.submit')}
          </button>
        </div>
      </form>
    </div>
  );
}
