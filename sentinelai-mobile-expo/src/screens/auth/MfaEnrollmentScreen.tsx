import React, { useState, useEffect } from 'react';
import { View, Text, StyleSheet, TextInput, TouchableOpacity, ActivityIndicator, Alert, Clipboard } from 'react-native';
import { useAuth } from '../../context/AuthContext';
import { useNavigation } from '@react-navigation/native';
import { multiFactor, TotpMultiFactorGenerator, TotpSecret } from 'firebase/auth';
import { auth } from '../../lib/firebase';
import { SentinelWatermark } from '../../components/SentinelWatermark';

export const MfaEnrollmentScreen = () => {
  const [secret, setSecret] = useState<TotpSecret | null>(null);
  const [code, setCode] = useState('');
  const [loading, setLoading] = useState(false);
  const [enrolling, setEnrolling] = useState(true);
  const { user } = useAuth();
  const navigation = useNavigation<any>();

  useEffect(() => {
    async function startEnrollment() {
      if (!auth.currentUser) {
        navigation.replace('Login');
        return;
      }
      try {
        const session = await multiFactor(auth.currentUser).getSession();
        const totpSecret = await TotpMultiFactorGenerator.generateSecret(session);
        setSecret(totpSecret);
      } catch (error: any) {
        Alert.alert('Error', error.message || 'Failed to start MFA enrollment');
      } finally {
        setEnrolling(false);
      }
    }
    startEnrollment();
  }, [navigation]);

  const handleEnroll = async () => {
    if (!secret || !auth.currentUser) return;
    if (code.length < 6) {
      Alert.alert('Error', 'Please enter a 6-digit code');
      return;
    }
    
    setLoading(true);
    try {
      const assertion = TotpMultiFactorGenerator.assertionForEnrollment(secret, code);
      await multiFactor(auth.currentUser).enroll(assertion, 'Authenticator App');
      Alert.alert('Success', 'Two-Factor Authentication is now enabled!');
      navigation.goBack();
    } catch (error: any) {
      Alert.alert('Verification Failed', error.message || 'Invalid code');
      setLoading(false);
    }
  };

  return (
    <View style={styles.container}>
      <SentinelWatermark />
      <Text style={styles.title}>Enable Authenticator</Text>
      
      {enrolling ? (
        <ActivityIndicator size="large" color="#007AFF" />
      ) : secret ? (
        <View style={styles.content}>
          <Text style={styles.subtitle}>
            Enter this secret key into your authenticator app (e.g., Google Authenticator, Authy):
          </Text>
          
          <View style={styles.secretContainer}>
            <Text style={styles.secretText} selectable={true}>{secret.secretKey}</Text>
          </View>
          
          <Text style={styles.label}>Verification Code:</Text>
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
            onPress={handleEnroll} 
            disabled={loading || code.length < 6}
          >
            {loading ? <ActivityIndicator color="#fff" /> : <Text style={styles.buttonText}>Complete Setup</Text>}
          </TouchableOpacity>
        </View>
      ) : (
        <Text style={styles.errorText}>Failed to generate secret key.</Text>
      )}
      
      <TouchableOpacity style={styles.backButton} onPress={() => navigation.goBack()}>
        <Text style={styles.backButtonText}>Cancel</Text>
      </TouchableOpacity>
    </View>
  );
};

const styles = StyleSheet.create({
  container: { flex: 1, padding: 20, backgroundColor: '#f5f5f5', justifyContent: 'center' },
  title: { fontSize: 24, fontWeight: 'bold', textAlign: 'center', marginBottom: 20, color: '#333' },
  content: { width: '100%' },
  subtitle: { fontSize: 16, textAlign: 'center', marginBottom: 20, color: '#666' },
  secretContainer: { 
    backgroundColor: '#fff', 
    padding: 15, 
    borderRadius: 8, 
    marginBottom: 30, 
    borderWidth: 1, 
    borderColor: '#ddd',
    alignItems: 'center'
  },
  secretText: { fontSize: 18, fontFamily: 'monospace', fontWeight: 'bold', letterSpacing: 2 },
  label: { fontSize: 14, fontWeight: 'bold', marginBottom: 5, color: '#333' },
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
  errorText: { color: 'red', textAlign: 'center', marginBottom: 20 },
});
