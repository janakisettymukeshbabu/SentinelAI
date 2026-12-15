import React, { createContext, useContext, useEffect, useState, useRef, useCallback } from 'react';
import { User, signOut as firebaseSignOut, MultiFactorResolver } from 'firebase/auth';
import { auth } from '../lib/firebase';
import * as SecureStore from 'expo-secure-store';
import * as Device from 'expo-device';
import * as Notifications from 'expo-notifications';
import Constants from 'expo-constants';
import { Platform } from 'react-native';
import api, { setOnUnauthorizedCallback } from '../lib/api';

export type AuthType = 'firebase' | 'native' | null;

interface ApplicationUser {
  id: string;
  email: string;
  name?: string;
  role: string;
  avatar?: string;
}

interface AuthContextType {
  user: User | ApplicationUser | null;
  authType: AuthType;
  role: string | null;
  loading: boolean;
  signOut: () => Promise<void>;
  mfaResolver: MultiFactorResolver | null;
  setMfaResolver: (resolver: MultiFactorResolver | null) => void;
  nativeLogin: (data: any) => void;
  updateUser: (data: Partial<ApplicationUser>) => void;
  pushPermissionDenied: boolean;
  requestPushPermissions: () => Promise<boolean>;
}

const AuthContext = createContext<AuthContextType>({
  user: null,
  authType: null,
  role: null,
  loading: true,
  signOut: async () => {},
  mfaResolver: null,
  setMfaResolver: () => {},
  nativeLogin: () => {},
  updateUser: () => {},
  pushPermissionDenied: false,
  requestPushPermissions: async () => false,
});

export const AuthProvider = ({ children }: { children: React.ReactNode }) => {
  const [user, setUser] = useState<User | ApplicationUser | null>(null);
  const [authType, setAuthType] = useState<AuthType>(null);
  const [role, setRole] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [mfaResolver, setMfaResolver] = useState<MultiFactorResolver | null>(null);
  const [pushPermissionDenied, setPushPermissionDenied] = useState<boolean>(false);
  const pushTokenRegistered = useRef<boolean>(false);

  useEffect(() => {
    let isMounted = true;

    const initializeAuth = async () => {
      try {
        const nativeToken = await SecureStore.getItemAsync('nativeAccessToken');
        const refreshToken = await SecureStore.getItemAsync('nativeRefreshToken');

        if (nativeToken || refreshToken) {
          try {
            const meResponse = await api.get('/auth/me');
            const backendUser = meResponse.data?.data;
            const normalizedRole = backendUser?.role?.toLowerCase();
            if (isMounted && backendUser && (normalizedRole === 'employee' || normalizedRole === 'issue_solver')) {
              setAuthType('native');
              setUser(backendUser);
              setRole(backendUser.role);
              setLoading(false);
              return;
            }
          } catch (e) {
            console.error('Failed to restore backend session', e);
          }

          await SecureStore.deleteItemAsync('nativeAccessToken').catch(() => {});
          await SecureStore.deleteItemAsync('nativeRefreshToken').catch(() => {});
        }
      } catch (e) {
        console.error('Error reading secure session tokens', e);
      }

      // Never admit unverified Firebase client sessions into the app without backend JWT exchange
      await firebaseSignOut(auth).catch(() => {});
      if (isMounted) {
        setUser(null);
        setAuthType(null);
        setRole(null);
        setLoading(false);
      }
    };

    initializeAuth();
    return () => {
      isMounted = false;
    };
  }, []);

  useEffect(() => {
    // Only register push token if user is authenticated and we haven't done it yet for this session
    if (user && !pushTokenRegistered.current) {
      registerForPushNotificationsAsync().then(token => {
        if (token) {
          registerTokenWithBackend(token);
        }
      });
    }
  }, [user]);

  const registerForPushNotificationsAsync = async () => {
    let token;
    console.log('[PUSH NOTIFICATION] Starting token registration flow...');

    if (Platform.OS === 'android') {
      console.log('[PUSH NOTIFICATION] Setting up Android notification channel...');
      await Notifications.setNotificationChannelAsync('default', {
        name: 'default',
        importance: Notifications.AndroidImportance.MAX,
        vibrationPattern: [0, 250, 250, 250],
        lightColor: '#10b981',
      });
    }

    if (Device.isDevice) {
      console.log('[PUSH NOTIFICATION] Running on physical device, checking permissions...');
      const { status: existingStatus } = await Notifications.getPermissionsAsync();
      console.log(`[PUSH NOTIFICATION] Existing permission status: ${existingStatus}`);
      let finalStatus = existingStatus;
      
      if (existingStatus !== 'granted') {
        console.log('[PUSH NOTIFICATION] Requesting notification permissions...');
        const { status } = await Notifications.requestPermissionsAsync();
        finalStatus = status;
        console.log(`[PUSH NOTIFICATION] New permission status: ${finalStatus}`);
      }
      
      if (finalStatus !== 'granted') {
        console.warn('[PUSH NOTIFICATION] PERMISSION_DENIED: User has not granted notification permission.');
        setPushPermissionDenied(true);
        return null;
      }

      setPushPermissionDenied(false);

      try {
        const projectId =
          Constants?.expoConfig?.extra?.eas?.projectId ?? 
          Constants?.easConfig?.projectId ??
          'ffc0f0cf-7cbf-4c9a-a590-85f6b61f0f0b';
        
        console.log(`[PUSH NOTIFICATION] Using EAS Project ID: ${projectId}`);
        
        const pushTokenData = await Notifications.getExpoPushTokenAsync({
          projectId,
        });
        
        token = pushTokenData.data;
        console.log('[PUSH NOTIFICATION] TOKEN_GENERATED_SUCCESSFULLY');
      } catch (e) {
        console.error('[PUSH NOTIFICATION] TOKEN_GENERATION_FAILED', e);
      }
    } else {
      console.warn('[PUSH NOTIFICATION] Must use physical device for Push Notifications. Simulators will not generate a push token.');
    }

    return token;
  };

  const registerTokenWithBackend = async (token: string) => {
    try {
      console.log('[PUSH NOTIFICATION] Sending token to backend API: /notifications/device-token');
      const response = await api.post('/notifications/device-token', {
        token: token,
      });
      console.log(`[PUSH NOTIFICATION] TOKEN_REGISTERED successfully. Backend responded with status: ${response.status}`);
      pushTokenRegistered.current = true;
    } catch (error: any) {
      console.error('[PUSH NOTIFICATION] API_REQUEST_FAILED. Could not register device token with backend.', {
        status: error.response?.status,
        message: error.response?.data?.message || error.message
      });
    }
  };

  const requestPushPermissions = async (): Promise<boolean> => {
    try {
      const { status: existingStatus, canAskAgain } = await Notifications.getPermissionsAsync();
      let status = existingStatus;
      if (status !== 'granted' && canAskAgain) {
        const res = await Notifications.requestPermissionsAsync();
        status = res.status;
      }
      
      if (status === 'granted') {
        setPushPermissionDenied(false);
        const token = await registerForPushNotificationsAsync();
        if (token) {
          await registerTokenWithBackend(token);
        }
        return true;
      } else {
        setPushPermissionDenied(true);
        return false;
      }
    } catch (err) {
      console.warn('[PUSH NOTIFICATION] Error requesting permissions', err);
      return false;
    }
  };

  const nativeLogin = (userData: ApplicationUser) => {
    console.log('[LOGIN] 5. Current user/session loaded in AuthContext');
    setUser(userData);
    setAuthType('native');
    setRole(userData.role);
    pushTokenRegistered.current = false; // Reset on new login
  };

  const updateUser = (data: Partial<ApplicationUser>) => {
    setUser((prev: any) => (prev ? { ...prev, ...data } : null));
  };

  const signOut = useCallback(async () => {
    try {
      const refreshToken = await SecureStore.getItemAsync('nativeRefreshToken').catch(() => null);
      if (refreshToken) {
        await api.post('/auth/logout', { refreshToken }).catch(() => {});
      }
      await SecureStore.deleteItemAsync('nativeAccessToken').catch(() => {});
      await SecureStore.deleteItemAsync('nativeRefreshToken').catch(() => {});
    } catch (e) {
      console.error('Error clearing secure store on sign out', e);
    }

    try {
      await firebaseSignOut(auth).catch(() => {});
    } catch (e) {
      // Firebase might not be signed in if using native auth
    }

    setUser(null);
    setAuthType(null);
    setRole(null);
    pushTokenRegistered.current = false;
  }, []);

  // Centralized session expiry (401) listener: automatically signs out without interceptor loops
  useEffect(() => {
    setOnUnauthorizedCallback(() => {
      console.warn('[AUTH] Centralized 401 received: Clearing credentials and signing out.');
      signOut();
    });
    return () => {
      setOnUnauthorizedCallback(null);
    };
  }, [signOut]);

  return (
    <AuthContext.Provider
      value={{
        user,
        authType,
        role,
        loading,
        signOut,
        mfaResolver,
        setMfaResolver,
        nativeLogin,
        updateUser,
        pushPermissionDenied,
        requestPushPermissions,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => useContext(AuthContext);

