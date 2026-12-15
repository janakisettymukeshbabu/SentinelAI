import React from 'react';
import { createBottomTabNavigator } from '@react-navigation/bottom-tabs';
import { createNativeStackNavigator } from '@react-navigation/native-stack';
import { Ionicons } from '@expo/vector-icons';
import { StyleSheet, Platform, View } from 'react-native';
import { BlurView } from 'expo-blur';

import { EmployeeDashboardScreen } from '../screens/employee/EmployeeDashboardScreen';
import { EmployeeMyIssuesScreen } from '../screens/employee/EmployeeMyIssuesScreen';
import { EmployeeIssueDetailsScreen } from '../screens/employee/EmployeeIssueDetailsScreen';
import { EmployeeReportIncidentScreen } from '../screens/employee/EmployeeReportIncidentScreen';
import { EmployeeProfileScreen } from '../screens/employee/EmployeeProfileScreen';
import { NotificationsScreen } from '../screens/common/NotificationsScreen';
import { EmployeeTabParamList, EmployeeIssuesStackParamList } from './types';
import { COLORS } from '../theme/colors';

const Tab = createBottomTabNavigator<EmployeeTabParamList>();
const IssuesStack = createNativeStackNavigator<EmployeeIssuesStackParamList>();

// Single clean stack under "My Issues" tab for drill-down to IssueDetails and ReportIncident
const EmployeeMyIssuesNavigator = () => (
  <IssuesStack.Navigator
    screenOptions={{
      contentStyle: { backgroundColor: 'transparent' },
      headerStyle: { backgroundColor: COLORS.backgroundSecondary },
      headerTintColor: COLORS.text,
      headerTitleStyle: { fontWeight: '700', fontSize: 17 },
      headerShadowVisible: false,
    }}
  >
    <IssuesStack.Screen
      name="MyIssuesList"
      component={EmployeeMyIssuesScreen}
      options={{ title: 'My Issues', headerShown: false }}
    />
    <IssuesStack.Screen
      name="IssueDetails"
      component={EmployeeIssueDetailsScreen}
      options={{ title: 'Issue Details' }}
    />
    <IssuesStack.Screen
      name="ReportIncident"
      component={EmployeeReportIncidentScreen}
      options={{ title: 'Report Security Issue' }}
    />
  </IssuesStack.Navigator>
);

export const EmployeeNavigator = () => {
  return (
    <Tab.Navigator
      screenOptions={({ route }) => ({
        sceneStyle: { backgroundColor: 'transparent' },
        headerShown: false,
        tabBarIcon: ({ focused, color }) => {
          let iconName: keyof typeof Ionicons.glyphMap = 'help-circle';

          if (route.name === 'Dashboard') {
            iconName = focused ? 'shield-checkmark' : 'shield-checkmark-outline';
          } else if (route.name === 'My Issues') {
            iconName = focused ? 'file-tray-full' : 'file-tray-full-outline';
          } else if (route.name === 'Notifications') {
            iconName = focused ? 'notifications' : 'notifications-outline';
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
      })}
    >
      <Tab.Screen
        name="Dashboard"
        component={EmployeeDashboardScreen}
        options={{ headerShown: false }}
      />
      <Tab.Screen
        name="My Issues"
        component={EmployeeMyIssuesNavigator}
        options={{ headerShown: true, title: 'My Security Issues' }}
      />
      <Tab.Screen
        name="Notifications"
        component={NotificationsScreen}
        options={{ headerShown: false }}
      />
      <Tab.Screen
        name="Profile"
        component={EmployeeProfileScreen}
        options={{ headerShown: true, title: 'Profile & Security' }}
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
