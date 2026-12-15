import { apiClient } from '@/lib/apiClient';
import { AuthCredentials, AuthResponse, AuthUser, MfaVerification } from '@/types/auth.types';
import { User } from '@/types/common.types';

interface ApiEnvelope<T> {
  data: T;
  message?: string;
  success: boolean;
}

/**
 * Real authentication service - every method calls the Spring Boot backend
 * (`/api/v1/auth/**`, see the SentinelAI backend's `AuthController`) via the
 * shared `apiClient` axios instance and unwraps the `ApiResponse<T>`
 * envelope. No mock users, no fake tokens, no artificial delays.
 */
/**
 * Kept ONLY so other modules not yet migrated off mock data
 * (currently: `incident.service.ts`) keep compiling - this scope only
 * touches Authentication, per instructions. Not used anywhere in the real
 * auth logic below; safe to delete once every module has its own real
 * backend integration.
 *
 * Typed as the full `User` (common.types.ts), not `AuthUser` - that's what
 * `incident.service.ts` needs for its mock `assignee`/`reporter` fields.
 */
export const mockUser: User = {
  id: 'usr-001',
  name: 'Alex Chen',
  email: 'alex.chen@sentinelai.com',
  role: 'security_analyst',
  avatar: undefined,
  department: 'Security Operations',
  lastLogin: new Date().toISOString(),
  status: 'active',
  mfaEnabled: false,
  createdAt: new Date().toISOString(),
  updatedAt: new Date().toISOString(),
};

export const authService = {
  async login(credentials: AuthCredentials): Promise<AuthResponse> {
    const response = await apiClient.post<ApiEnvelope<AuthResponse>>('/api/v1/auth/login', credentials);
    return response.data.data;
  },

  async loginWithFirebase(idToken: string): Promise<AuthResponse> {
    const response = await apiClient.post<ApiEnvelope<AuthResponse>>('/api/v1/auth/firebase', { idToken });
    return response.data.data;
  },

  async logout(refreshToken: string): Promise<void> {
    await apiClient.post('/api/v1/auth/logout', { refreshToken });
  },

  /**
   * @param method Defaults to 'totp' - the current UI only collects a
   * 6-digit code with no method selector, matching the authenticator-app
   * copy already shown on MfaPage.
   */
  async verifyMfa(mfaToken: string, code: string, method: MfaVerification['method'] = 'totp'): Promise<AuthResponse> {
    const response = await apiClient.post<ApiEnvelope<AuthResponse>>('/api/v1/auth/mfa/verify', {
      mfaToken,
      code,
      method,
    });
    return response.data.data;
  },

  async forgotPassword(email: string): Promise<{ message: string }> {
    const response = await apiClient.post<ApiEnvelope<{ message: string }>>('/api/v1/auth/forgot-password', { email });
    return response.data.data;
  },

  async resetPassword(token: string, password: string, confirmPassword: string): Promise<{ message: string }> {
    const response = await apiClient.post<ApiEnvelope<{ message: string }>>('/api/v1/auth/reset-password', {
      token,
      password,
      confirmPassword,
    });
    return response.data.data;
  },

  async refreshToken(refreshToken: string): Promise<{ accessToken: string; expiresAt: string }> {
    const response = await apiClient.post<ApiEnvelope<{ accessToken: string; expiresAt: string }>>(
      '/api/v1/auth/refresh-token',
      { refreshToken }
    );
    return response.data.data;
  },

  async getCurrentUser(): Promise<AuthUser> {
    const response = await apiClient.get<ApiEnvelope<AuthUser>>('/api/v1/auth/me');
    return response.data.data;
  },

  async updateProfile(payload: { name: string }): Promise<AuthUser> {
    const response = await apiClient.put<ApiEnvelope<AuthUser>>('/api/v1/auth/me', payload);
    return response.data.data;
  },
};
