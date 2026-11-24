/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** "true" switches the dev server to fictional sample patients. Ignored in production builds. */
  readonly VITE_SAMPLE_DATA?: string;
}
