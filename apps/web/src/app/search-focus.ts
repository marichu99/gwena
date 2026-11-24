import { useEffect, type RefObject } from 'react';

// The "/" shortcut can fire on any screen. It records the request here and the search screen
// picks it up when it mounts, or straight away if it is already showing.
let pending = false;
const events = new EventTarget();

export function requestSearchFocus(): void {
  pending = true;
  events.dispatchEvent(new Event('request'));
}

export function useSearchFocusTarget(ref: RefObject<HTMLInputElement | null>): void {
  useEffect(() => {
    const take = () => {
      if (pending && ref.current) {
        pending = false;
        ref.current.focus();
        ref.current.select();
      }
    };
    take();
    events.addEventListener('request', take);
    return () => events.removeEventListener('request', take);
  });
}

/** True when a key press is going into a text field, so shortcuts must not steal it. */
export function isTyping(target: EventTarget | null): boolean {
  if (!(target instanceof HTMLElement)) return false;
  return target.isContentEditable || ['INPUT', 'TEXTAREA', 'SELECT'].includes(target.tagName);
}
