import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react';
import { api, ApiError, SIGNED_OUT_EVENT } from '../api/client';

export interface Me {
  readonly username: string;
  readonly roles: readonly string[];
  readonly facility: { readonly registryCode: string; readonly displayName: string } | null;
}

export type Session =
  | { readonly state: 'loading' }
  | { readonly state: 'signedOut'; readonly expired?: boolean }
  | { readonly state: 'signedIn'; readonly me: Me }
  /** Sample data: no server, no sign-in. */
  | { readonly state: 'sample' };

export type SignInResult = 'ok' | 'invalid' | 'error';

interface SessionValue {
  readonly session: Session;
  signIn(username: string, password: string): Promise<SignInResult>;
  signOut(): Promise<void>;
}

const SessionContext = createContext<SessionValue | null>(null);

export function SessionProvider({ sample, children }: { sample: boolean; children: ReactNode }) {
  const [session, setSession] = useState<Session>(
    sample ? { state: 'sample' } : { state: 'loading' },
  );

  useEffect(() => {
    if (sample) return;
    let live = true;
    api<Me>('GET', '/api/session').then(
      (me) => live && setSession({ state: 'signedIn', me }),
      () => live && setSession({ state: 'signedOut' }),
    );
    // Any API call that finds the session gone returns the app to sign-in, dropping on-screen data.
    const onSignedOut = () => setSession({ state: 'signedOut', expired: true });
    window.addEventListener(SIGNED_OUT_EVENT, onSignedOut);
    return () => {
      live = false;
      window.removeEventListener(SIGNED_OUT_EVENT, onSignedOut);
    };
  }, [sample]);

  const signIn = useCallback(async (username: string, password: string): Promise<SignInResult> => {
    try {
      const me = await api<Me>('POST', '/api/session', { username, password });
      setSession({ state: 'signedIn', me });
      return 'ok';
    } catch (e) {
      return e instanceof ApiError && e.status === 401 ? 'invalid' : 'error';
    }
  }, []);

  const signOut = useCallback(async () => {
    try {
      await api('DELETE', '/api/session');
    } finally {
      setSession({ state: 'signedOut' });
    }
  }, []);

  const value = useMemo(() => ({ session, signIn, signOut }), [session, signIn, signOut]);
  return <SessionContext.Provider value={value}>{children}</SessionContext.Provider>;
}

export function useSession(): SessionValue {
  const ctx = useContext(SessionContext);
  if (!ctx) throw new Error('useSession outside SessionProvider');
  return ctx;
}
