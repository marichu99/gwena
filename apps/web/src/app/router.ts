import { useSyncExternalStore } from 'react';

export type Route =
  | { readonly name: 'find' }
  | { readonly name: 'register' }
  | { readonly name: 'patient'; readonly id: string }
  | { readonly name: 'startVisit'; readonly id: string }
  | { readonly name: 'emergency' }
  | { readonly name: 'notFound' };

/** Hash routes. Patient routes use the opaque local id only, never an identifier. */
export function parseRoute(hash: string): Route {
  const path = hash.replace(/^#/, '') || '/';
  if (path === '/' || path === '/patients') return { name: 'find' };
  if (path === '/patients/new') return { name: 'register' };
  if (path === '/emergency') return { name: 'emergency' };
  const m = /^\/patients\/([A-Za-z0-9_-]{1,64})(\/visit)?$/.exec(path);
  if (m?.[1]) return m[2] ? { name: 'startVisit', id: m[1] } : { name: 'patient', id: m[1] };
  return { name: 'notFound' };
}

export const href = {
  find: '#/patients',
  register: '#/patients/new',
  patient: (id: string) => `#/patients/${id}`,
  startVisit: (id: string) => `#/patients/${id}/visit`,
  emergency: '#/emergency',
} as const;

const subscribe = (onChange: () => void) => {
  window.addEventListener('hashchange', onChange);
  return () => window.removeEventListener('hashchange', onChange);
};

export function useRoute(): Route {
  const hash = useSyncExternalStore(subscribe, () => window.location.hash);
  return parseRoute(hash);
}

export function navigate(to: string): void {
  window.location.hash = to;
}
