import { UserPlus } from '@phosphor-icons/react';
import { useEffect, useRef, useState, type FormEvent } from 'react';
import { useTranslation } from 'react-i18next';
import { useApp } from '../app/context';
import { href, navigate } from '../app/router';
import { FieldMessage, TextField } from '../ui/Field';
import { Notice } from '../ui/Notice';
import { IDENTIFIER_KINDS, type IdentifierKind } from './identifiers';
import {
  SEXES,
  checkDraft,
  emptyDraft,
  todayIso,
  type DraftField,
  type ErrorCode,
  type RegistrationDraft,
} from './patient';

const FIELD_IDS: Record<Exclude<DraftField, IdentifierKind>, string> = {
  givenName: 'reg-given',
  familyName: 'reg-family',
  sex: 'reg-sex-female',
  birthDate: 'reg-birth',
  identifiers: 'reg-id-shaNumber',
};

const INPUT_MODE: Record<IdentifierKind, 'numeric' | 'tel' | 'text'> = {
  shaNumber: 'text',
  nationalId: 'numeric',
  phone: 'tel',
  householdNumber: 'text',
};

function errorKey(field: DraftField, code: ErrorCode): string {
  if (field === 'birthDate') {
    return {
      required: 'birthDateRequired',
      invalidDate: 'birthDateInvalid',
      futureDate: 'birthDateFuture',
    }[code as 'required' | 'invalidDate' | 'futureDate'];
  }
  return field;
}

export function RegisterPatient() {
  const { t } = useTranslation();
  const { directory, setOpenPatient } = useApp();
  const [draft, setDraft] = useState<RegistrationDraft>(emptyDraft);
  const [attempted, setAttempted] = useState(false);
  const [touched, setTouched] = useState<ReadonlySet<IdentifierKind>>(new Set());
  const [saving, setSaving] = useState(false);
  const [notConnected, setNotConnected] = useState(false);
  const summaryRef = useRef<HTMLDivElement>(null);
  const noticeRef = useRef<HTMLDivElement>(null);
  const today = todayIso();

  // A new registration is never about the patient who was open. Close them so their identity band
  // can't sit above someone else's details.
  useEffect(() => setOpenPatient(undefined), [setOpenPatient]);

  const check = checkDraft(draft, today);
  const errors = attempted ? check.errors : {};
  const errorList = Object.entries(errors) as [Exclude<DraftField, IdentifierKind>, ErrorCode][];
  const message = (field: Exclude<DraftField, IdentifierKind>) => {
    const code = errors[field];
    return code ? t(`register.error.${errorKey(field, code)}`) : undefined;
  };

  const set = <K extends keyof RegistrationDraft>(key: K, value: RegistrationDraft[K]) =>
    setDraft((d) => ({ ...d, [key]: value }));
  const setIdentifier = (kind: IdentifierKind, value: string) =>
    setDraft((d) => ({ ...d, identifiers: { ...d.identifiers, [kind]: value } }));

  async function onSubmit(e: FormEvent) {
    e.preventDefault();
    setAttempted(true);
    setNotConnected(false);
    if (Object.keys(check.errors).length > 0) {
      // Move focus to the list of problems, as GOV.UK and WCAG 3.3.1 patterns do.
      requestAnimationFrame(() => summaryRef.current?.focus());
      return;
    }
    setSaving(true);
    try {
      const outcome = await directory.register(draft);
      if (outcome.status === 'ok') {
        setOpenPatient(outcome.patient);
        navigate(href.patient(outcome.patient.id));
        return;
      }
      setNotConnected(true);
      requestAnimationFrame(() => noticeRef.current?.focus());
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className="register">
      <header className="page__header">
        <h1 className="page__title">{t('register.title')}</h1>
        <p className="page__intro">
          {t('register.intro')} <a href={href.find}>{t('register.searchFirst')}</a>
        </p>
      </header>

      {errorList.length > 0 && (
        <div
          className="error-summary"
          ref={summaryRef}
          tabIndex={-1}
          role="alert"
          aria-labelledby="reg-errors"
        >
          <h2 className="error-summary__title" id="reg-errors">
            {t('register.errorSummary')}
          </h2>
          <ul>
            {errorList.map(([field]) => (
              <li key={field}>
                <button
                  type="button"
                  className="link"
                  onClick={() => document.getElementById(FIELD_IDS[field])?.focus()}
                >
                  {message(field)}
                </button>
              </li>
            ))}
          </ul>
        </div>
      )}

      {notConnected && (
        <Notice ref={noticeRef} tone="attention" title={t('register.notConnectedTitle')}>
          {t('register.notConnectedBody')}
        </Notice>
      )}

      <form className="form" onSubmit={onSubmit} noValidate>
        <fieldset className="form__group">
          <legend className="section__title">{t('register.name')}</legend>
          <div className="form__row form__row--names">
            <TextField
              id={FIELD_IDS.givenName}
              label={t('register.givenName')}
              value={draft.givenName}
              onChange={(e) => set('givenName', e.target.value)}
              error={message('givenName')}
            />
            <TextField
              label={t('register.otherNames')}
              optional
              value={draft.otherNames}
              onChange={(e) => set('otherNames', e.target.value)}
            />
            <TextField
              id={FIELD_IDS.familyName}
              label={t('register.familyName')}
              value={draft.familyName}
              onChange={(e) => set('familyName', e.target.value)}
              error={message('familyName')}
            />
          </div>
        </fieldset>

        <fieldset className="form__group">
          <legend className="section__title">{t('register.sexAndBirth')}</legend>
          <div className="form__row">
            <fieldset
              className="choice"
              data-state={errors.sex ? 'error' : undefined}
              aria-describedby={errors.sex ? 'reg-sex-msg' : undefined}
            >
              <legend className="field__label">{t('register.sex')}</legend>
              <div className="choice__options">
                {SEXES.map((sex) => (
                  <label key={sex} className="choice__option">
                    <input
                      id={`reg-sex-${sex}`}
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
              <FieldMessage id="reg-sex-msg" error={message('sex')} />
            </fieldset>
            <TextField
              id={FIELD_IDS.birthDate}
              type="date"
              label={t('register.birthDate')}
              max={today}
              value={draft.birthDate}
              onChange={(e) => set('birthDate', e.target.value)}
              error={message('birthDate')}
            />
          </div>
        </fieldset>

        <fieldset
          className="form__group"
          data-state={errors.identifiers ? 'error' : undefined}
          aria-describedby="reg-ids-hint"
        >
          <legend className="section__title">{t('register.identifiers')}</legend>
          <p className="field__hint" id="reg-ids-hint">
            {t('register.identifiersHint')}
          </p>
          <FieldMessage error={message('identifiers')} />
          <div className="form__row form__row--ids">
            {IDENTIFIER_KINDS.map((kind) => (
              <TextField
                key={kind}
                id={`reg-id-${kind}`}
                label={t(`identifier.${kind}`)}
                hint={t(`identifierHint.${kind}`)}
                mono
                inputMode={INPUT_MODE[kind]}
                value={draft.identifiers[kind]}
                onChange={(e) => setIdentifier(kind, e.target.value)}
                onBlur={() => setTouched((s) => new Set(s).add(kind))}
                warning={
                  (attempted || touched.has(kind)) && check.formatWarnings.includes(kind)
                    ? t(`identifierWarning.${kind}`)
                    : undefined
                }
              />
            ))}
          </div>
        </fieldset>

        <div className="form__actions">
          <button type="submit" className="btn btn--primary" disabled={saving}>
            <UserPlus aria-hidden weight="bold" />
            {saving ? t('register.saving') : t('register.submit')}
          </button>
          <a className="btn btn--quiet" href={href.find}>
            {t('common.cancel')}
          </a>
        </div>
      </form>
    </div>
  );
}
