import axios, { AxiosError, InternalAxiosRequestConfig } from 'axios';
import { tokenStorage } from './tokenStorage';

/**
 * Single reusable Axios instance for the whole app. The backend URL is
 * never hardcoded in components - it comes from VITE_API_URL (see .env /
 * .env.example), read once here.
 */
export const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_URL,
  headers: { 'Content-Type': 'application/json' },
});

interface RetryableRequestConfig extends InternalAxiosRequestConfig {
  _retry?: boolean;
}

// --- Request interceptor: attach the JWT access token, if present ---
apiClient.interceptors.request.use((config) => {
  const accessToken = tokenStorage.getAccessToken();
  if (accessToken) {
    config.headers.set('Authorization', `Bearer ${accessToken}`);
  }
  return config;
});

/**
 * Only one refresh call is ever in flight at a time - if several requests
 * 401 simultaneously (e.g. a page firing multiple queries right as the
 * token expires), they all await the same promise instead of each
 * triggering their own refresh call.
 */
let refreshInFlight: Promise<string> | null = null;

async function refreshAccessToken(): Promise<string> {
  const refreshToken = tokenStorage.getRefreshToken();
  if (!refreshToken) {
    throw new Error('No refresh token available');
  }

  // Uses the raw axios instance (not apiClient) so this call is never
  // itself intercepted/retried - that would recurse.
  const response = await axios.post(`${import.meta.env.VITE_API_URL}/api/v1/auth/refresh-token`, { refreshToken });
  const { accessToken, expiresAt } = response.data.data as { accessToken: string; expiresAt: string };

  tokenStorage.updateAccessToken(accessToken, expiresAt);
  return accessToken;
}

function clearSessionAndRedirectToLogin(): void {
  tokenStorage.clear();
  if (window.location.pathname !== '/login') {
    window.location.href = '/login';
  }
}

const AUTH_ENDPOINTS_WITHOUT_RETRY = ['/api/v1/auth/login', '/api/v1/auth/refresh-token', '/api/v1/auth/mfa/verify'];

// --- Response interceptor: silent-refresh on 401, redirect on 403 ---
apiClient.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const originalRequest = error.config as RetryableRequestConfig | undefined;

    // Network error / no response at all (backend unreachable, CORS, timeout, etc.)
    if (!error.response || !originalRequest) {
      return Promise.reject(error);
    }

    const status = error.response.status;
    const isAuthEndpoint = AUTH_ENDPOINTS_WITHOUT_RETRY.some((path) => originalRequest.url?.includes(path));

    if (status === 401 && !isAuthEndpoint && !originalRequest._retry) {
      originalRequest._retry = true;
      try {
        if (!refreshInFlight) {
          refreshInFlight = refreshAccessToken().finally(() => {
            refreshInFlight = null;
          });
        }
        const newAccessToken = await refreshInFlight;
        originalRequest.headers.set('Authorization', `Bearer ${newAccessToken}`);
        return apiClient(originalRequest);
      } catch (refreshError) {
        clearSessionAndRedirectToLogin();
        return Promise.reject(refreshError);
      }
    }

    // 401 on login/mfa/refresh itself means invalid credentials/code/token -
    // let the calling page show that error, don't redirect.
    if (status === 401 && isAuthEndpoint) {
      return Promise.reject(error);
    }

    if (status === 403) {
      window.location.href = '/403';
      return Promise.reject(error);
    }

    return Promise.reject(error);
  }
);

/** Extracts a human-readable message from a failed apiClient call, for display in forms. */
export function extractErrorMessage(error: unknown, fallback: string): string {
  if (axios.isAxiosError(error)) {
    if (!error.response) {
      return 'Unable to reach the server. Please check your connection and try again.';
    }
    const data = error.response.data as { message?: string } | undefined;
    if (data?.message) {
      return data.message;
    }
  }
  return fallback;
}
