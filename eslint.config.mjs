// @ts-check
import tseslint from 'typescript-eslint';

export default tseslint.config(
  {
    ignores: ['**/dist/**', '**/coverage/**', '**/node_modules/**', '**/target/**', 'research/**'],
  },
  ...tseslint.configs.recommended,
  {
    rules: {
      // PHI must never reach the browser console.
      'no-console': 'error',
      '@typescript-eslint/no-unused-vars': ['error', { argsIgnorePattern: '^_' }],
    },
  },
  {
    files: ['tools/**', '**/*.config.*'],
    rules: { 'no-console': 'off' },
  },
);
