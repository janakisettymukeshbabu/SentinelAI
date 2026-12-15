import React from 'react';
import { createNativeStackNavigator } from '@react-navigation/native-stack';
import { LoginScreen } from '../screens/auth/LoginScreen';
import { MfaVerificationScreen } from '../screens/auth/MfaVerificationScreen';
import { MfaEnrollmentScreen } from '../screens/auth/MfaEnrollmentScreen';
import { COLORS } from '../theme/colors';

const Stack = createNativeStackNavigator();

export const AuthNavigator = () => {
  return (
    <Stack.Navigator
      screenOptions={{
        contentStyle: { backgroundColor: COLORS.background },
        headerStyle: { backgroundColor: COLORS.backgroundSecondary },
        headerTintColor: COLORS.text,
        headerTitleStyle: { fontWeight: '700' },
        headerShadowVisible: false,
      }}
    >
      <Stack.Screen name="Login" component={LoginScreen} options={{ headerShown: false }} />
      <Stack.Screen name="MfaVerification" component={MfaVerificationScreen} options={{ title: 'Two-Factor Auth' }} />
      <Stack.Screen name="MfaEnrollment" component={MfaEnrollmentScreen} options={{ title: 'Setup Authenticator' }} />
    </Stack.Navigator>
  );
};
