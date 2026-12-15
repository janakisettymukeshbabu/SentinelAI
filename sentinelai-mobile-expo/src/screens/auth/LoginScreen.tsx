import React, { useState, useEffect } from 'react';
import {
  View,
  Text,
  StyleSheet,
  TouchableOpacity,
  Alert,
  KeyboardAvoidingView,
  Platform,
  ScrollView,
} from 'react-native';
import { GoogleAuthProvider, signInWithCredential, getMultiFactorResolver } from 'firebase/auth';
import * as WebBrowser from 'expo-web-browser';
import * as Google from 'expo-auth-session/providers/google';
import { makeRedirectUri } from 'expo-auth-session';
import * as SecureStore from 'expo-secure-store';
import { Ionicons } from '@expo/vector-icons';
import { auth } from '../../lib/firebase';
import api from '../../lib/api';
import { useAuth } from '../../context/AuthContext';
import { useNavigation } from '@react-navigation/native';
import { ENV } from '../../config/env';
import { AmbientGlow } from '../../components/AmbientGlow';
import { SentinelWatermark } from '../../components/SentinelWatermark';
import { GlassCard, GlassButton, GlassInput } from '../../components/glass';
import { COLORS } from '../../theme/colors';

WebBrowser.maybeCompleteAuthSession();

export const LoginScreen = () => {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [loginMode, setLoginMode] = useState<'employee' | 'solver'>('employee');
  const { setMfaResolver, nativeLogin } = useAuth();
  const navigation = useNavigation<any>();

  const redirectUri = makeRedirectUri({
    native: 'com.sentinelai.mobile:/oauthredirect',
  });

  const [request, response, promptAsync] = Google.useAuthRequest({
    androidClientId: ENV.ANDROID_GOOGLE_CLIENT_ID || undefined,
    webClientId: ENV.WEB_GOOGLE_CLIENT_ID,
    iosClientId: ENV.IOS_GOOGLE_CLIENT_ID || undefined,
    redirectUri,
  });

  useEffect(() => {
    const handleGoogleResponse = async () => {
      if (response?.type === 'success') {
        const idToken = response.params?.id_token || response.authentication?.idToken;
        const accessToken = response.params?.access_token || response.authentication?.accessToken;

        if (!idToken && !accessToken) {
          Alert.alert('Authentication Error', 'Failed to retrieve credentials from Google.');
          return;
        }

        setLoading(true);
        try {
          const credential = GoogleAuthProvider.credential(idToken, accessToken);
          const userCredential = await signInWithCredential(auth, credential);
          const firebaseIdToken = await userCredential.user.getIdToken();

          const res = await api.post('/auth/firebase', { idToken: firebaseIdToken });

          if (res.data && res.data.success) {
            const authData = res.data.data;
            const userRole = authData?.user?.role?.toLowerCase();
            if (userRole !== 'employee') {
              await auth.signOut().catch(() => {});
              Alert.alert('Access Denied', 'Only authorized Employee accounts can access the Employee application.');
              return;
            }
            await SecureStore.setItemAsync('nativeAccessToken', authData.accessToken);
            if (authData.refreshToken) {
              await SecureStore.setItemAsync('nativeRefreshToken', authData.refreshToken);
            }
            nativeLogin(authData.user);
          }
        } catch (error: any) {
          await auth.signOut().catch(() => {});

          if (error.code === 'auth/multi-factor-auth-required') {
            const resolver = getMultiFactorResolver(auth, error);
            setMfaResolver(resolver);
            navigation.navigate('MfaVerification');
          } else if (error.response?.data?.message) {
            Alert.alert('Access Denied', error.response.data.message);
          } else {
            Alert.alert('Google Sign-In Failed', error.message || 'Could not authenticate employee.');
          }
        } finally {
          setLoading(false);
        }
      } else if (response?.type === 'error') {
        Alert.alert('Google Sign-In Error', response.error?.message || 'Something went wrong');
      }
    };

    handleGoogleResponse();
  }, [response]);

  const handleLogin = async () => {
    const trimmedEmail = email.trim();
    if (!trimmedEmail || !password) {
      Alert.alert('Validation Error', 'Please enter both email and password.');
      return;
    }
    setLoading(true);

    const endpoint = loginMode === 'employee' ? '/auth/employee/login' : '/auth/solver/login';
    const expectedRole = loginMode === 'employee' ? 'employee' : 'issue_solver';
    const userTypeLabel = loginMode === 'employee' ? 'Employee' : 'Issue Solver';
    try {
      const res = await api.post(endpoint, {
        email: trimmedEmail,
        password,
        rememberMe: true,
        portal: expectedRole,
      });

      if (res.data && res.data.success) {
        const authData = res.data.data;
        const actualRole = authData?.user?.role?.toLowerCase();
        if (actualRole !== expectedRole) {
          Alert.alert('Access Denied', `This login tab is restricted to ${userTypeLabel} accounts.`);
          return;
        }
        await SecureStore.setItemAsync('nativeAccessToken', authData.accessToken);
        if (authData.refreshToken) {
          await SecureStore.setItemAsync('nativeRefreshToken', authData.refreshToken);
        }
        nativeLogin(authData.user);
      }
    } catch (error: any) {
      if (error.response) {
        Alert.alert('Login Failed', error.response?.data?.message || `Invalid ${userTypeLabel} credentials.`);
      } else {
        Alert.alert('Network Error', 'Could not reach the server. Please check your connection.');
      }
    } finally {
      setLoading(false);
    }
  };

  return (
    <View style={styles.container}>
      {/* Background Ambience & Logo Watermark */}
      <AmbientGlow top={-40} right={-40} size={300} color={COLORS.primary} opacity={0.07} />
      <AmbientGlow bottom={-60} left={-60} size={280} color={COLORS.secondaryGreen} opacity={0.06} />
      <SentinelWatermark opacity={0.07} />

      <KeyboardAvoidingView
        behavior={Platform.OS === 'ios' ? 'padding' : undefined}
        style={styles.keyboardView}
      >
        <ScrollView
          contentContainerStyle={styles.scrollContent}
          keyboardShouldPersistTaps="handled"
          keyboardDismissMode="none"
          showsVerticalScrollIndicator={false}
        >
          {/* Brand Header */}
          <View style={styles.brandHeader}>
            <View style={styles.shieldGlowCircle}>
              <Ionicons name="shield-checkmark" size={32} color={COLORS.primary} />
            </View>
            <Text style={styles.title}>SentinelAI</Text>
            <Text style={styles.subtitle}>Enterprise Security Intelligence</Text>
          </View>

          {/* Mode Switcher Tabs */}
          <View style={styles.tabContainer}>
            <TouchableOpacity
              style={[styles.tab, loginMode === 'employee' && styles.activeTab]}
              onPress={() => {
                setLoginMode('employee');
                setEmail('');
                setPassword('');
              }}
              activeOpacity={0.8}
            >
              <Text style={[styles.tabText, loginMode === 'employee' && styles.activeTabText]}>
                Employee
              </Text>
            </TouchableOpacity>

            <TouchableOpacity
              style={[styles.tab, loginMode === 'solver' && styles.activeTab]}
              onPress={() => {
                setLoginMode('solver');
                setEmail('');
                setPassword('');
              }}
              activeOpacity={0.8}
            >
              <Text style={[styles.tabText, loginMode === 'solver' && styles.activeTabText]}>
                Issue Solver
              </Text>
            </TouchableOpacity>
          </View>

          {/* Frosted Glass Form Card */}
          <GlassCard style={styles.formCard} padding={22}>
            <GlassInput
              label={loginMode === 'employee' ? 'Corporate Email' : 'Solver Email'}
              placeholder="name@enterprise.corp"
              value={email}
              onChangeText={setEmail}
              autoCapitalize="none"
              autoCorrect={false}
              keyboardType="email-address"
              icon="mail-outline"
              returnKeyType="next"
            />

            <GlassInput
              label="Password"
              placeholder="Enter your security password"
              value={password}
              onChangeText={setPassword}
              secureTextEntry={!showPassword}
              autoCapitalize="none"
              autoCorrect={false}
              icon="lock-closed-outline"
              rightIcon={showPassword ? 'eye-off-outline' : 'eye-outline'}
              onRightIconPress={() => setShowPassword(!showPassword)}
              returnKeyType="done"
              onSubmitEditing={handleLogin}
            />

            <GlassButton
              title={loginMode === 'employee' ? 'Sign In as Employee' : 'Sign In as Issue Solver'}
              variant="primary"
              size="lg"
              loading={loading}
              onPress={handleLogin}
              style={styles.signInButton}
            />

            {loginMode === 'employee' && (
              <>
                <View style={styles.dividerContainer}>
                  <View style={styles.dividerLine} />
                  <Text style={styles.dividerText}>OR</Text>
                  <View style={styles.dividerLine} />
                </View>

                <TouchableOpacity
                  style={styles.googleButton}
                  onPress={() => promptAsync()}
                  disabled={!request || loading}
                  activeOpacity={0.85}
                >
                  <View style={styles.googleButtonContent}>
                    <Ionicons name="logo-google" size={20} color="#EA4335" style={{ marginRight: 10 }} />
                    <Text style={styles.googleButtonText}>Continue with Google</Text>
                  </View>
                </TouchableOpacity>
              </>
            )}
          </GlassCard>

          <Text style={styles.footerSecurityNote}>
            🔒 End-to-end encrypted • TLS 1.3 SOC Monitoring
          </Text>
        </ScrollView>
      </KeyboardAvoidingView>
    </View>
  );
};

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: COLORS.background,
  },
  keyboardView: {
    flex: 1,
  },
  scrollContent: {
    flexGrow: 1,
    paddingHorizontal: 20,
    paddingTop: Platform.OS === 'ios' ? 44 : 32,
    paddingBottom: 40,
  },
  brandHeader: {
    alignItems: 'center',
    marginBottom: 24,
  },
  shieldGlowCircle: {
    width: 68,
    height: 68,
    borderRadius: 34,
    backgroundColor: 'rgba(16, 185, 129, 0.15)',
    borderWidth: 1.5,
    borderColor: COLORS.glassBorderGreen,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: 12,
    shadowColor: COLORS.primary,
    shadowOffset: { width: 0, height: 4 },
    shadowOpacity: 0.35,
    shadowRadius: 14,
    elevation: 4,
  },
  title: {
    fontSize: 28,
    fontWeight: '800',
    color: COLORS.text,
    letterSpacing: -0.5,
    marginBottom: 4,
  },
  subtitle: {
    fontSize: 13,
    color: COLORS.textSecondary,
    fontWeight: '500',
  },
  tabContainer: {
    flexDirection: 'row',
    marginBottom: 18,
    borderRadius: 14,
    backgroundColor: '#F1F5F9',
    borderWidth: 1,
    borderColor: '#E2E8F0',
    padding: 4,
  },
  tab: {
    flex: 1,
    paddingVertical: 10,
    alignItems: 'center',
    borderRadius: 10,
  },
  activeTab: {
    backgroundColor: COLORS.primary,
    shadowColor: COLORS.primary,
    shadowOffset: { width: 0, height: 2 },
    shadowOpacity: 0.25,
    shadowRadius: 6,
    elevation: 2,
  },
  tabText: {
    color: COLORS.textSecondary,
    fontWeight: '700',
    fontSize: 14,
  },
  activeTabText: {
    color: COLORS.white,
  },
  formCard: {
    marginBottom: 20,
  },
  signInButton: {
    marginTop: 6,
  },
  dividerContainer: {
    flexDirection: 'row',
    alignItems: 'center',
    marginVertical: 18,
  },
  dividerLine: {
    flex: 1,
    height: 1,
    backgroundColor: '#E2E8F0',
  },
  dividerText: {
    marginHorizontal: 12,
    color: COLORS.textMuted,
    fontWeight: '600',
    fontSize: 12,
  },
  googleButton: {
    backgroundColor: '#FFFFFF',
    borderWidth: 1,
    borderColor: '#CBD5E1',
    borderRadius: 14,
    paddingVertical: 14,
    alignItems: 'center',
    justifyContent: 'center',
    shadowColor: '#0F172A',
    shadowOffset: { width: 0, height: 2 },
    shadowOpacity: 0.04,
    shadowRadius: 6,
    elevation: 1,
  },
  googleButtonContent: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  googleButtonText: {
    color: COLORS.text,
    fontSize: 15,
    fontWeight: '600',
  },
  footerSecurityNote: {
    textAlign: 'center',
    fontSize: 12,
    color: COLORS.textMuted,
    marginTop: 8,
  },
});
