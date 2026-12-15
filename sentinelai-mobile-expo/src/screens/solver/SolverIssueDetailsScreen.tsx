import React, { useState, useCallback } from 'react';
import { View, Text, StyleSheet, ScrollView, ActivityIndicator, TouchableOpacity, Alert, Platform, RefreshControl } from 'react-native';
import { useRoute, useNavigation, useFocusEffect } from '@react-navigation/native';
import { Ionicons } from '@expo/vector-icons';
import api from '../../lib/api';
import { Incident } from '../../types';
import { SegmentedIncidentStatusBar } from '../../components/SegmentedIncidentStatusBar';
import { COLORS } from '../../theme/colors';
import { GlassCard, GlassBadge, GlassButton } from '../../components/glass';

export const SolverIssueDetailsScreen = () => {
  const route = useRoute<any>();
  const navigation = useNavigation<any>();
  const incidentId = route.params?.incidentId;
  
  const [incident, setIncident] = useState<Incident | null>(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [actionLoading, setActionLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const fetchIncidentDetails = useCallback(async (isRefresh = false) => {
    if (!incidentId) {
      setError('No incident ID provided');
      setLoading(false);
      return;
    }
    try {
      if (!isRefresh) setLoading(true);
      setError(null);
      const res = await api.get(`/incidents/${incidentId}`);
      if (res.data && res.data.data) {
        setIncident(res.data.data);
      }
    } catch (err: any) {
      setError(err.response?.data?.message || err.message || 'Failed to fetch incident details');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [incidentId]);

  useFocusEffect(
    useCallback(() => {
      fetchIncidentDetails(false);
    }, [fetchIncidentDetails])
  );

  const onRefresh = () => {
    setRefreshing(true);
    fetchIncidentDetails(true);
  };

  const handleStatusUpdate = async (newStatus: string) => {
    try {
      setActionLoading(true);
      await api.patch(`/incidents/${incidentId}/status`, { status: newStatus });
      await fetchIncidentDetails();
    } catch (err: any) {
      Alert.alert('Update Error', err.message || 'Failed to update incident status');
    } finally {
      setActionLoading(false);
    }
  };

  if (loading && !refreshing) {
    return (
      <View style={styles.center}>
        <ActivityIndicator size="large" color={COLORS.primary} />
        <Text style={styles.loadingText}>Retrieving incident investigation...</Text>
      </View>
    );
  }

  if (error || !incident) {
    return (
      <View style={styles.center}>
        <GlassCard style={styles.errorCard} padding={24}>
          <Ionicons name="alert-circle-outline" size={40} color={COLORS.danger} />
          <Text style={styles.errorTitle}>Incident Not Found</Text>
          <Text style={styles.errorText}>{error || 'Incident could not be loaded'}</Text>
          <GlassButton
            title="Go Back"
            variant="secondary"
            onPress={() => navigation.goBack()}
            style={{ marginTop: 14 }}
          />
        </GlassCard>
      </View>
    );
  }

  const getStatusBadgeVariant = (status?: string): 'success' | 'warning' | 'danger' | 'info' | 'neutral' => {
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

  const getSeverityBadgeVariant = (severity?: string): 'danger' | 'warning' | 'success' | 'info' => {
    switch (severity?.toLowerCase()) {
      case 'critical':
      case 'high':
        return 'danger';
      case 'medium':
        return 'warning';
      case 'low':
        return 'success';
      default:
        return 'info';
    }
  };

  const reporterDisplay = incident.reporter?.name
    ? (incident.reporter.email ? `${incident.reporter.name} (${incident.reporter.email})` : incident.reporter.name)
    : (incident.reporter?.email || incident.reporterId || 'Unavailable (Legacy Record)');

  const assigneeDisplay = incident.assignee?.name
    ? (incident.assignee.email ? `${incident.assignee.name} (${incident.assignee.email})` : incident.assignee.name)
    : (incident.assignee?.email || incident.assigneeId || 'Unassigned');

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
      {/* Header Glass Card */}
      <GlassCard highlightGreen={true} style={styles.card} padding={18}>
        <View style={styles.headerTop}>
          <Text style={styles.incidentId}>#{incident.id?.slice(0, 16)}</Text>
          <View style={styles.badgeRow}>
            <GlassBadge label={incident.severity || 'MEDIUM'} variant={getSeverityBadgeVariant(incident.severity)} size="sm" />
            <GlassBadge label={incident.status?.replace('_', ' ') || 'OPEN'} variant={getStatusBadgeVariant(incident.status)} size="sm" />
          </View>
        </View>

        <Text style={styles.title}>{incident.title}</Text>
      </GlassCard>

      {/* Dynamic Segmented Status Bar */}
      <SegmentedIncidentStatusBar
        status={incident.status}
        interactive={true}
        disabled={actionLoading}
        onStatusPress={(targetStatus) => {
          const current = (incident.status || '').toLowerCase();
          const target = targetStatus.toLowerCase();
          if (target === current) return;
          if (
            ((current === 'open' || current === 'assigned') && target === 'in_progress') ||
            (current === 'in_progress' && target === 'resolved') ||
            (current === 'resolved' && target === 'closed')
          ) {
            handleStatusUpdate(target);
          }
        }}
      />

      {/* Phishing & IOC Investigation Button */}
      <TouchableOpacity
        activeOpacity={0.82}
        onPress={() => navigation.navigate('IocInvestigation', { incidentId: incident.id })}
      >
        <GlassCard highlightGreen={true} style={styles.iocCard} padding={16}>
          <View style={styles.iocRow}>
            <View style={styles.iocIconBadge}>
              <Ionicons name="scan-circle" size={24} color={COLORS.brightAccent} />
            </View>
            <View style={styles.iocTextContainer}>
              <Text style={styles.iocButtonTitle}>Analyze Phishing / Suspicious URL</Text>
              <Text style={styles.iocButtonSubtitle}>
                Automated threat evidence, VirusTotal heuristics & AI verdict
              </Text>
            </View>
            <Ionicons name="chevron-forward" size={20} color={COLORS.primary} />
          </View>
        </GlassCard>
      </TouchableOpacity>

      {/* Description Panel */}
      <GlassCard style={styles.card} padding={18}>
        <Text style={styles.sectionTitle}>Incident Evidence & Context</Text>
        <Text style={styles.description}>{incident.description || 'No detailed description provided.'}</Text>
      </GlassCard>

      {/* Investigation Details */}
      <GlassCard style={styles.card} padding={18}>
        <Text style={styles.sectionTitle}>Audit & Assignment Details</Text>
        <View style={styles.detailRow}>
          <Text style={styles.detailLabel}>Incident ID</Text>
          <Text style={styles.detailValue}>#{incident.id}</Text>
        </View>
        <View style={styles.detailRow}>
          <Text style={styles.detailLabel}>Created</Text>
          <Text style={styles.detailValue}>{new Date(incident.createdAt).toLocaleString()}</Text>
        </View>
        <View style={styles.detailRow}>
          <Text style={styles.detailLabel}>Reported By</Text>
          <Text style={styles.detailValue}>{reporterDisplay}</Text>
        </View>
        {(incident.reporter?.id || incident.reporterId) ? (
          <View style={styles.detailRow}>
            <Text style={styles.detailLabel}>Reporter ID</Text>
            <Text style={styles.detailValue}>{incident.reporter?.id || incident.reporterId}</Text>
          </View>
        ) : null}
        <View style={styles.detailRow}>
          <Text style={styles.detailLabel}>Assignee</Text>
          <Text style={styles.detailValue}>{assigneeDisplay}</Text>
        </View>
      </GlassCard>

      {/* Lifecycle Transition Actions */}
      <View style={styles.actionsContainer}>
        {(incident.status.toLowerCase() === 'open' || incident.status.toLowerCase() === 'assigned') && (
          <GlassButton
            title="Start Investigation (In Progress)"
            icon="play-circle-outline"
            iconPosition="left"
            variant="primary"
            size="lg"
            loading={actionLoading}
            onPress={() => handleStatusUpdate('in_progress')}
          />
        )}

        {incident.status.toLowerCase() === 'in_progress' && (
          <GlassButton
            title="Mark Incident Resolved"
            icon="checkmark-circle-outline"
            iconPosition="left"
            variant="primary"
            size="lg"
            loading={actionLoading}
            onPress={() => handleStatusUpdate('resolved')}
          />
        )}

        {incident.status.toLowerCase() === 'resolved' && (
          <GlassButton
            title="Close & Archive Incident"
            icon="lock-closed-outline"
            iconPosition="left"
            variant="secondary"
            size="lg"
            loading={actionLoading}
            onPress={() => handleStatusUpdate('closed')}
          />
        )}
      </View>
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
  },
  card: {
    marginBottom: 16,
  },
  headerTop: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 10,
  },
  incidentId: {
    fontSize: 13,
    color: COLORS.textMuted,
    fontFamily: Platform.OS === 'ios' ? 'Courier' : 'monospace',
    fontWeight: '600',
  },
  badgeRow: {
    flexDirection: 'row',
    gap: 6,
  },
  title: {
    fontSize: 18,
    fontWeight: '700',
    color: COLORS.text,
    lineHeight: 24,
  },
  iocCard: {
    marginBottom: 16,
  },
  iocRow: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  iocIconBadge: {
    width: 44,
    height: 44,
    borderRadius: 22,
    backgroundColor: 'rgba(16, 185, 129, 0.15)',
    borderWidth: 1,
    borderColor: COLORS.glassBorderGreen,
    alignItems: 'center',
    justifyContent: 'center',
    marginRight: 12,
  },
  iocTextContainer: {
    flex: 1,
    marginRight: 8,
  },
  iocButtonTitle: {
    fontSize: 15,
    fontWeight: '700',
    color: COLORS.brightAccent,
  },
  iocButtonSubtitle: {
    fontSize: 12,
    color: COLORS.textSecondary,
    marginTop: 2,
    lineHeight: 16,
  },
  sectionTitle: {
    fontSize: 14,
    fontWeight: '700',
    color: COLORS.text,
    letterSpacing: 0.3,
    marginBottom: 12,
    textTransform: 'uppercase',
  },
  description: {
    fontSize: 14,
    color: COLORS.textSecondary,
    lineHeight: 22,
  },
  detailRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    paddingVertical: 9,
    borderBottomWidth: 1,
    borderBottomColor: COLORS.glassBorderSubtle,
  },
  detailLabel: {
    fontSize: 13,
    color: COLORS.textMuted,
    fontWeight: '500',
  },
  detailValue: {
    fontSize: 13,
    color: COLORS.text,
    fontWeight: '600',
    flexShrink: 1,
    textAlign: 'right',
    marginLeft: 12,
  },
  actionsContainer: {
    marginTop: 8,
    marginBottom: 20,
    gap: 12,
  },
  errorCard: {
    alignItems: 'center',
    borderColor: 'rgba(239, 68, 68, 0.35)',
    backgroundColor: 'rgba(239, 68, 68, 0.08)',
    width: '100%',
  },
  errorTitle: {
    fontSize: 16,
    fontWeight: '700',
    color: COLORS.text,
    marginTop: 8,
  },
  errorText: {
    fontSize: 13,
    color: COLORS.danger,
    textAlign: 'center',
    marginTop: 4,
  },
});
