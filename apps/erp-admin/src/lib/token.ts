// Dev token helper. In production the token comes from the OIDC login flow
// (Blueprint §9); for local development you can paste a JWT once and it is kept
// in localStorage. This is a scaffold convenience, not the production auth.
const KEY = 'sahara_erp_token';

export function getToken(): string | undefined {
  if (typeof window === 'undefined') return undefined;
  return window.localStorage.getItem(KEY) ?? undefined;
}

export function setToken(token: string) {
  if (typeof window !== 'undefined') window.localStorage.setItem(KEY, token);
}

export function clearToken() {
  if (typeof window !== 'undefined') window.localStorage.removeItem(KEY);
}
