import React, { useEffect } from 'react';
import { SafeAreaProvider } from 'react-native-safe-area-context';
import { AppNavigator, navigationRef, navigate, setPendingIncidentId } from './src/navigation/AppNavigator';
import { AuthProvider } from './src/context/AuthContext';
import { NetworkProvider } from './src/context/NetworkContext';
import { StatusBar } from 'react-native';
import * as Notifications from 'expo-notifications';
import * as SplashScreen from 'expo-splash-screen';
import { useFonts } from 'expo-font';
import { Ionicons } from '@expo/vector-icons';

// Ensure native splash screen hides immediately so it never gets stuck
SplashScreen.hideAsync().catch(() => {});

Notifications.setNotificationHandler({
  handleNotification: async () => ({
    shouldShowAlert: true,
    shouldPlaySound: true,
    shouldSetBadge: true,
    shouldShowBanner: true,
    shouldShowList: true,
  }),
});

function App(): React.JSX.Element {
  // Preload Ionicons in background without blocking rendering
  useFonts({
    ...Ionicons.font,
    ionicons: require('./assets/fonts/Ionicons.ttf'),
    Ionicons: require('./assets/fonts/Ionicons.ttf'),
  });
  useEffect(() => {
    let isMounted = true;

    // Handle tapping on a notification
    const responseListener = Notifications.addNotificationResponseReceivedListener(response => {
      const data = response.notification.request.content.data;
      if (data && data.incidentId) {
        setPendingIncidentId(data.incidentId as string);
        // Try to navigate immediately in case the app is already authenticated and mounted
        const checkNav = setInterval(() => {
          if (navigationRef.isReady()) {
            clearInterval(checkNav);
            // navigate will fail silently if IssueDetails isn't in the current stack (e.g. on Auth stack)
            (navigationRef as any).navigate('IssueDetails', { incidentId: data.incidentId });
          }
        }, 100);
        
        // Timeout after 5 seconds just in case
        setTimeout(() => clearInterval(checkNav), 5000);
      }
    });

    return () => {
      isMounted = false;
      if (responseListener) {
        responseListener.remove();
      }
    };
  }, []);

  return (
    <SafeAreaProvider style={{ flex: 1 }}>
      <StatusBar barStyle="dark-content" backgroundColor="#F8FAFC" />
      <NetworkProvider>
        <AuthProvider>
          <AppNavigator />
        </AuthProvider>
      </NetworkProvider>
    </SafeAreaProvider>
  );
}

export default App;
