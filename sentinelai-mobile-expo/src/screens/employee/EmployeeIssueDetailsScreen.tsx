import React, { useState, useEffect, useCallback } from 'react';
import {
  View,
  Text,
  StyleSheet,
  ScrollView,
  ActivityIndicator,
  TouchableOpacity,
  RefreshControl,
  Platform,
} from 'react-native';
import { useRoute, useNavigation, RouteProp } from '@react-navigation/native';
import { NativeStackNavigationProp } from '@react-navigation/native-stack';
import { Ionicons } from '@expo/vector-icons';
import api from '../../lib/api';
import { Incident } from '../../types';
import { EmployeeIssuesStackParamList } from '../../navigation/types';
import { SegmentedIncidentStatusBar } from '../../components/SegmentedIncidentStatusBar';
import { COLORS } from '../../theme/colors';
import { GlassCard, GlassBadge, GlassButton } from '../../components/glass';

type IssueDetailsRouteProp = RouteProp<EmployeeIssuesStackParamList, 'IssueDetails'>;
type IssueDetailsNavProp = NativeStackNavigationProp<EmployeeIssuesStackParamList, 'IssueDetails'>;

export const EmployeeIssueDetailsScreen = () => {
  const route = useRoute<IssueDetailsRouteProp>();
  const navigation = useNavigation<IssueDetailsNavProp>();
  const incidentId = route.params?.incidentId;

  const [incident, setIncident] = useState<Incident | null>(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [isForbidden, setIsForbidden] = useState(false);

  const fetchIncidentDetails = useCallback(async (isRefresh = false) => {
    if (!isRefresh) setLoading(true);
    setError(null);
    setIsForbidden(false);

    try {
      const res = await api.get(`/incidents/${incidentId}`);
      if (res.data && res.data.data) {
        setIncident(res.data.data);
      } else {
        setError('No incident details returned');
      }
    } catch (err: any) {
      const status = err.response?.status;
      if (status === 403) {
        setIsForbidden(true);
        setError(
          err.response?.data?.message ||
            'Access denied: You can only access incidents you reported.'
        );
      } else if (status === 404) {
        setError('Incident not found');
      } else {
        setError(err.response?.data?.message || err.message || 'Failed to fetch incident details');
      }
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, [incidentId]);

  useEffect(() => {
    if (!incidentId) {
      setError('No incident ID provided');
      setLoading(false);
      return;
    }
    fetchIncidentDetails(false);
  }, [incidentId, fetchIncidentDetails]);

  const onRefresh = () => {
    setRefreshing(true);
    fetchIncidentDetails(true);
  };

  const getBadgeVariant = (status?: string): 'success' | 'warning' | 'danger' | 'info' | 'neutral' => {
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

  if (loading && !refreshing) {
    return (
      <View style={styles.center}>
        <ActivityIndicator size="large" color={COLORS.primary} />
        <Text style={styles.loadingText}>Loading security details...</Text>
      </View>
    );
  }

  if (isForbidden) {
    return (
      <View style={styles.center}>
        <GlassCard style={styles.forbiddenCard} padding={24}>
          <View style={styles.forbiddenIconContainer}>
            <Ionicons name="shield-outline" size={40} color={COLORS.danger} />
          </View>
          <Text style={styles.forbiddenTitle}>Access Restricted</Text>
          <Text style={styles.forbiddenMessage}>
            {error || 'Access denied: You can only access incidents you reported.'}
          </Text>
          <Text style={styles.forbiddenSubtext}>
            SentinelAI enforces strict role-based access control. Employees are authorized to view only their own reported incidents.
          </Text>
          <GlassButton
            title="Return to My Issues"
            icon="arrow-back"
            iconPosition="left"
            variant="primary"
            onPress={() => navigation.goBack()}
            style={{ marginTop: 16 }}
          />
        </GlassCard>
      </View>
    );
  }

  if (error || !incident) {
    return (
      <View style={styles.center}>
        <GlassCard style={styles.errorCard} padding={24}>
          <Ionicons name="alert-circle-outline" size={40} color={COLORS.danger} />
          <Text style={styles.errorTitle}>Error Loading Incident</Text>
          <Text style={styles.errorMessage}>{error || 'Incident could not be loaded'}</Text>
          <GlassButton
            title="Go Back"
            variant="secondary"
            onPress={() => navigation.goBack()}
            style={{ marginTop: 16 }}
          />
        </GlassCard>
      </View>
    );
  }

  const reporterName = incident.reporter?.name
    ? (incident.reporter.email ? `${incident.reporter.name} (${incident.reporter.email})` : incident.reporter.name)
    : (incident.reporter?.email || incident.reporterId || 'Unavailable (Legacy Record)');

  const assigneeName = incident.assignee?.name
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
      {/* Header Glass Panel */}
      <GlassCard highlightGreen={true} style={styles.card} padding={18}>
        <View style={styles.headerTop}>
          <Text style={styles.incidentId}>#{incident.id?.slice(0, 16)}</Text>
          <View style={styles.badgeRow}>
            <GlassBadge
              label={incident.severity || 'MEDIUM'}
              variant={getSeverityBadgeVariant(incident.severity)}
              size="sm"
            />
            <GlassBadge
              label={incident.status?.replace('_', ' ') || 'OPEN'}
              variant={getBadgeVariant(incident.status)}
              size="sm"
            />
          </View>
        </View>

        <Text style={styles.title}>{incident.title}</Text>

        {incident.category ? (
          <View style={styles.categoryContainer}>
            <Ionicons name="pricetag-outline" size={14} color={COLORS.primary} style={{ marginRight: 6 }} />
            <Text style={styles.categoryText}>
              Category: <Text style={{ color: COLORS.text, fontWeight: '600' }}>{incident.category.replace(/_/g, ' ')}</Text>
            </Text>
          </View>
        ) : null}
      </GlassCard>

      {/* Dynamic Segmented Status Bar */}
      <SegmentedIncidentStatusBar status={incident.status} />

      {/* Description Glass Panel */}
      <GlassCard style={styles.card} padding={18}>
        <Text style={styles.sectionHeading}>Description</Text>
        <Text style={styles.description}>
          {incident.description || 'No detailed description provided.'}
        </Text>
      </GlassCard>

      {/* Details & Assignment Glass Panel */}
      <GlassCard style={styles.card} padding={18}>
        <Text style={styles.sectionHeading}>Incident Information</Text>

        <View style={styles.infoRow}>
          <Text style={styles.infoLabel}>Reported By</Text>
          <Text style={styles.infoValue}>{reporterName}</Text>
        </View>

        <View style={styles.infoRow}>
          <Text style={styles.infoLabel}>Assigned Solver</Text>
          <Text style={styles.infoValue}>{assigneeName}</Text>
        </View>

        {incident.priority ? (
          <View style={styles.infoRow}>
            <Text style={styles.infoLabel}>Priority</Text>
            <Text style={styles.infoValue}>{incident.priority}</Text>
          </View>
        ) : null}

        <View style={styles.infoRow}>
          <Text style={styles.infoLabel}>Reported On</Text>
          <Text style={styles.infoValue}>
            {incident.createdAt ? new Date(incident.createdAt).toLocaleString() : 'N/A'}
          </Text>
        </View>

        {incident.updatedAt ? (
          <View style={styles.infoRow}>
            <Text style={styles.infoLabel}>Last Updated</Text>
            <Text style={styles.infoValue}>
              {new Date(incident.updatedAt).toLocaleString()}
            </Text>
          </View>
        ) : null}

        {incident.resolvedAt ? (
          <View style={styles.infoRow}>
            <Text style={styles.infoLabel}>Resolved At</Text>
            <Text style={styles.infoValue}>
              {new Date(incident.resolvedAt).toLocaleString()}
            </Text>
          </View>
        ) : null}
      </GlassCard>

      {/* Timeline Section */}
      {incident.timeline && incident.timeline.length > 0 && (
        <GlassCard style={styles.card} padding={18}>
          <Text style={styles.sectionHeading}>Activity Timeline</Text>
          <View style={styles.timelineList}>
            {incident.timeline.map((event, index) => (
              <View key={event.id || index} style={styles.timelineItem}>
                <View style={styles.timelineDot} />
                <View style={styles.timelineContent}>
                  <Text style={styles.timelineTitle}>{event.title}</Text>
                  {event.description ? (
                    <Text style={styles.timelineDesc}>{event.description}</Text>
                  ) : null}
                  <Text style={styles.timelineTime}>
                    {event.timestamp ? new Date(event.timestamp).toLocaleString() : ''}
                    {event.user ? ` • by ${event.user}` : ''}
                  </Text>
                </View>
              </View>
            ))}
          </View>
        </GlassCard>
      )}

      {/* Resolution Notes Section */}
      {incident.notes && incident.notes.length > 0 && (
        <GlassCard style={styles.card} padding={18}>
          <Text style={styles.sectionHeading}>Resolution Notes</Text>
          <View style={styles.notesList}>
            {incident.notes.map((note, index) => (
              <View key={note.id || index} style={styles.noteItem}>
                <View style={styles.noteHeader}>
                  <Text style={styles.noteAuthor}>
                    {note.author?.name || 'Security Analyst'}
                  </Text>
                  <Text style={styles.noteDate}>
                    {note.createdAt ? new Date(note.createdAt).toLocaleDateString() : ''}
                  </Text>
                </View>
                <Text style={styles.noteContent}>{note.content}</Text>
              </View>
            ))}
          </View>
        </GlassCard>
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
    padding: 24,
  },
  loadingText: {
    marginTop: 12,
    fontSize: 14,
    color: COLORS.textSecondary,
    fontWeight: '500',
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
    marginBottom: 8,
  },
  categoryContainer: {
    flexDirection: 'row',
    alignItems: 'center',
    marginTop: 4,
  },
  categoryText: {
    fontSize: 13,
    color: COLORS.textSecondary,
    textTransform: 'capitalize',
  },
  sectionHeading: {
    fontSize: 15,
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
  infoRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    paddingVertical: 10,
    borderBottomWidth: 1,
    borderBottomColor: COLORS.glassBorderSubtle,
  },
  infoLabel: {
    fontSize: 13,
    color: COLORS.textMuted,
    fontWeight: '500',
  },
  infoValue: {
    fontSize: 13,
    color: COLORS.text,
    fontWeight: '600',
  },
  timelineList: {
    paddingLeft: 4,
  },
  timelineItem: {
    flexDirection: 'row',
    marginBottom: 16,
  },
  timelineDot: {
    width: 8,
    height: 8,
    borderRadius: 4,
    backgroundColor: COLORS.primary,
    marginTop: 6,
    marginRight: 12,
  },
  timelineContent: {
    flex: 1,
  },
  timelineTitle: {
    fontSize: 14,
    fontWeight: '600',
    color: COLORS.text,
    marginBottom: 2,
  },
  timelineDesc: {
    fontSize: 13,
    color: COLORS.textSecondary,
    marginBottom: 4,
    lineHeight: 18,
  },
  timelineTime: {
    fontSize: 11,
    color: COLORS.textMuted,
  },
  notesList: {
    gap: 12,
  },
  noteItem: {
    backgroundColor: COLORS.glassSecondary,
    borderWidth: 1,
    borderColor: COLORS.glassBorderSubtle,
    borderRadius: 12,
    padding: 12,
  },
  noteHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    marginBottom: 6,
  },
  noteAuthor: {
    fontSize: 13,
    fontWeight: '600',
    color: COLORS.brightAccent,
  },
  noteDate: {
    fontSize: 11,
    color: COLORS.textMuted,
  },
  noteContent: {
    fontSize: 13,
    color: COLORS.textSecondary,
    lineHeight: 19,
  },
  forbiddenCard: {
    alignItems: 'center',
    borderColor: 'rgba(239, 68, 68, 0.35)',
    backgroundColor: 'rgba(239, 68, 68, 0.08)',
  },
  forbiddenIconContainer: {
    width: 64,
    height: 64,
    borderRadius: 32,
    backgroundColor: 'rgba(239, 68, 68, 0.15)',
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: 16,
  },
  forbiddenTitle: {
    fontSize: 18,
    fontWeight: '700',
    color: COLORS.text,
    marginBottom: 8,
  },
  forbiddenMessage: {
    fontSize: 14,
    color: COLORS.danger,
    textAlign: 'center',
    marginBottom: 8,
  },
  forbiddenSubtext: {
    fontSize: 12,
    color: COLORS.textMuted,
    textAlign: 'center',
    lineHeight: 17,
  },
  errorCard: {
    alignItems: 'center',
    borderColor: 'rgba(239, 68, 68, 0.35)',
    backgroundColor: 'rgba(239, 68, 68, 0.08)',
  },
  errorTitle: {
    fontSize: 16,
    fontWeight: '700',
    color: COLORS.text,
    marginVertical: 8,
  },
  errorMessage: {
    fontSize: 13,
    color: COLORS.danger,
    textAlign: 'center',
  },
});
