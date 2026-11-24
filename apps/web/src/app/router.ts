import { useSyncExternalStore } from 'react';

export type Route =
  | { readonly name: 'find' }
  | { readonly name: 'register' }
  | { readonly name: 'patient'; readonly id: string }
  | { readonly name: 'notFound' };

/** Hash routes. Patient routes use the opaque local id only, never an identifier. */
export function parseRoute(hash: string): Route {
  const path = hash.replace(/^#/, '') || '/';
  if (path === '/' || path === '/patients') return { name: 'find' };
  if (path === '/patients/new') return { name: 'register' };
  const m = /^\/patients\/([A-Za-z0-9_-]{1,64})$/.exec(path);
  if (m?.[1]) return { name: 'patient', id: m[1] };
  return { name: 'notFound' };
}

export const href = {
  find: '#/patients',
  register: '#/patients/new',
  patient: (id: string) => `#/patients/${id}`,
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
