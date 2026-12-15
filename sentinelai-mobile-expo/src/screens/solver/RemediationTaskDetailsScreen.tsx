import React, { useState, useEffect } from 'react';
import {
  View,
  Text,
  StyleSheet,
  ScrollView,
  ActivityIndicator,
  TouchableOpacity,
  Modal,
  TextInput,
  Alert,
  Platform,
} from 'react-native';
import { useRoute, useNavigation } from '@react-navigation/native';
import { Ionicons } from '@expo/vector-icons';
import { RemediationTask, RemediationTimelineEvent } from '../../types';
import remediationService from '../../api/remediation';
import { COLORS } from '../../theme/colors';
import { GlassCard, GlassBadge, GlassButton } from '../../components/glass';

export const RemediationTaskDetailsScreen = () => {
  const route = useRoute<any>();
  const navigation = useNavigation<any>();
  const taskId = route.params?.taskId || route.params?.id;

  const [task, setTask] = useState<RemediationTask | null>(null);
  const [loading, setLoading] = useState(true);
  const [actionLoading, setActionLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  // Resolve Modal State
  const [resolveModalVisible, setResolveModalVisible] = useState(false);
  const [resolutionSummary, setResolutionSummary] = useState('');

  const fetchTaskDetails = async () => {
    if (!taskId) {
      setError('No task ID provided');
      setLoading(false);
      return;
    }
    try {
      setLoading(true);
      setError(null);
      const data = await remediationService.getRemediationTask(taskId);
      setTask(data);
    } catch (err: any) {
      setError(err.response?.data?.message || err.message || 'Failed to fetch task details');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchTaskDetails();
  }, [taskId]);

  const handleStartWork = async () => {
    if (!task) return;
    try {
      setActionLoading(true);
      await remediationService.startWork(task.id || task.taskId);
      await fetchTaskDetails();
    } catch (err: any) {
      Alert.alert('Action Failed', err.response?.data?.message || err.message);
    } finally {
      setActionLoading(false);
    }
  };

  const handleResolve = async () => {
    if (!task) return;
    if (!resolutionSummary.trim()) {
      Alert.alert('Validation Error', 'Please provide a resolution summary describing your fix.');
      return;
    }
    try {
      setActionLoading(true);
      await remediationService.resolveTask(task.id || task.taskId, resolutionSummary.trim());
      setResolveModalVisible(false);
      setResolutionSummary('');
      await fetchTaskDetails();
    } catch (err: any) {
      Alert.alert('Resolution Failed', err.response?.data?.message || err.message);
    } finally {
      setActionLoading(false);
    }
  };

  if (loading) {
    return (
      <View style={styles.center}>
        <ActivityIndicator size="large" color={COLORS.primary} />
        <Text style={styles.loadingText}>Loading remediation task...</Text>
      </View>
    );
  }

  if (error || !task) {
    return (
      <View style={styles.center}>
        <GlassCard style={styles.errorCard} padding={24}>
          <Ionicons name="alert-circle-outline" size={48} color={COLORS.danger} />
          <Text style={styles.errorText}>{error || 'Remediation task not found'}</Text>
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

  const isOverdue = (t: RemediationTask) => {
    if (!t.dueDate) return false;
    if (t.status === 'RESOLVED' || t.status === 'VERIFIED' || t.status === 'CLOSED') return false;
    return new Date(t.dueDate).getTime() < Date.now();
  };

  const getPriorityBadgeVariant = (priority?: string): 'danger' | 'warning' | 'success' | 'info' => {
    switch (priority?.toLowerCase()) {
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

  const getStatusBadgeVariant = (status?: string): 'success' | 'warning' | 'danger' | 'info' | 'neutral' => {
    switch (status?.toLowerCase()) {
      case 'open':
        return 'danger';
      case 'in_progress':
        return 'warning';
      case 'resolved':
      case 'verified':
      case 'closed':
        return 'success';
      default:
        return 'neutral';
    }
  };

  return (
    <ScrollView style={styles.container} contentContainerStyle={styles.scrollContent} showsVerticalScrollIndicator={false}>
      {/* Header Card */}
      <GlassCard highlightGreen={true} style={styles.card} padding={18}>
        <View style={styles.sourceTagRow}>
          <View style={styles.sourceBadge}>
            <Ionicons name="shield-checkmark" size={13} color={COLORS.brightAccent} style={{ marginRight: 4 }} />
            <Text style={styles.sourceBadgeText}>
              {task.sourceEntityType?.replace('_', ' ') || 'REMEDIATION'}
            </Text>
          </View>
          <Text style={styles.sourceIdText}>#{task.sourceEntityId || task.taskId}</Text>
        </View>

        <Text style={styles.title}>{task.title}</Text>

        <View style={styles.badgesContainer}>
          <GlassBadge label={task.status || 'ASSIGNED'} variant={getStatusBadgeVariant(task.status)} size="sm" />
          <GlassBadge label={task.priority?.toUpperCase() || 'MEDIUM'} variant={getPriorityBadgeVariant(task.priority)} size="sm" />
        </View>
      </GlassCard>

      {/* Description */}
      <GlassCard style={styles.card} padding={18}>
        <Text style={styles.sectionTitle}>Remediation Steps & Scope</Text>
        <Text style={styles.descriptionText}>
          {task.description || 'No detailed remediation steps provided.'}
        </Text>
      </GlassCard>

      {/* Metadata Overview */}
      <GlassCard style={styles.card} padding={18}>
        <Text style={styles.sectionTitle}>Task Information</Text>
        
        <View style={styles.detailRow}>
          <Text style={styles.detailLabel}>Task ID</Text>
          <Text style={styles.detailValueBold}>#{task.taskId || task.id}</Text>
        </View>

        <View style={styles.detailRow}>
          <Text style={styles.detailLabel}>Assigned By</Text>
          <Text style={styles.detailValue}>{task.assignedBy?.name || task.assignedByUserId || 'Security Admin'}</Text>
        </View>

        <View style={styles.detailRow}>
          <Text style={styles.detailLabel}>Assignee</Text>
          <Text style={styles.detailValue}>{task.assignee?.name || 'You (Assigned)'}</Text>
        </View>

        <View style={styles.detailRow}>
          <Text style={styles.detailLabel}>Deadline</Text>
          <Text style={[styles.detailValue, isOverdue(task) && styles.overdueText]}>
            {task.dueDate ? new Date(task.dueDate).toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' }) : 'No deadline'}
            {isOverdue(task) ? ' (Overdue)' : ''}
          </Text>
        </View>

        <View style={styles.detailRow}>
          <Text style={styles.detailLabel}>Created</Text>
          <Text style={styles.detailValue}>
            {new Date(task.createdAt).toLocaleString(undefined, { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' })}
          </Text>
        </View>
      </GlassCard>

      {/* Resolution Information */}
      {(task.status === 'RESOLVED' || task.status === 'VERIFIED' || task.status === 'CLOSED' || task.resolutionSummary) && (
        <GlassCard highlightGreen={true} style={styles.card} padding={18}>
          <View style={styles.cardHeaderRow}>
            <Ionicons name="checkmark-done-circle" size={20} color={COLORS.primary} style={{ marginRight: 6 }} />
            <Text style={styles.sectionTitle}>Resolution Summary</Text>
          </View>
          <Text style={styles.resolutionText}>
            {task.resolutionSummary || 'Resolution details recorded.'}
          </Text>
          {task.resolvedAt && (
            <Text style={styles.timestampSub}>
              Resolved on: {new Date(task.resolvedAt).toLocaleString()}
            </Text>
          )}
        </GlassCard>
      )}

      {/* Verification Information */}
      {(task.status === 'VERIFIED' || task.status === 'CLOSED' || task.verificationNotes) && (
        <GlassCard style={styles.card} padding={18}>
          <View style={styles.cardHeaderRow}>
            <Ionicons name="shield-checkmark" size={20} color={COLORS.brightAccent} style={{ marginRight: 6 }} />
            <Text style={styles.sectionTitle}>Verification Notes</Text>
          </View>
          <Text style={styles.resolutionText}>
            {task.verificationNotes || 'Verified by security authority.'}
          </Text>
          {task.verifiedAt && (
            <Text style={styles.timestampSub}>
              Verified by: {task.verifiedBy?.name || task.verifiedByUserId || 'Admin'} on {new Date(task.verifiedAt).toLocaleString()}
            </Text>
          )}
        </GlassCard>
      )}

      {/* Timeline */}
      {task.timeline && task.timeline.length > 0 && (
        <GlassCard style={styles.card} padding={18}>
          <Text style={styles.sectionTitle}>Audit Timeline</Text>
          {task.timeline.map((event: RemediationTimelineEvent, index: number) => (
            <View key={event.id || index} style={styles.timelineItem}>
              <View style={styles.timelineDot} />
              <View style={styles.timelineContent}>
                <Text style={styles.timelineTitle}>{event.action || event.title || 'Update'}</Text>
                <Text style={styles.timelineNote}>{event.note || event.description || ''}</Text>
                <Text style={styles.timelineTimestamp}>
                  {event.timestamp ? new Date(event.timestamp).toLocaleString() : ''}
                </Text>
              </View>
            </View>
          ))}
        </GlassCard>
      )}

      {/* Actions */}
      <View style={styles.actionsContainer}>
        {task.status === 'OPEN' && (
          <GlassButton
            title="Acknowledge & Start Work"
            variant="primary"
            icon="play-circle-outline"
            iconPosition="left"
            size="lg"
            loading={actionLoading}
            onPress={handleStartWork}
          />
        )}

        {(task.status === 'OPEN' || task.status === 'IN_PROGRESS') && (
          <GlassButton
            title="Mark as Resolved"
            variant="primary"
            icon="checkmark-circle-outline"
            iconPosition="left"
            size="lg"
            onPress={() => setResolveModalVisible(true)}
            style={{ marginTop: 10 }}
          />
        )}
      </View>

      {/* Resolution Modal */}
      <Modal visible={resolveModalVisible} transparent animationType="fade">
        <View style={styles.modalOverlay}>
          <GlassCard style={styles.modalCard} padding={22}>
            <Text style={styles.modalTitle}>Resolve Remediation Task</Text>
            <Text style={styles.modalSubtitle}>
              Document the technical remediation performed to mitigate this vulnerability or incident.
            </Text>

            <TextInput
              style={styles.modalInput}
              placeholder="e.g. Blocked domain in firewall, revoked API keys, patched CVE-2024-XXXX"
              placeholderTextColor={COLORS.textMuted}
              value={resolutionSummary}
              onChangeText={setResolutionSummary}
              multiline
              numberOfLines={4}
              selectionColor={COLORS.primary}
            />

            <View style={styles.modalActions}>
              <GlassButton
                title="Cancel"
                variant="secondary"
                onPress={() => setResolveModalVisible(false)}
                style={{ flex: 1 }}
              />
              <GlassButton
                title="Confirm Fix"
                variant="primary"
                loading={actionLoading}
                onPress={handleResolve}
                style={{ flex: 1 }}
              />
            </View>
          </GlassCard>
        </View>
      </Modal>
    </ScrollView>
  );
};

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: 'transparent' },
  scrollContent: { padding: 16, paddingBottom: 110 },
  center: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
    backgroundColor: COLORS.background,
    padding: 24,
  },
  loadingText: { marginTop: 12, color: COLORS.textSecondary, fontSize: 14 },
  card: { marginBottom: 16 },
  sourceTagRow: { flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 },
  sourceBadge: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingVertical: 3,
    paddingHorizontal: 8,
    borderRadius: 8,
    backgroundColor: 'rgba(16, 185, 129, 0.15)',
    borderWidth: 1,
    borderColor: COLORS.glassBorderGreen,
  },
  sourceBadgeText: { fontSize: 11, fontWeight: '800', color: COLORS.brightAccent },
  sourceIdText: { fontSize: 12, color: COLORS.textMuted, fontFamily: Platform.OS === 'ios' ? 'Courier' : 'monospace' },
  title: { fontSize: 18, fontWeight: '700', color: COLORS.text, marginBottom: 12, lineHeight: 24 },
  badgesContainer: { flexDirection: 'row', gap: 6 },
  sectionTitle: { fontSize: 14, fontWeight: '700', color: COLORS.text, letterSpacing: 0.3, marginBottom: 10, textTransform: 'uppercase' },
  descriptionText: { fontSize: 14, color: COLORS.textSecondary, lineHeight: 22 },
  detailRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    paddingVertical: 9,
    borderBottomWidth: 1,
    borderBottomColor: COLORS.glassBorderSubtle,
  },
  detailLabel: { fontSize: 13, color: COLORS.textMuted },
  detailValue: { fontSize: 13, color: COLORS.text, fontWeight: '600' },
  detailValueBold: { fontSize: 13, color: COLORS.brightAccent, fontWeight: '700' },
  overdueText: { color: COLORS.danger },
  cardHeaderRow: { flexDirection: 'row', alignItems: 'center', marginBottom: 8 },
  resolutionText: { fontSize: 13, color: COLORS.textSecondary, lineHeight: 20 },
  timestampSub: { fontSize: 11, color: COLORS.textMuted, marginTop: 8 },
  timelineItem: { flexDirection: 'row', marginBottom: 14 },
  timelineDot: { width: 8, height: 8, borderRadius: 4, backgroundColor: COLORS.primary, marginTop: 5, marginRight: 12 },
  timelineContent: { flex: 1 },
  timelineTitle: { fontSize: 13, fontWeight: '700', color: COLORS.text },
  timelineNote: { fontSize: 12, color: COLORS.textSecondary, marginTop: 2 },
  timelineTimestamp: { fontSize: 11, color: COLORS.textMuted, marginTop: 4 },
  actionsContainer: { marginTop: 8, marginBottom: 20 },
  modalOverlay: {
    flex: 1,
    backgroundColor: 'rgba(5, 11, 22, 0.85)',
    justifyContent: 'center',
    padding: 20,
  },
  modalCard: { width: '100%' },
  modalTitle: { fontSize: 18, fontWeight: '800', color: COLORS.text, marginBottom: 4 },
  modalSubtitle: { fontSize: 13, color: COLORS.textSecondary, marginBottom: 14, lineHeight: 18 },
  modalInput: {
    backgroundColor: COLORS.glassInput,
    borderWidth: 1,
    borderColor: COLORS.glassBorder,
    borderRadius: 14,
    padding: 12,
    color: COLORS.text,
    fontSize: 14,
    minHeight: 90,
    textAlignVertical: 'top',
    marginBottom: 16,
  },
  modalActions: { flexDirection: 'row', gap: 10 },
  errorCard: {
    alignItems: 'center',
    borderColor: 'rgba(239, 68, 68, 0.35)',
    backgroundColor: 'rgba(239, 68, 68, 0.08)',
    width: '100%',
  },
  errorText: { fontSize: 14, color: COLORS.danger, textAlign: 'center', marginTop: 8 },
});
