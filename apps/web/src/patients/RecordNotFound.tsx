import { useTranslation } from 'react-i18next';
import { href } from '../app/router';
import { Notice } from '../ui/Notice';

export function RecordLoading() {
  const { t } = useTranslation();
  return (
    <p className="page__intro" role="status">
      {t('patient.loading')}
    </p>
  );
}

export function RecordNotFound() {
  const { t } = useTranslation();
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
