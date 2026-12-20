// Dev token helper (production: customer OIDC login). Scaffold convenience.
const KEY = 'sahara_portal_token';
export function getToken(): string | undefined {
  if (typeof window === 'undefined') return undefined;
  return window.localStorage.getItem(KEY) ?? undefined;
}
export function setToken(t: string) { if (typeof window !== 'undefined') window.localStorage.setItem(KEY, t); }
