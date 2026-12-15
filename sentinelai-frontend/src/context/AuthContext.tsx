import React, { createContext, useContext, useState, useEffect, useCallback } from 'react';
import { AuthState } from '@/types/auth.types';
import { authService } from '@/services/auth.service';
import { tokenStorage } from '@/lib/tokenStorage';
import { queryClient } from '@/lib/queryClient';

import { MultiFactorResolver } from 'firebase/auth';

interface AuthContextType extends AuthState {
  loginWithFirebase: (idToken: string) => Promise<{ requiresMfa: boolean; mfaToken?: string }>;
  loginNative: (credentials: import('@/types/auth.types').AuthCredentials) => Promise<{ requiresMfa: boolean; mfaToken?: string }>;
  logout: () => Promise<void>;
  updateCurrentUser: (user: import('@/types/auth.types').AuthUser) => void;
  setMfaResolver: (resolver: MultiFactorResolver | null) => void;
  mfaResolver: MultiFactorResolver | null;
}

const AuthContext = createContext<AuthContextType | null>(null);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [state, setState] = useState<AuthState>({
    user: null,
    isAuthenticated: false,
    isLoading: true,
    requiresMfa: false,
  });
  const [mfaResolver, setMfaResolver] = useState<MultiFactorResolver | null>(null);

  // Restore session on mount so refreshing the browser keeps the user
  // signed in for as long as the session (refresh token) is still valid -
  // not just the short-lived access token.
  useEffect(() => {
    async function restoreSession() {
      const session = tokenStorage.get();
      if (!session) {
        setState((prev) => ({ ...prev, isLoading: false }));
        return;
      }

      if (!tokenStorage.isExpired(session.expiresAt)) {
        setState({ user: session.user, isAuthenticated: true, isLoading: false, requiresMfa: false });
        return;
      }

      // Access token expired, but the refresh token might still be valid.
      try {
        const { accessToken, expiresAt } = await authService.refreshToken(session.refreshToken);
        tokenStorage.updateAccessToken(accessToken, expiresAt);
        setState({ user: session.user, isAuthenticated: true, isLoading: false, requiresMfa: false });
      } catch {
        tokenStorage.clear();
        setState({ user: null, isAuthenticated: false, isLoading: false, requiresMfa: false });
      }
    }

    void restoreSession();
  }, []);


  const loginNative = useCallback(async (credentials: import('@/types/auth.types').AuthCredentials) => {
    const response = await authService.login(credentials);
    
    if (response.requiresMfa && response.mfaToken) {
      setState((prev) => ({ ...prev, requiresMfa: true, mfaToken: response.mfaToken }));
      return { requiresMfa: true, mfaToken: response.mfaToken };
    }

    tokenStorage.set({
      user: response.user,
      accessToken: response.accessToken,
      refreshToken: response.refreshToken,
      expiresAt: response.expiresAt,
    });
    setState({ user: response.user, isAuthenticated: true, isLoading: false, requiresMfa: false });
    return { requiresMfa: false };
  }, []);

  const loginWithFirebase = useCallback(async (idToken: string) => {
    const response = await authService.loginWithFirebase(idToken);

    if (response.requiresMfa && response.mfaToken) {
      setState((prev) => ({ ...prev, requiresMfa: true, mfaToken: response.mfaToken }));
      return { requiresMfa: true, mfaToken: response.mfaToken };
    }

    tokenStorage.set({
      user: response.user,
      accessToken: response.accessToken,
      refreshToken: response.refreshToken,
      expiresAt: response.expiresAt,
    });
    setState({ user: response.user, isAuthenticated: true, isLoading: false, requiresMfa: false });
    return { requiresMfa: false };
  }, []);


  const logout = useCallback(async () => {
    const refreshToken = tokenStorage.getRefreshToken();

    if (refreshToken) {
      // Best-effort: revoke the refresh token server-side, but a network
      // failure must never prevent the user from logging out locally.
      try {
        await authService.logout(refreshToken);
      } catch {
        // ignored - local session is cleared regardless
      }
    }

    tokenStorage.clear();
    queryClient.clear(); // drop every cached query result/response for the previous session
    setState({ user: null, isAuthenticated: false, isLoading: false, requiresMfa: false });
    window.location.href = '/login';
  }, []);

  const updateCurrentUser = useCallback((updatedUser: import('@/types/auth.types').AuthUser) => {
    const session = tokenStorage.get();
    if (session) {
      tokenStorage.set({
        ...session,
        user: updatedUser,
      });
    }
    setState((prev) => ({ ...prev, user: updatedUser }));
  }, []);

  return (
    <AuthContext.Provider value={{ ...state, loginWithFirebase, loginNative, logout, updateCurrentUser, mfaResolver, setMfaResolver }}>
      {children}
    </AuthContext.Provider>
  );
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) throw new Error('useAuth must be used within AuthProvider');
  return context;
}
