import React from 'react';
import { createBottomTabNavigator } from '@react-navigation/bottom-tabs';
import { createNativeStackNavigator } from '@react-navigation/native-stack';
import { Ionicons } from '@expo/vector-icons';
import { TouchableOpacity, StyleSheet, Platform, View } from 'react-native';
import { BlurView } from 'expo-blur';

import { SolverDashboardScreen } from '../screens/solver/SolverDashboardScreen';
import { AssignedIssuesScreen } from '../screens/solver/AssignedIssuesScreen';
import { SolverIssueDetailsScreen } from '../screens/solver/SolverIssueDetailsScreen';
import { SolverProfileScreen } from '../screens/solver/SolverProfileScreen';
import { RemediationTaskDetailsScreen } from '../screens/solver/RemediationTaskDetailsScreen';
import { IocInvestigationScreen } from '../screens/solver/IocInvestigationScreen';
import { NotificationsScreen } from '../screens/common/NotificationsScreen';
import { COLORS } from '../theme/colors';

const Tab = createBottomTabNavigator();
const IssueStack = createNativeStackNavigator();

const IssueNavigator = () => (
  <IssueStack.Navigator
    screenOptions={{
      contentStyle: { backgroundColor: 'transparent' },
      headerStyle: { backgroundColor: COLORS.backgroundSecondary },
      headerTintColor: COLORS.text,
      headerTitleStyle: { fontWeight: '700', fontSize: 17 },
      headerShadowVisible: false,
    }}
  >
    <IssueStack.Screen 
      name="AssignedIssuesList" 
      component={AssignedIssuesScreen} 
      options={{ title: 'Assigned Issues', headerShown: false }} 
    />
    <IssueStack.Screen 
      name="IssueDetails" 
      component={SolverIssueDetailsScreen} 
      options={{ title: 'Issue Details' }} 
    />
    <IssueStack.Screen 
      name="IocInvestigation" 
      component={IocInvestigationScreen} 
      options={{ title: 'Phishing & IOC Investigation' }} 
    />
    <IssueStack.Screen 
      name="RemediationTaskDetails" 
      component={RemediationTaskDetailsScreen} 
      options={{ title: 'Remediation Task' }} 
    />
    <IssueStack.Screen 
      name="Notifications" 
      component={NotificationsScreen} 
      options={{ title: 'Notifications' }} 
    />
  </IssueStack.Navigator>
);

export const SolverNavigator = () => {
  return (
    <Tab.Navigator 
      screenOptions={({ route, navigation }) => ({
        sceneStyle: { backgroundColor: 'transparent' },
        headerShown: false,
        tabBarIcon: ({ focused, color }) => {
          let iconName: keyof typeof Ionicons.glyphMap = 'help-circle';

          if (route.name === 'Dashboard') {
            iconName = focused ? 'speedometer' : 'speedometer-outline';
          } else if (route.name === 'Assigned Issues') {
            iconName = focused ? 'shield-half' : 'shield-outline';
          } else if (route.name === 'Profile') {
            iconName = focused ? 'person' : 'person-outline';
          }

          return <Ionicons name={iconName} size={22} color={color} />;
        },
        tabBarActiveTintColor: COLORS.primary,
        tabBarInactiveTintColor: COLORS.textMuted,
        tabBarLabelStyle: {
          fontSize: 11,
          fontWeight: '600',
          marginTop: -2,
        },
        tabBarStyle: styles.floatingTabBar,
        tabBarBackground: () =>
          Platform.OS === 'ios' ? (
            <BlurView intensity={35} tint="dark" style={styles.tabBarBlur} />
          ) : (
            <View style={styles.tabBarBlur} />
          ),
        headerStyle: {
          backgroundColor: COLORS.backgroundSecondary,
          borderBottomWidth: 1,
          borderBottomColor: COLORS.glassBorderSubtle,
        },
        headerTintColor: COLORS.text,
        headerTitleStyle: {
          fontWeight: '700',
          fontSize: 18,
          color: COLORS.text,
        },
        headerRight: () => (
          <TouchableOpacity 
            style={{ marginRight: 16 }} 
            onPress={() => navigation.navigate('Assigned Issues', { screen: 'Notifications' })}
          >
            <Ionicons name="notifications-outline" size={22} color={COLORS.textSecondary} />
          </TouchableOpacity>
        )
      })}
    >
      <Tab.Screen
        name="Dashboard"
        component={SolverDashboardScreen}
        options={{ headerShown: true, title: 'SOC Incident Center' }}
      />
      <Tab.Screen
        name="Assigned Issues"
        component={IssueNavigator}
      />
      <Tab.Screen
        name="Profile"
        component={SolverProfileScreen}
        options={{ headerShown: true, title: 'Analyst Profile' }}
      />
    </Tab.Navigator>
  );
};

const styles = StyleSheet.create({
  floatingTabBar: {
    position: 'absolute',
    bottom: Platform.OS === 'ios' ? 24 : 16,
    left: 16,
    right: 16,
    height: 64,
    borderRadius: 24,
    backgroundColor: 'rgba(255, 255, 255, 0.92)',
    borderTopWidth: 0,
    borderWidth: 1,
    borderColor: 'rgba(16, 185, 129, 0.20)',
    paddingBottom: 8,
    paddingTop: 8,
    shadowColor: '#0F172A',
    shadowOffset: { width: 0, height: 6 },
    shadowOpacity: 0.10,
    shadowRadius: 16,
    elevation: 6,
    overflow: 'hidden',
  },
  tabBarBlur: {
    ...StyleSheet.absoluteFill,
    backgroundColor: 'rgba(255, 255, 255, 0.90)',
  },
});
