import { Warning, WarningCircle } from '@phosphor-icons/react';
import {
  useId,
  type InputHTMLAttributes,
  type ReactNode,
  type Ref,
  type TextareaHTMLAttributes,
} from 'react';
import { useTranslation } from 'react-i18next';

interface TextFieldProps extends Omit<InputHTMLAttributes<HTMLInputElement>, 'children'> {
  readonly label: ReactNode;
  readonly hint?: ReactNode;
  readonly error?: string;
  /** Shown only when there is no error. Never blocks saving. */
  readonly warning?: string;
  readonly optional?: boolean;
  /** Identifiers only: set in the mono face so characters can be compared one by one. */
  readonly mono?: boolean;
  readonly inputRef?: Ref<HTMLInputElement>;
}

/** Label, then hint, then input, then error or warning, all linked for screen readers. */
export function TextField({
  label,
  hint,
  error,
  warning,
  optional,
  mono,
  inputRef,
  id,
  ...input
}: TextFieldProps) {
  const { t } = useTranslation();
  const autoId = useId();
  const fieldId = id ?? autoId;
  const hintId = hint ? `${fieldId}-hint` : undefined;
  const messageId = error || warning ? `${fieldId}-msg` : undefined;
  return (
    <div className="field" data-state={error ? 'error' : warning ? 'warning' : undefined}>
      <label className="field__label" htmlFor={fieldId}>
        {label}
        {optional && <span className="field__optional"> {t('common.optional')}</span>}
      </label>
      {hint && (
        <p className="field__hint" id={hintId}>
          {hint}
        </p>
      )}
      <input
        id={fieldId}
        ref={inputRef}
        className={mono ? 'input input--mono' : 'input'}
        aria-invalid={error ? true : undefined}
        aria-describedby={[hintId, messageId].filter(Boolean).join(' ') || undefined}
        // Patient data must not be kept by browser autofill or sent to cloud spellcheckers.
        autoComplete="off"
        spellCheck={false}
        {...input}
      />
      <FieldMessage id={messageId} error={error} warning={warning} />
    </div>
  );
}

export function FieldMessage({
  id,
  error,
  warning,
}: {
  id?: string;
  error?: string;
  warning?: string;
}) {
  if (error) {
    return (
      <p className="field__message field__message--error" id={id}>
        <WarningCircle aria-hidden weight="fill" />
        {error}
      </p>
    );
  }
  if (warning) {
    return (
      <p className="field__message field__message--warning" id={id}>
        <Warning aria-hidden weight="fill" />
        {warning}
      </p>
    );
  }
  return null;
}

interface TextAreaFieldProps extends Omit<TextareaHTMLAttributes<HTMLTextAreaElement>, 'children'> {
  readonly label: ReactNode;
  readonly hint?: ReactNode;
  readonly optional?: boolean;
}

export function TextAreaField({ label, hint, optional, id, ...area }: TextAreaFieldProps) {
  const { t } = useTranslation();
  const autoId = useId();
  const fieldId = id ?? autoId;
  const hintId = hint ? `${fieldId}-hint` : undefined;
  return (
    <div className="field">
      <label className="field__label" htmlFor={fieldId}>
        {label}
        {optional && <span className="field__optional"> {t('common.optional')}</span>}
      </label>
      {hint && (
        <p className="field__hint" id={hintId}>
          {hint}
        </p>
      )}
      <textarea
        id={fieldId}
        className="input input--area"
        aria-describedby={hintId}
        autoComplete="off"
        spellCheck={false}
        rows={3}
        {...area}
      />
    </div>
  );
}

interface CheckFieldProps {
  readonly id: string;
  readonly label: ReactNode;
  readonly hint?: ReactNode;
  readonly checked: boolean;
  readonly onChange: (checked: boolean) => void;
  readonly error?: string;
}

/** A single checkbox with its label, hint and error linked. */
export function CheckField({ id, label, hint, checked, onChange, error }: CheckFieldProps) {
  const hintId = hint ? `${id}-hint` : undefined;
  const messageId = error ? `${id}-msg` : undefined;
  return (
    <div className="check" data-state={error ? 'error' : undefined}>
      <input
        id={id}
        type="checkbox"
        checked={checked}
        onChange={(e) => onChange(e.target.checked)}
        aria-invalid={error ? true : undefined}
        aria-describedby={[hintId, messageId].filter(Boolean).join(' ') || undefined}
      />
      <div className="check__text">
        <label htmlFor={id} className="field__label">
          {label}
        </label>
        {hint && (
          <p className="field__hint" id={hintId}>
            {hint}
          </p>
        )}
        <FieldMessage id={messageId} error={error} />
      </div>
    </div>
  );
}
