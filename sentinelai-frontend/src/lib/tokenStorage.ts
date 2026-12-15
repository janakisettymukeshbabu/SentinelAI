import { AuthUser } from '@/types/auth.types';

const STORAGE_KEY = 'sentinelai_auth';

export interface StoredSession {
  user: AuthUser;
  accessToken: string;
  refreshToken: string;
  expiresAt: string;
}

export const tokenStorage = {
  get(): StoredSession | null {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return null;
    try {
      return JSON.parse(raw) as StoredSession;
    } catch {
      localStorage.removeItem(STORAGE_KEY);
      return null;
    }
  },

  set(session: StoredSession): void {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(session));
  },

  /** Updates only the access token/expiry (used after a silent refresh), keeping the same user/refreshToken. */
  updateAccessToken(accessToken: string, expiresAt: string): void {
    const current = tokenStorage.get();
    if (!current) return;
    tokenStorage.set({ ...current, accessToken, expiresAt });
  },

  clear(): void {
    localStorage.removeItem(STORAGE_KEY);
  },

  getAccessToken(): string | null {
    return tokenStorage.get()?.accessToken ?? null;
  },

  getRefreshToken(): string | null {
    return tokenStorage.get()?.refreshToken ?? null;
  },

  isExpired(expiresAt: string): boolean {
    const parsed = new Date(expiresAt).getTime();
    if (Number.isNaN(parsed)) return true;
    return parsed <= Date.now();
  },
};
