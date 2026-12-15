import React, { useState, useEffect } from 'react';
import { View, Text, StyleSheet, ScrollView, ActivityIndicator } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import api from '../../lib/api';
import { COLORS } from '../../theme/colors';
import { GlassCard, GlassBadge } from '../../components/glass';

export interface KpiMetricResponse {
  id: string;
  label: string;
  value: string;
  previousValue: string;
  trend: 'up' | 'down' | 'stable';
  trendValue: string;
  description: string;
  color?: string;
}

export interface RecentActivityItemResponse {
  timestamp: string;
  event: string;
  type: string;
}

export const SolverDashboardScreen = () => {
  const [kpis, setKpis] = useState<KpiMetricResponse[]>([]);
  const [recentActivity, setRecentActivity] = useState<RecentActivityItemResponse[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const fetchDashboardData = async () => {
      try {
        setLoading(true);
        const [kpiRes, activityRes] = await Promise.all([
          api.get('/dashboard/kpis'),
          api.get('/dashboard/recent-activity')
        ]);
        
        if (kpiRes.data && kpiRes.data.data) {
          setKpis(kpiRes.data.data);
        }
        if (activityRes.data && activityRes.data.data) {
          setRecentActivity(activityRes.data.data);
        }
        setError(null);
      } catch (err: any) {
        setError(err.message || 'Failed to fetch dashboard data');
      } finally {
        setLoading(false);
      }
    };

    fetchDashboardData();
  }, []);

  if (loading) {
    return (
      <View style={styles.center}>
        <ActivityIndicator size="large" color={COLORS.primary} />
        <Text style={styles.loadingText}>Connecting to SOC Incident Center...</Text>
      </View>
    );
  }

  if (error) {
    return (
      <View style={styles.center}>
        <GlassCard style={styles.errorCard} padding={24}>
          <Ionicons name="alert-circle-outline" size={44} color={COLORS.danger} />
          <Text style={styles.errorText}>{error}</Text>
        </GlassCard>
      </View>
    );
  }

  return (
    <ScrollView style={styles.container} contentContainerStyle={styles.contentContainer} showsVerticalScrollIndicator={false}>
      {/* Header Banner */}
      <GlassCard highlightGreen={true} style={styles.headerCard} padding={18}>
        <View style={styles.headerRow}>
          <View style={styles.headerIconCircle}>
            <Ionicons name="speedometer" size={26} color={COLORS.primary} />
          </View>
          <View style={styles.headerTextContainer}>
            <Text style={styles.headerTitle}>SOC Incident Center</Text>
            <Text style={styles.headerSubtitle}>Real-time triage, threat containment & response</Text>
          </View>
        </View>
      </GlassCard>
      
      {/* Section Header */}
      <View style={styles.sectionHeader}>
        <Ionicons name="stats-chart-outline" size={18} color={COLORS.primary} style={{ marginRight: 8 }} />
        <Text style={styles.sectionTitle}>Key Operational Metrics</Text>
      </View>

      {kpis.length === 0 ? (
        <GlassCard style={styles.emptyCard} padding={20}>
          <Text style={styles.emptyText}>No metrics available at the moment.</Text>
        </GlassCard>
      ) : (
        <View style={styles.kpiGrid}>
          {kpis.map((kpi) => (
            <GlassCard key={kpi.id} style={styles.kpiCard} padding={16}>
              <Text style={styles.kpiLabel} numberOfLines={1}>{kpi.label}</Text>
              <Text style={styles.kpiValue}>{kpi.value}</Text>
              <View style={styles.kpiTrendContainer}>
                <Ionicons 
                  name={kpi.trend === 'up' ? 'arrow-up' : (kpi.trend === 'down' ? 'arrow-down' : 'remove')} 
                  size={13} 
                  color={kpi.trend === 'up' ? COLORS.danger : (kpi.trend === 'down' ? COLORS.primary : COLORS.textMuted)} 
                  style={{ marginRight: 4 }}
                />
                <Text style={[
                  styles.kpiTrend, 
                  kpi.trend === 'up' ? styles.trendUp : (kpi.trend === 'down' ? styles.trendDown : styles.trendStable)
                ]}>
                  {kpi.trendValue}
                </Text>
              </View>
            </GlassCard>
          ))}
        </View>
      )}

      {/* Recent Activity */}
      <View style={[styles.sectionHeader, { marginTop: 24 }]}>
        <Ionicons name="pulse-outline" size={18} color={COLORS.primary} style={{ marginRight: 8 }} />
        <Text style={styles.sectionTitle}>Security Activity Feed</Text>
      </View>

      {recentActivity.length === 0 ? (
        <GlassCard style={styles.emptyCard} padding={20}>
          <Text style={styles.emptyText}>No recent security activity logged.</Text>
        </GlassCard>
      ) : (
        <View style={styles.activityContainer}>
          {recentActivity.map((activity, index) => {
            let iconName: keyof typeof Ionicons.glyphMap = 'notifications-outline';
            let iconColor = COLORS.primary;

            if (activity.type === 'Alert' || activity.type === 'Incident') {
              iconName = 'alert-circle-outline';
              iconColor = COLORS.danger;
            } else if (activity.type === 'Update') {
              iconName = 'sync-outline';
              iconColor = COLORS.info;
            } else if (activity.type === 'Resolution') {
              iconName = 'checkmark-circle-outline';
              iconColor = COLORS.primary;
            }

            return (
              <GlassCard key={index} style={styles.activityItem} padding={14}>
                <View style={styles.activityRow}>
                  <View style={[styles.activityIconCircle, { backgroundColor: 'rgba(255, 255, 255, 0.06)' }]}>
                    <Ionicons name={iconName} size={20} color={iconColor} />
                  </View>
                  <View style={styles.activityContent}>
                    <View style={styles.activityTopRow}>
                      <GlassBadge label={activity.type} variant="neutral" size="sm" />
                      <Text style={styles.activityTime}>
                        {new Date(activity.timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}
                      </Text>
                    </View>
                    <Text style={styles.activityEvent} numberOfLines={2}>{activity.event}</Text>
                  </View>
                </View>
              </GlassCard>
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
    padding: 16,
    paddingBottom: 110,
  },
  center: { 
    flex: 1, 
    justifyContent: 'center', 
    alignItems: 'center',
    backgroundColor: COLORS.background,
    padding: 24,
  },
  loadingText: { 
    marginTop: 12, 
    color: COLORS.textSecondary,
    fontSize: 14,
    fontWeight: '500'
  },
  errorCard: {
    alignItems: 'center',
    width: '100%',
    borderColor: 'rgba(239, 68, 68, 0.35)',
    backgroundColor: 'rgba(239, 68, 68, 0.08)',
  },
  errorText: { 
    color: COLORS.danger, 
    fontSize: 15, 
    textAlign: 'center', 
    marginTop: 12,
    fontWeight: '600',
  },
  headerCard: {
    marginBottom: 20,
  },
  headerRow: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  headerIconCircle: {
    width: 48,
    height: 48,
    borderRadius: 24,
    backgroundColor: 'rgba(16, 185, 129, 0.15)',
    borderWidth: 1,
    borderColor: COLORS.glassBorderGreen,
    alignItems: 'center',
    justifyContent: 'center',
    marginRight: 14,
  },
  headerTextContainer: {
    flex: 1,
  },
  headerTitle: {
    fontSize: 18,
    fontWeight: '800',
    color: COLORS.text,
    letterSpacing: -0.3,
  },
  headerSubtitle: {
    fontSize: 13,
    color: COLORS.textSecondary,
    marginTop: 2,
  },
  sectionHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    marginBottom: 12,
  },
  sectionTitle: {
    fontSize: 16,
    fontWeight: '700',
    color: COLORS.text,
    letterSpacing: -0.2,
  },
  emptyCard: {
    alignItems: 'center',
    justifyContent: 'center',
  },
  emptyText: {
    color: COLORS.textSecondary,
    fontSize: 13,
  },
  kpiGrid: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 12,
  },
  kpiCard: {
    width: '48%',
    flexGrow: 1,
  },
  kpiLabel: {
    fontSize: 12,
    fontWeight: '600',
    color: COLORS.textSecondary,
    marginBottom: 6,
  },
  kpiValue: {
    fontSize: 24,
    fontWeight: '800',
    color: COLORS.text,
    letterSpacing: -0.5,
  },
  kpiTrendContainer: {
    flexDirection: 'row',
    alignItems: 'center',
    marginTop: 6,
  },
  kpiTrend: {
    fontSize: 12,
    fontWeight: '600',
  },
  trendUp: {
    color: COLORS.danger,
  },
  trendDown: {
    color: COLORS.primary,
  },
  trendStable: {
    color: COLORS.textMuted,
  },
  activityContainer: {
    gap: 10,
  },
  activityItem: {
    width: '100%',
  },
  activityRow: {
    flexDirection: 'row',
    alignItems: 'flex-start',
  },
  activityIconCircle: {
    width: 36,
    height: 36,
    borderRadius: 18,
    alignItems: 'center',
    justifyContent: 'center',
    marginRight: 12,
    borderWidth: 1,
    borderColor: 'rgba(255, 255, 255, 0.10)',
  },
  activityContent: {
    flex: 1,
  },
  activityTopRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 4,
  },
  activityTime: {
    fontSize: 11,
    color: COLORS.textMuted,
  },
  activityEvent: {
    fontSize: 13,
    color: COLORS.textSecondary,
    lineHeight: 18,
  },
});
