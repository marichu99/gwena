/**
 * Calls to GWENA's own API (never AfyaLink directly). Same-origin session cookie; CSRF by copying the
 * XSRF-TOKEN cookie into the X-XSRF-TOKEN header. Error bodies carry a code only.
 */

export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
  ) {
    super(`API ${status} ${code}`);
  }
}

/** Fired when the API says the session has ended, so the app can return to sign-in. */
export const SIGNED_OUT_EVENT = 'gwena:signed-out';

const readCookie = (name: string): string | undefined => {
  if (typeof document === 'undefined') return undefined;
  for (const part of document.cookie.split(';')) {
    const [k, ...v] = part.trim().split('=');
    if (k === name) return decodeURIComponent(v.join('='));
  }
  return undefined;
};

export async function api<T>(
  method: 'GET' | 'POST' | 'DELETE',
  path: string,
  body?: unknown,
): Promise<T> {
  const headers: Record<string, string> = { Accept: 'application/json' };
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (method !== 'GET') {
    const token = readCookie('XSRF-TOKEN');
    if (token) headers['X-XSRF-TOKEN'] = token;
  }
  const res = await fetch(path, {
    method,
    headers,
    credentials: 'same-origin',
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  if (res.status === 204) return undefined as T;
  const data: unknown = await res.json().catch(() => undefined);
  if (!res.ok) {
    const code =
      data && typeof data === 'object' && 'error' in data && typeof data.error === 'string'
        ? data.error
        : 'ERROR';
    if (res.status === 401 && path !== '/api/session' && typeof window !== 'undefined') {
      window.dispatchEvent(new Event(SIGNED_OUT_EVENT));
    }
    throw new ApiError(res.status, code);
  }
  return data as T;
}

/** The error code to show for a failed call: one of the API's codes, or NETWORK when GWENA itself is unreachable. */
export const errorCode = (e: unknown): string => (e instanceof ApiError ? e.code : 'NETWORK');
