import Constants from 'expo-constants';

const PRIVATE_OR_LOCAL_HOST_REGEX =
  /^(localhost|127\.0\.0\.1|10\.\d+\.\d+\.\d+|192\.168\.\d+\.\d+|172\.(1[6-9]|2\d|3[0-1])\.\d+\.\d+)$/i;

function isPlaceholderOrLocalUrl(rawUrl: string): boolean {
  try {
    const parsed = new URL(rawUrl);
    const host = parsed.hostname.toLowerCase();
    return PRIVATE_OR_LOCAL_HOST_REGEX.test(host) || host.endsWith('yourdomain.com');
  } catch {
    return true;
  }
}

function normalizeApiUrl(rawUrl: string): string {
  const cleanUrl = rawUrl.endsWith('/') ? rawUrl.slice(0, -1) : rawUrl;
  return cleanUrl.endsWith('/api/v1') ? cleanUrl : `${cleanUrl}/api/v1`;
}

/**
 * Dynamically resolves the Spring Boot backend API URL.
 *
 * Automatically detects the host machine's active IP address from the Expo Metro
 * bundler connection (`Constants.expoConfig.hostUri`) in development.
 *
 * In production builds, requires explicitly configured `EXPO_PUBLIC_API_URL`
 * pointing to a real non-local backend host and refuses to silently fall back
 * to localhost, private LAN addresses, or placeholder domains.
 */
export const getApiUrl = (): string => {
  const envUrl = process.env.EXPO_PUBLIC_API_URL?.trim();
  const isProduction = typeof __DEV__ !== 'undefined' ? !__DEV__ : process.env.NODE_ENV === 'production';

  // 1. In production builds, strictly require a non-local, non-placeholder EXPO_PUBLIC_API_URL
  if (isProduction) {
    if (!envUrl || isPlaceholderOrLocalUrl(envUrl)) {
      throw new Error(
        '[SentinelAI] Production configuration error: EXPO_PUBLIC_API_URL must be configured with your actual deployed backend URL (cannot be empty, localhost, private LAN IP, or a placeholder domain).'
      );
    }
    return normalizeApiUrl(envUrl);
  }

  // 2. In development, use explicit non-local EXPO_PUBLIC_API_URL if provided
  if (envUrl && !isPlaceholderOrLocalUrl(envUrl)) {
    return normalizeApiUrl(envUrl);
  }

  // 3. Automatically discover the laptop's current IP from the active Metro connection
  const hostUri = Constants.expoConfig?.hostUri;
  if (hostUri) {
    const hostIp = hostUri.split(':')[0];
    if (hostIp && hostIp !== 'localhost' && hostIp !== '127.0.0.1') {
      return `http://${hostIp}:8080/api/v1`;
    }
  }

  // 4. Fallback in development for local emulator / web browser development
  return 'http://localhost:8080/api/v1';
};
