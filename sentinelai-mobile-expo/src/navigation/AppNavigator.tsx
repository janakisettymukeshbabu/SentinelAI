import React, { useEffect, useState } from 'react';
import { NavigationContainer, createNavigationContainerRef } from '@react-navigation/native';
import { ActivityIndicator, View } from 'react-native';
import * as SplashScreen from 'expo-splash-screen';
import { AuthNavigator } from './AuthNavigator';
import { EmployeeNavigator } from './EmployeeNavigator';
import { SolverNavigator } from './SolverNavigator';
import { useAuth } from '../context/AuthContext';
import { AnimatedSplashScreen } from '../screens/common/AnimatedSplashScreen';

import { AuthenticatedLayout } from '../components/AuthenticatedLayout';

export const navigationRef = createNavigationContainerRef<any>();

// Global variable to hold a pending incident ID if a notification is tapped while logged out/loading
export let pendingIncidentId: string | null = null;

export function setPendingIncidentId(id: string | null) {
  pendingIncidentId = id;
}

export function navigate(name: string, params?: any) {
  if (navigationRef.isReady()) {
    navigationRef.navigate(name, params);
  }
}

export const AppNavigator = () => {
  const { user, authType, role, loading } = useAuth();
  const [isSplashComplete, setIsSplashComplete] = useState(false);

  useEffect(() => {
    // Dismiss native splash once the React tree mounts and renders the dark animated screen
    SplashScreen.hideAsync().catch(() => {});
  }, []);

  useEffect(() => {
    // If the user is logged in and there's a pending incident from a notification, navigate to it
    if (!loading && isSplashComplete && user && pendingIncidentId) {
      if (navigationRef.isReady()) {
        const idToNavigate = pendingIncidentId;
        pendingIncidentId = null; // Clear it so we don't navigate again on every re-render
        // Small delay to ensure the navigator is fully mounted before navigating
        setTimeout(() => {
          if (navigationRef.isReady()) {
            const roleStr = role?.toLowerCase() || '';
            if (roleStr.includes('employee')) {
              navigationRef.navigate('My Issues', {
                screen: 'IssueDetails',
                params: { incidentId: idToNavigate },
              });
            } else if (roleStr.includes('solver') || roleStr.includes('issue_solver')) {
              navigationRef.navigate('IssueDetails', { incidentId: idToNavigate });
            }
          }
        }, 100);
      }
    }
  }, [user, role, loading, isSplashComplete]);
  
  useEffect(() => {
    if (user && (role === 'issue_solver' || role === 'ROLE_ISSUE_SOLVER' || role === 'ISSUE_SOLVER')) {
      console.log('[LOGIN] 12. Navigation to SolverNavigator');
    }
  }, [user, role]);
  
  if (!isSplashComplete) {
    return (
      <AnimatedSplashScreen onFinish={() => setIsSplashComplete(true)} />
    );
  }

  if (loading) {
    return (
      <View style={{ flex: 1, backgroundColor: '#0a0f1d', justifyContent: 'center', alignItems: 'center' }}>
        <ActivityIndicator size="large" color="#0284c7" />
      </View>
    );
  }

  return (
    <NavigationContainer ref={navigationRef}>
      {!user || authType !== 'native' ? (
        <AuthNavigator />
      ) : role?.toLowerCase() === 'employee' || role === 'ROLE_EMPLOYEE' ? (
        <AuthenticatedLayout>
          <EmployeeNavigator />
        </AuthenticatedLayout>
      ) : role?.toLowerCase() === 'issue_solver' || role === 'ROLE_ISSUE_SOLVER' ? (
        <AuthenticatedLayout>
          <SolverNavigator />
        </AuthenticatedLayout>
      ) : (
        <AuthNavigator />
      )}
    </NavigationContainer>
  );
};


