import axios, { AxiosError, InternalAxiosRequestConfig } from 'axios';
import * as SecureStore from 'expo-secure-store';
import { auth } from './firebase';
import { getApiUrl } from '../config/getApiUrl';

export const API_URL = getApiUrl();

// Callbacks for global state listeners
type UnauthorizedCallback = () => void;
type NetworkStateCallback = (isOnline: boolean) => void;

let onUnauthorizedCallback: UnauthorizedCallback | null = null;
let onNetworkStateCallback: NetworkStateCallback | null = null;

export const setOnUnauthorizedCallback = (callback: UnauthorizedCallback | null) => {
  onUnauthorizedCallback = callback;
};

export const setOnNetworkStateCallback = (callback: NetworkStateCallback | null) => {
  onNetworkStateCallback = callback;
};

// 1. Create Axios instance with sensible 15s default timeout
const api = axios.create({
  baseURL: API_URL,
  timeout: 15000, // 15 seconds default timeout
  headers: {
    'Content-Type': 'application/json',
  },
});

// Mutex lock and queue for token refresh to prevent concurrent race conditions
let isRefreshing = false;
let failedQueue: Array<{
  resolve: (token: string) => void;
  reject: (error: any) => void;
}> = [];

const processQueue = (error: any, token: string | null = null) => {
  failedQueue.forEach((prom) => {
    if (error) {
      prom.reject(error);
    } else if (token) {
      prom.resolve(token);
    }
  });
  failedQueue = [];
};

// Request Interceptor: Dynamic host + Auth token + Dynamic timeout per endpoint
api.interceptors.request.use(
  async (config: InternalAxiosRequestConfig) => {
    // Dynamically ensure request always hits current active host network
    config.baseURL = getApiUrl();

    // Adjust timeout for intensive endpoints that legitimately require longer processing
    const url = config.url || '';
    if (url.includes('/ioc/investigate') || url.includes('/ioc') || url.includes('/compliance')) {
      config.timeout = 35000; // 35 seconds for threat scans & compliance evaluations
    } else if (url.includes('/export') || url.includes('/reports')) {
      config.timeout = 25000; // 25 seconds for reports / heavy queries
    } else if (!config.timeout) {
      config.timeout = 15000;
    }

    try {
      // 1. Only use backend-issued SentinelAI JWT access tokens
      const nativeToken = await SecureStore.getItemAsync('nativeAccessToken');
      if (nativeToken) {
        config.headers.Authorization = `Bearer ${nativeToken}`;
      }
    } catch (error) {
      console.error('Error attaching token to request:', error);
    }
    return config;
  },
  (error) => Promise.reject(error)
);

// Response Interceptor: 401 Session Expiry Refresh, Timeout & Network Error formatting
api.interceptors.response.use(
  (response) => {
    // Report successful connection to network listener
    if (onNetworkStateCallback) {
      onNetworkStateCallback(true);
    }
    return response;
  },
  async (error: AxiosError<any>) => {
    const originalRequest = error.config as InternalAxiosRequestConfig & { _retry?: boolean };

    // Format timeout errors clearly
    if (error.code === 'ECONNABORTED' || error.message?.toLowerCase().includes('timeout')) {
      error.message = 'The server took too long to respond (request timeout). Please check your connection and tap Retry.';
    } else if (!error.response && (error.code === 'ERR_NETWORK' || error.message?.toLowerCase().includes('network error'))) {
      if (onNetworkStateCallback) {
        onNetworkStateCallback(false);
      }
      error.message = 'Unable to connect to SentinelAI security server. Please verify your network connection.';
    }

    // Never treat HTTP 403 Forbidden as session expiry (403 is access control / RBAC)
    if (error.response?.status === 403) {
      return Promise.reject(error);
    }

    // Handle HTTP 401 Unauthorized centrally
    if (error.response?.status === 401 && originalRequest) {
      const requestUrl = originalRequest.url || '';

      // Avoid interceptor loops if refresh token or login endpoints failed with 401
      if (
        requestUrl.includes('/auth/refresh-token') ||
        requestUrl.includes('/auth/login') ||
        requestUrl.includes('/auth/employee/login') ||
        requestUrl.includes('/auth/solver/login') ||
        requestUrl.includes('/auth/firebase') ||
        requestUrl.includes('/auth/logout')
      ) {
        await SecureStore.deleteItemAsync('nativeAccessToken').catch(() => {});
        await SecureStore.deleteItemAsync('nativeRefreshToken').catch(() => {});
        if (onUnauthorizedCallback) {
          onUnauthorizedCallback();
        }
        return Promise.reject(error);
      }

      // If already retried, give up and sign out
      if (originalRequest._retry) {
        await SecureStore.deleteItemAsync('nativeAccessToken').catch(() => {});
        await SecureStore.deleteItemAsync('nativeRefreshToken').catch(() => {});
        if (onUnauthorizedCallback) {
          onUnauthorizedCallback();
        }
        return Promise.reject(error);
      }

      // If refresh is already in progress, queue this request
      if (isRefreshing) {
        return new Promise<any>((resolve, reject) => {
          failedQueue.push({
            resolve: (token: string) => {
              originalRequest.headers.Authorization = `Bearer ${token}`;
              resolve(api(originalRequest));
            },
            reject: (err: any) => {
              reject(err);
            },
          });
        });
      }

      originalRequest._retry = true;
      isRefreshing = true;

      try {
        const storedRefreshToken = await SecureStore.getItemAsync('nativeRefreshToken');

        if (!storedRefreshToken) {
          // No refresh token available - session expired
          isRefreshing = false;
          await SecureStore.deleteItemAsync('nativeAccessToken').catch(() => {});
          if (onUnauthorizedCallback) {
            onUnauthorizedCallback();
          }
          error.message = 'Your session has expired. Please sign in again.';
          return Promise.reject(error);
        }

        // Call the refresh endpoint using raw axios to avoid interceptor recursion
        const refreshResponse = await axios.post(
          `${getApiUrl()}/auth/refresh-token`,
          { refreshToken: storedRefreshToken },
          {
            timeout: 10000,
            headers: { 'Content-Type': 'application/json' },
          }
        );

        const newAccessToken =
          refreshResponse.data?.data?.accessToken || refreshResponse.data?.accessToken;

        if (newAccessToken) {
          await SecureStore.setItemAsync('nativeAccessToken', newAccessToken);

          // Update default authorization for future requests
          api.defaults.headers.common['Authorization'] = `Bearer ${newAccessToken}`;
          originalRequest.headers.Authorization = `Bearer ${newAccessToken}`;

          processQueue(null, newAccessToken);
          isRefreshing = false;

          // Retry the original request
          return api(originalRequest);
        } else {
          throw new Error('Refresh response did not contain an access token');
        }
      } catch (refreshErr) {
        processQueue(refreshErr, null);
        isRefreshing = false;

        // Clear invalid tokens from SecureStore
        await SecureStore.deleteItemAsync('nativeAccessToken').catch(() => {});
        await SecureStore.deleteItemAsync('nativeRefreshToken').catch(() => {});

        // Safely notify AuthContext to sign out and redirect to Login
        if (onUnauthorizedCallback) {
          onUnauthorizedCallback();
        }

        error.message = 'Your security session has expired. Please sign in again.';
        return Promise.reject(error);
      }
    }

    return Promise.reject(error);
  }
);

export default api;
