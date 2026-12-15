import React, { useState, useEffect } from 'react';
import { View, Text, StyleSheet, TextInput, TouchableOpacity, ActivityIndicator, Alert } from 'react-native';
import { useAuth } from '../../context/AuthContext';
import { useNavigation } from '@react-navigation/native';
import { TotpMultiFactorGenerator } from 'firebase/auth';
import * as SecureStore from 'expo-secure-store';
import api from '../../lib/api';
import { auth } from '../../lib/firebase';
import { SentinelWatermark } from '../../components/SentinelWatermark';

export const MfaVerificationScreen = () => {
  const [code, setCode] = useState('');
  const [loading, setLoading] = useState(false);
  const { mfaResolver, setMfaResolver, nativeLogin } = useAuth();
  const navigation = useNavigation<any>();

  useEffect(() => {
    if (!mfaResolver) {
      navigation.replace('Login');
    }
  }, [mfaResolver, navigation]);

  const handleVerify = async () => {
    if (!mfaResolver) return;
    if (code.length < 6) {
      Alert.alert('Error', 'Please enter a 6-digit code');
      return;
    }
    
    setLoading(true);
    try {
      const hint = mfaResolver.hints.find(h => h.factorId === TotpMultiFactorGenerator.FACTOR_ID);
      if (!hint) throw new Error('No TOTP factor enrolled');
      
      const assertion = TotpMultiFactorGenerator.assertionForSignIn(hint.uid, code);
      const userCredential = await mfaResolver.resolveSignIn(assertion);
      const firebaseIdToken = await userCredential.user.getIdToken();

      const res = await api.post('/auth/firebase', { idToken: firebaseIdToken });
      if (!res.data?.success || !res.data?.data?.accessToken) {
        throw new Error(res.data?.message || 'Backend authentication failed after MFA.');
      }

      const authData = res.data.data;
      if (authData.user?.role?.toLowerCase() !== 'employee') {
        await auth.signOut().catch(() => {});
        throw new Error('Only authorized Employee accounts can sign in here.');
      }

      await SecureStore.setItemAsync('nativeAccessToken', authData.accessToken);
      if (authData.refreshToken) {
        await SecureStore.setItemAsync('nativeRefreshToken', authData.refreshToken);
      }

      setMfaResolver(null);
      nativeLogin(authData.user);
    } catch (error: any) {
      await auth.signOut().catch(() => {});
      Alert.alert('Verification Failed', error.response?.data?.message || error.message || 'Invalid code');
      setLoading(false);
    }
  };

  return (
    <View style={styles.container}>
      <SentinelWatermark />
      <Text style={styles.title}>Two-Factor Authentication</Text>
      <Text style={styles.subtitle}>Enter the 6-digit code from your authenticator app</Text>
      
      <TextInput
        style={styles.input}
        placeholder="000000"
        value={code}
        onChangeText={(text) => setCode(text.replace(/[^0-9]/g, '').slice(0, 6))}
        keyboardType="number-pad"
        maxLength={6}
      />
      
      <TouchableOpacity 
        style={[styles.button, code.length < 6 && styles.buttonDisabled]} 
        onPress={handleVerify} 
        disabled={loading || code.length < 6}
      >
        {loading ? <ActivityIndicator color="#fff" /> : <Text style={styles.buttonText}>Verify</Text>}
      </TouchableOpacity>
      
      <TouchableOpacity 
        style={styles.backButton} 
        onPress={() => {
          setMfaResolver(null);
          navigation.goBack();
        }}
      >
        <Text style={styles.backButtonText}>Back to Login</Text>
      </TouchableOpacity>
    </View>
  );
};

const styles = StyleSheet.create({
  container: { flex: 1, justifyContent: 'center', padding: 20, backgroundColor: '#f5f5f5' },
  title: { fontSize: 24, fontWeight: 'bold', textAlign: 'center', marginBottom: 10, color: '#333' },
  subtitle: { fontSize: 16, textAlign: 'center', marginBottom: 30, color: '#666' },
  input: { 
    backgroundColor: '#fff', 
    padding: 15, 
    borderRadius: 8, 
    marginBottom: 20, 
    borderWidth: 1, 
    borderColor: '#ddd',
    fontSize: 24,
    textAlign: 'center',
    letterSpacing: 8,
  },
  button: { backgroundColor: '#007AFF', padding: 15, borderRadius: 8, alignItems: 'center' },
  buttonDisabled: { backgroundColor: '#99c9ff' },
  buttonText: { color: '#fff', fontSize: 16, fontWeight: 'bold' },
  backButton: { marginTop: 20, alignItems: 'center' },
  backButtonText: { color: '#007AFF', fontSize: 16 },
});
