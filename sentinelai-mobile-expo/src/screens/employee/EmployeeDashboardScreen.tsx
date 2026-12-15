import React, { useState, useCallback } from 'react';
import {
  View,
  Text,
  StyleSheet,
  ScrollView,
  TouchableOpacity,
  ActivityIndicator,
  RefreshControl,
  Platform,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { useNavigation, useFocusEffect, CompositeNavigationProp } from '@react-navigation/native';
import { BottomTabNavigationProp } from '@react-navigation/bottom-tabs';
import { NativeStackNavigationProp } from '@react-navigation/native-stack';
import api from '../../lib/api';
import { useAuth } from '../../context/AuthContext';
import { Incident } from '../../types';
import { EmployeeTabParamList, EmployeeIssuesStackParamList } from '../../navigation/types';
import { COLORS } from '../../theme/colors';
import { GlassCard, GlassButton, GlassStatCard, GlassBadge } from '../../components/glass';

type DashboardNavProp = CompositeNavigationProp<
  BottomTabNavigationProp<EmployeeTabParamList, 'Dashboard'>,
  NativeStackNavigationProp<EmployeeIssuesStackParamList>
>;

export const EmployeeDashboardScreen = () => {
  const navigation = useNavigation<DashboardNavProp>();
  const { user } = useAuth();

  const [incidents, setIncidents] = useState<Incident[]>([]);
  const [unreadNotificationsCount, setUnreadNotificationsCount] = useState<number>(0);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const fetchDashboardData = async (isRefresh = false) => {
    if (!isRefresh) setLoading(true);
    setError(null);
    try {
      const [incidentsRes, notifsRes] = await Promise.all([
        api.get('/incidents'),
        api.get('/notifications?unreadOnly=true').catch(() => ({ data: { data: [] } })),
      ]);

      if (incidentsRes.data && incidentsRes.data.data) {
        setIncidents(incidentsRes.data.data);
      }
      if (notifsRes.data && Array.isArray(notifsRes.data.data)) {
        setUnreadNotificationsCount(notifsRes.data.data.length);
      }
    } catch (err: any) {
      setError(err.message || 'Unable to load dashboard data');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  };

  useFocusEffect(
    useCallback(() => {
      fetchDashboardData(false);
    }, [])
  );

  const onRefresh = () => {
    setRefreshing(true);
    fetchDashboardData(true);
  };

  // Compute live metrics strictly from employee's real incidents
  const totalIssues = incidents.length;
  const activeIssues = incidents.filter(i => {
    const s = i.status?.toLowerCase();
    return s === 'open' || s === 'assigned' || s === 'in_progress';
  }).length;
  const resolvedIssues = incidents.filter(i => {
    const s = i.status?.toLowerCase();
    return s === 'resolved' || s === 'closed';
  }).length;

  const recentIssues = incidents.slice(0, 3);

  const getBadgeVariant = (status: string): 'success' | 'warning' | 'danger' | 'info' | 'neutral' => {
    switch (status?.toLowerCase()) {
      case 'open':
        return 'danger';
      case 'assigned':
        return 'info';
      case 'in_progress':
        return 'warning';
      case 'resolved':
      case 'closed':
        return 'success';
      default:
        return 'neutral';
    }
  };

  const getSeverityColor = (severity: string) => {
    switch (severity?.toLowerCase()) {
      case 'critical':
        return COLORS.danger;
      case 'high':
        return '#F97316';
      case 'medium':
        return COLORS.warning;
      case 'low':
        return COLORS.success;
      default:
        return COLORS.info;
    }
  };

  const displayName = ('name' in (user || {}) ? (user as any).name : user?.email?.split('@')[0]) || 'Employee';

  if (loading && !refreshing) {
    return (
      <View style={styles.centerContainer}>
        <ActivityIndicator size="large" color={COLORS.primary} />
        <Text style={styles.loadingText}>Connecting to Sentinel Security...</Text>
      </View>
    );
  }

  return (
    <ScrollView
      style={styles.container}
      contentContainerStyle={styles.contentContainer}
      showsVerticalScrollIndicator={false}
      refreshControl={
        <RefreshControl
          refreshing={refreshing}
          onRefresh={onRefresh}
          tintColor={COLORS.primary}
          colors={[COLORS.primary]}
        />
      }
    >
      {/* Top Welcome & Notification Header */}
      <View style={styles.header}>
        <View style={styles.userInfo}>
          <View style={styles.avatar}>
            <Text style={styles.avatarText}>{displayName.charAt(0).toUpperCase()}</Text>
          </View>
          <View>
            <Text style={styles.greetingText}>Welcome back,</Text>
            <Text style={styles.userNameText}>{displayName}</Text>
          </View>
        </View>

        <TouchableOpacity
          style={styles.bellButton}
          onPress={() => navigation.navigate('Notifications')}
          accessibilityLabel="Notifications"
          activeOpacity={0.8}
        >
          <Ionicons name="notifications-outline" size={22} color={COLORS.text} />
          {unreadNotificationsCount > 0 && (
            <View style={styles.unreadBadge}>
              <Text style={styles.unreadBadgeText}>
                {unreadNotificationsCount > 99 ? '99+' : unreadNotificationsCount}
              </Text>
            </View>
          )}
        </TouchableOpacity>
      </View>

      {/* Glass Security Status Card */}
      <GlassCard highlightGreen={true} style={styles.shieldCard} padding={18}>
        <View style={styles.shieldRow}>
          <View style={styles.shieldIconContainer}>
            <Ionicons name="shield-checkmark" size={28} color={COLORS.primary} />
          </View>
          <View style={styles.shieldTextContainer}>
            <Text style={styles.shieldTitle}>SentinelAI Enterprise Protection</Text>
            <Text style={styles.shieldSubtitle}>Your corporate workspace is monitored and secure.</Text>
          </View>
        </View>
      </GlassCard>

      {/* Issues Overview Section */}
      <View style={styles.sectionHeader}>
        <Text style={styles.sectionTitle}>My Issues Overview</Text>
      </View>

      {/* 3 Frosted Glass Stat Cards */}
      <View style={styles.metricsGrid}>
        <GlassStatCard
          count={totalIssues}
          label="Reported"
          icon="document-text-outline"
          iconColor={COLORS.brightAccent}
          iconBgColor="rgba(16, 185, 129, 0.18)"
          highlight={totalIssues > 0}
        />
        <GlassStatCard
          count={activeIssues}
          label="Progress"
          icon="time-outline"
          iconColor={COLORS.warning}
          iconBgColor="rgba(245, 158, 11, 0.18)"
          highlight={activeIssues > 0}
        />
        <GlassStatCard
          count={resolvedIssues}
          label="Resolved"
          icon="checkmark-done-circle-outline"
          iconColor={COLORS.secondaryGreen}
          iconBgColor="rgba(52, 211, 153, 0.18)"
          highlight={resolvedIssues > 0}
        />
      </View>

      {/* Error state if fetch failed */}
      {error && (
        <GlassCard style={styles.errorCard} padding={14}>
          <View style={styles.errorRow}>
            <Ionicons name="alert-circle" size={20} color={COLORS.danger} />
            <Text style={styles.errorCardText}>{error}</Text>
            <TouchableOpacity onPress={() => fetchDashboardData(false)}>
              <Text style={styles.retryActionText}>Retry</Text>
            </TouchableOpacity>
          </View>
        </GlassCard>
      )}

      {/* Quick Actions */}
      <View style={styles.actionsContainer}>
        {/* + Report an Issue (Prominent Green Button) */}
        <GlassButton
          title="Report an Issue"
          icon="add-circle"
          iconPosition="left"
          variant="primary"
          size="lg"
          onPress={() =>
            navigation.navigate('My Issues', {
              screen: 'ReportIncident',
            })
          }
          style={styles.reportButton}
        />

        {/* View All My Issues (Glass Navigation Card) */}
        <TouchableOpacity
          activeOpacity={0.8}
          onPress={() =>
            navigation.navigate('My Issues', {
              screen: 'MyIssuesList',
            })
          }
        >
          <GlassCard style={styles.viewAllCard} padding={16}>
            <View style={styles.viewAllRow}>
              <View style={styles.viewAllIconBox}>
                <Ionicons name="documents-outline" size={20} color={COLORS.primary} />
              </View>
              <Text style={styles.viewAllCardText}>View All My Issues</Text>
              <Ionicons name="chevron-forward" size={18} color={COLORS.textSecondary} />
            </View>
          </GlassCard>
        </TouchableOpacity>
      </View>

      {/* Recent Issues Section */}
      <View style={styles.sectionHeaderWithAction}>
        <Text style={styles.sectionTitle}>Recent Issues</Text>
        {incidents.length > 0 && (
          <TouchableOpacity onPress={() => navigation.navigate('My Issues', { screen: 'MyIssuesList' })}>
            <Text style={styles.seeAllText}>See all ({incidents.length})</Text>
          </TouchableOpacity>
        )}
      </View>

      {recentIssues.length === 0 ? (
        <GlassCard style={styles.emptyCard} padding={28}>
          <View style={styles.emptyContent}>
            <View style={styles.emptyIconCircle}>
              <Ionicons name="shield-outline" size={36} color={COLORS.primary} />
            </View>
            <Text style={styles.emptyTitle}>No Security Issues Reported</Text>
            <Text style={styles.emptySubtitle}>
              When you report incidents or suspicious events, they will appear here.
            </Text>
          </View>
        </GlassCard>
      ) : (
        <View style={styles.issuesList}>
          {recentIssues.map(item => {
            const badgeVariant = getBadgeVariant(item.status);
            const severityColor = getSeverityColor(item.severity);
            const formattedDate = item.createdAt
              ? new Date(item.createdAt).toLocaleDateString('en-US', { month: 'short', day: 'numeric' })
              : 'Recent';

            return (
              <TouchableOpacity
                key={item.id}
                activeOpacity={0.82}
                onPress={() =>
                  navigation.navigate('My Issues', {
                    screen: 'IssueDetails',
                    params: { incidentId: item.id },
                  })
                }
              >
                <GlassCard style={styles.issueCard} padding={16}>
                  <View style={styles.issueCardHeader}>
                    <View style={styles.issueTitleRow}>
                      <View style={[styles.severityDot, { backgroundColor: severityColor }]} />
                      <Text style={styles.issueTitle} numberOfLines={1}>
                        {item.title}
                      </Text>
                    </View>
                    <GlassBadge
                      label={item.status?.replace('_', ' ') || 'OPEN'}
                      variant={badgeVariant}
                      size="sm"
                    />
                  </View>

                  {item.description ? (
                    <Text style={styles.issueDescription} numberOfLines={2}>
                      {item.description}
                    </Text>
                  ) : null}

                  <View style={styles.issueMetaRow}>
                    <Text style={styles.issueIdText}>
                      #{item.id?.slice(0, 12) || 'INC-PENDING'}
                    </Text>
                    <Text style={styles.issueDateText}>{formattedDate}</Text>
                  </View>
                </GlassCard>
              </TouchableOpacity>
            );
          })}
        </View>
      )}
    </ScrollView>
  );
};

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: 'transparent',
  },
  contentContainer: {
    paddingHorizontal: 16,
    paddingTop: Platform.OS === 'ios' ? 56 : 40,
    paddingBottom: 110, // Ensure content scrolls above floating tab bar
  },
  centerContainer: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: COLORS.background,
  },
  loadingText: {
    marginTop: 12,
    fontSize: 14,
    color: COLORS.textSecondary,
    fontWeight: '500',
  },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginBottom: 20,
  },
  userInfo: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  avatar: {
    width: 44,
    height: 44,
    borderRadius: 22,
    backgroundColor: 'rgba(16, 185, 129, 0.15)',
    borderWidth: 1.5,
    borderColor: COLORS.primary,
    alignItems: 'center',
    justifyContent: 'center',
    marginRight: 12,
  },
  avatarText: {
    fontSize: 18,
    fontWeight: '800',
    color: COLORS.brightAccent,
  },
  greetingText: {
    fontSize: 13,
    color: COLORS.textSecondary,
    fontWeight: '500',
  },
  userNameText: {
    fontSize: 18,
    fontWeight: '700',
    color: COLORS.text,
    letterSpacing: -0.3,
  },
  bellButton: {
    width: 42,
    height: 42,
    borderRadius: 21,
    backgroundColor: COLORS.glassPrimary,
    borderWidth: 1,
    borderColor: COLORS.glassBorder,
    alignItems: 'center',
    justifyContent: 'center',
  },
  unreadBadge: {
    position: 'absolute',
    top: 4,
    right: 4,
    backgroundColor: COLORS.danger,
    borderRadius: 9,
    minWidth: 18,
    height: 18,
    alignItems: 'center',
    justifyContent: 'center',
    paddingHorizontal: 4,
    borderWidth: 1.5,
    borderColor: COLORS.background,
  },
  unreadBadgeText: {
    color: COLORS.white,
    fontSize: 10,
    fontWeight: '800',
  },
  shieldCard: {
    marginBottom: 24,
  },
  shieldRow: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  shieldIconContainer: {
    width: 48,
    height: 48,
    borderRadius: 24,
    backgroundColor: 'rgba(16, 185, 129, 0.15)',
    alignItems: 'center',
    justifyContent: 'center',
    marginRight: 14,
    borderWidth: 1,
    borderColor: COLORS.glassBorderGreen,
  },
  shieldTextContainer: {
    flex: 1,
  },
  shieldTitle: {
    fontSize: 16,
    fontWeight: '700',
    color: COLORS.text,
    marginBottom: 3,
  },
  shieldSubtitle: {
    fontSize: 13,
    color: COLORS.textSecondary,
    lineHeight: 18,
  },
  sectionHeader: {
    marginBottom: 12,
  },
  sectionHeaderWithAction: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginTop: 24,
    marginBottom: 14,
  },
  sectionTitle: {
    fontSize: 18,
    fontWeight: '700',
    color: COLORS.text,
    letterSpacing: -0.3,
  },
  seeAllText: {
    fontSize: 14,
    fontWeight: '600',
    color: COLORS.primary,
  },
  metricsGrid: {
    flexDirection: 'row',
    gap: 10,
    marginBottom: 20,
  },
  actionsContainer: {
    gap: 12,
  },
  reportButton: {
    width: '100%',
  },
  viewAllCard: {
    width: '100%',
  },
  viewAllRow: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  viewAllIconBox: {
    width: 34,
    height: 34,
    borderRadius: 10,
    backgroundColor: 'rgba(16, 185, 129, 0.12)',
    alignItems: 'center',
    justifyContent: 'center',
    marginRight: 12,
  },
  viewAllCardText: {
    fontSize: 15,
    fontWeight: '600',
    color: COLORS.text,
    flex: 1,
  },
  errorCard: {
    marginBottom: 16,
    borderColor: 'rgba(239, 68, 68, 0.35)',
    backgroundColor: 'rgba(239, 68, 68, 0.08)',
  },
  errorRow: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  errorCardText: {
    flex: 1,
    fontSize: 13,
    color: COLORS.danger,
    marginLeft: 8,
  },
  retryActionText: {
    fontSize: 13,
    fontWeight: '700',
    color: COLORS.danger,
    marginLeft: 8,
  },
  emptyCard: {
    alignItems: 'center',
  },
  emptyContent: {
    alignItems: 'center',
    paddingVertical: 10,
  },
  emptyIconCircle: {
    width: 64,
    height: 64,
    borderRadius: 32,
    backgroundColor: 'rgba(16, 185, 129, 0.10)',
    borderWidth: 1,
    borderColor: COLORS.glassBorderGreen,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: 14,
  },
  emptyTitle: {
    fontSize: 16,
    fontWeight: '700',
    color: COLORS.text,
    marginBottom: 6,
    textAlign: 'center',
  },
  emptySubtitle: {
    fontSize: 13,
    color: COLORS.textSecondary,
    textAlign: 'center',
    lineHeight: 18,
    maxWidth: 280,
  },
  issuesList: {
    gap: 12,
  },
  issueCard: {
    marginBottom: 0,
  },
  issueCardHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginBottom: 8,
  },
  issueTitleRow: {
    flexDirection: 'row',
    alignItems: 'center',
    flex: 1,
    marginRight: 10,
  },
  severityDot: {
    width: 8,
    height: 8,
    borderRadius: 4,
    marginRight: 8,
  },
  issueTitle: {
    fontSize: 15,
    fontWeight: '600',
    color: COLORS.text,
    flex: 1,
  },
  issueDescription: {
    fontSize: 13,
    color: COLORS.textSecondary,
    lineHeight: 18,
    marginBottom: 10,
  },
  issueMetaRow: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    borderTopWidth: 1,
    borderTopColor: COLORS.glassBorderSubtle,
    paddingTop: 8,
  },
  issueIdText: {
    fontSize: 12,
    color: COLORS.textMuted,
    fontFamily: Platform.OS === 'ios' ? 'Courier' : 'monospace',
    fontWeight: '500',
  },
  issueDateText: {
    fontSize: 12,
    color: COLORS.textMuted,
    fontWeight: '500',
  },
});
