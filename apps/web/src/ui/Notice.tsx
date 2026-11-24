import { CheckCircle, Info, Plugs, WarningCircle } from '@phosphor-icons/react';
import { forwardRef, type ReactNode } from 'react';

type Tone = 'info' | 'attention' | 'problem' | 'success';

const ICONS = {
  info: Info,
  attention: Plugs,
  problem: WarningCircle,
  success: CheckCircle,
} as const;

interface NoticeProps {
  readonly tone: Tone;
  readonly title: ReactNode;
  readonly children?: ReactNode;
  readonly action?: ReactNode;
}

/** A block message for a whole screen or section state: not connected, nothing found, failed. */
export const Notice = forwardRef<HTMLDivElement, NoticeProps>(function Notice(
  { tone, title, children, action },
  ref,
) {
  const Icon = ICONS[tone];
  return (
    <div ref={ref} className={`notice notice--${tone}`} tabIndex={-1}>
      <Icon className="notice__icon" aria-hidden weight="bold" />
      <div className="notice__body">
        <p className="notice__title">{title}</p>
        {children && <p className="notice__text">{children}</p>}
        {action && <div className="notice__action">{action}</div>}
      </div>
    </div>
  );
});
