import React, { useState, useCallback } from 'react';
import {
  View,
  Text,
  StyleSheet,
  FlatList,
  ActivityIndicator,
  TouchableOpacity,
  RefreshControl,
  Platform,
} from 'react-native';
import { useNavigation, useFocusEffect } from '@react-navigation/native';
import { Ionicons } from '@expo/vector-icons';
import api from '../../lib/api';
import { useAuth } from '../../context/AuthContext';
import { Incident, RemediationTask } from '../../types';
import remediationService from '../../api/remediation';
import { COLORS } from '../../theme/colors';
import { GlassCard, GlassBadge } from '../../components/glass';

type WorkQueueItem =
  | { type: 'INCIDENT'; data: Incident; id: string; createdAt: string }
  | { type: 'REMEDIATION'; data: RemediationTask; id: string; createdAt: string };

export const AssignedIssuesScreen = () => {
  const [activeTab, setActiveTab] = useState<'all' | 'incidents' | 'remediation'>('all');
  const [incidents, setIncidents] = useState<Incident[]>([]);
  const [remediationTasks, setRemediationTasks] = useState<RemediationTask[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const { user } = useAuth();
  const navigation = useNavigation<any>();

  const fetchWorkQueue = async () => {
    if (!user) return;
    const userId = 'id' in user ? user.id : user.uid;

    try {
      setError(null);
      const [incidentRes, remediationRes] = await Promise.allSettled([
        api.get('/incidents', { params: { assignee: userId } }),
        remediationService.getAssignedRemediationTasks(),
      ]);

      if (incidentRes.status === 'fulfilled' && incidentRes.value.data?.data) {
        setIncidents(incidentRes.value.data.data);
      } else if (incidentRes.status === 'rejected') {
        console.warn('Could not fetch assigned incidents:', incidentRes.reason);
      }

      if (remediationRes.status === 'fulfilled') {
        setRemediationTasks(remediationRes.value);
      } else if (remediationRes.status === 'rejected') {
        console.warn('Could not fetch assigned remediation tasks:', remediationRes.reason);
      }
    } catch (err: any) {
      setError(err.message || 'Failed to load assigned work items');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  };

  useFocusEffect(
    useCallback(() => {
      fetchWorkQueue();
    }, [user])
  );

  const onRefresh = () => {
    setRefreshing(true);
    fetchWorkQueue();
  };

  const combinedItems: WorkQueueItem[] = [
    ...incidents.map(i => ({
      type: 'INCIDENT' as const,
      data: i,
      id: `inc-${i.id}`,
      createdAt: i.createdAt,
    })),
    ...remediationTasks.map(t => ({
      type: 'REMEDIATION' as const,
      data: t,
      id: `rem-${t.id || t.taskId}`,
      createdAt: t.createdAt,
    })),
  ].sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime());

  const filteredItems = combinedItems.filter(item => {
    if (activeTab === 'incidents') return item.type === 'INCIDENT';
    if (activeTab === 'remediation') return item.type === 'REMEDIATION';
    return true;
  });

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

  const renderIncidentCard = (incident: Incident) => {
    const formattedDate = incident.createdAt
      ? new Date(incident.createdAt).toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' })
      : 'Recent';

    return (
      <TouchableOpacity
        onPress={() => navigation.navigate('IssueDetails', { incidentId: incident.id })}
        activeOpacity={0.82}
        style={styles.cardTouchable}
      >
        <GlassCard highlightGreen={true} style={styles.card} padding={16}>
          <View style={styles.cardHeader}>
            <View style={styles.typeBadgeContainer}>
              <Ionicons name="warning-outline" size={12} color={COLORS.danger} style={{ marginRight: 4 }} />
              <Text style={styles.typeBadgeTextIncident}>INCIDENT</Text>
            </View>
            <GlassBadge label={incident.status?.replace('_', ' ') || 'OPEN'} variant={getStatusBadgeVariant(incident.status)} size="sm" />
          </View>

          <Text style={styles.title} numberOfLines={2}>{incident.title}</Text>
          <Text style={styles.description} numberOfLines={2}>
            {incident.description || 'No description provided.'}
          </Text>

          <View style={styles.cardFooter}>
            <GlassBadge label={incident.severity?.toUpperCase() || 'MEDIUM'} variant={getSeverityBadgeVariant(incident.severity)} size="sm" />
            <Text style={styles.dateText}>{formattedDate}</Text>
          </View>
        </GlassCard>
      </TouchableOpacity>
    );
  };

  const renderRemediationCard = (task: RemediationTask) => {
    const formattedDate = task.dueDate
      ? new Date(task.dueDate).toLocaleDateString(undefined, { month: 'short', day: 'numeric' })
      : new Date(task.createdAt).toLocaleDateString(undefined, { month: 'short', day: 'numeric' });

    return (
      <TouchableOpacity
        onPress={() => navigation.navigate('RemediationTaskDetails', { taskId: task.id || task.taskId })}
        activeOpacity={0.82}
        style={styles.cardTouchable}
      >
        <GlassCard style={styles.card} padding={16}>
          <View style={styles.cardHeader}>
            <View style={styles.typeBadgeContainerRemediation}>
              <Ionicons name="shield-checkmark" size={12} color={COLORS.brightAccent} style={{ marginRight: 4 }} />
              <Text style={styles.typeBadgeTextRemediation}>
                {task.sourceEntityType?.replace('_', ' ') || 'REMEDIATION'}
              </Text>
            </View>
            <GlassBadge label={task.status || 'ASSIGNED'} variant={getStatusBadgeVariant(task.status)} size="sm" />
          </View>

          <Text style={styles.title} numberOfLines={2}>{task.title}</Text>
          <Text style={styles.description} numberOfLines={2}>
            {task.description || 'No description provided.'}
          </Text>

          <View style={styles.cardFooter}>
            <GlassBadge label={task.priority?.toUpperCase() || 'MEDIUM'} variant={getSeverityBadgeVariant(task.priority)} size="sm" />
            <View style={{ flexDirection: 'row', alignItems: 'center' }}>
              <Ionicons name="calendar-outline" size={12} color={COLORS.textMuted} style={{ marginRight: 4 }} />
              <Text style={styles.dateText}>{formattedDate}</Text>
            </View>
          </View>
        </GlassCard>
      </TouchableOpacity>
    );
  };

  const renderItem = ({ item }: { item: WorkQueueItem }) => {
    if (item.type === 'INCIDENT') {
      return renderIncidentCard(item.data);
    }
    return renderRemediationCard(item.data);
  };

  return (
    <View style={styles.container}>
      {/* Work Queue Header */}
      <View style={styles.headerContainer}>
        <Text style={styles.headerTitle}>Assigned Work Queue</Text>
        <Text style={styles.headerSubtitle}>
          Unified SOC incident triage & automated remediation tasks
        </Text>

        {/* Tab Selector */}
        <View style={styles.tabBar}>
          <TouchableOpacity
            style={[styles.tabBtn, activeTab === 'all' && styles.tabBtnActive]}
            onPress={() => setActiveTab('all')}
            activeOpacity={0.8}
          >
            <Text style={[styles.tabText, activeTab === 'all' && styles.tabTextActive]}>
              All ({combinedItems.length})
            </Text>
          </TouchableOpacity>

          <TouchableOpacity
            style={[styles.tabBtn, activeTab === 'incidents' && styles.tabBtnActive]}
            onPress={() => setActiveTab('incidents')}
            activeOpacity={0.8}
          >
            <Text style={[styles.tabText, activeTab === 'incidents' && styles.tabTextActive]}>
              Incidents ({incidents.length})
            </Text>
          </TouchableOpacity>

          <TouchableOpacity
            style={[styles.tabBtn, activeTab === 'remediation' && styles.tabBtnActive]}
            onPress={() => setActiveTab('remediation')}
            activeOpacity={0.8}
          >
            <Text style={[styles.tabText, activeTab === 'remediation' && styles.tabTextActive]}>
              Tasks ({remediationTasks.length})
            </Text>
          </TouchableOpacity>
        </View>
      </View>

      {/* Main List */}
      {loading && !refreshing ? (
        <View style={styles.center}>
          <ActivityIndicator size="large" color={COLORS.primary} />
          <Text style={styles.loadingText}>Fetching assigned items...</Text>
        </View>
      ) : error ? (
        <View style={styles.center}>
          <GlassCard style={styles.errorCard} padding={20}>
            <Ionicons name="alert-circle-outline" size={36} color={COLORS.danger} />
            <Text style={styles.errorText}>{error}</Text>
            <TouchableOpacity style={styles.retryBtn} onPress={fetchWorkQueue}>
              <Text style={styles.retryBtnText}>Retry</Text>
            </TouchableOpacity>
          </GlassCard>
        </View>
      ) : filteredItems.length === 0 ? (
        <View style={styles.center}>
          <GlassCard style={styles.emptyCard} padding={28}>
            <Ionicons name="checkmark-done-circle-outline" size={44} color={COLORS.primary} />
            <Text style={styles.emptyTitle}>Queue Clear</Text>
            <Text style={styles.emptySubtitle}>
              {activeTab === 'incidents'
                ? 'No assigned incidents pending investigation.'
                : activeTab === 'remediation'
                ? 'No remediation tasks waiting for resolution.'
                : 'All assigned work items have been addressed.'}
            </Text>
          </GlassCard>
        </View>
      ) : (
        <FlatList
          data={filteredItems}
          keyExtractor={item => item.id}
          renderItem={renderItem}
          contentContainerStyle={styles.listContent}
          showsVerticalScrollIndicator={false}
          refreshControl={
            <RefreshControl
              refreshing={refreshing}
              onRefresh={onRefresh}
              tintColor={COLORS.primary}
              colors={[COLORS.primary]}
            />
          }
        />
      )}
    </View>
  );
};

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: 'transparent',
  },
  headerContainer: {
    paddingHorizontal: 16,
    paddingTop: Platform.OS === 'ios' ? 56 : 40,
    paddingBottom: 10,
  },
  headerTitle: {
    fontSize: 22,
    fontWeight: '800',
    color: COLORS.text,
    letterSpacing: -0.4,
  },
  headerSubtitle: {
    fontSize: 13,
    color: COLORS.textSecondary,
    marginTop: 2,
    marginBottom: 14,
  },
  tabBar: {
    flexDirection: 'row',
    backgroundColor: 'rgba(255, 255, 255, 0.06)',
    borderRadius: 14,
    borderWidth: 1,
    borderColor: COLORS.glassBorder,
    padding: 4,
  },
  tabBtn: {
    flex: 1,
    paddingVertical: 8,
    alignItems: 'center',
    borderRadius: 10,
  },
  tabBtnActive: {
    backgroundColor: 'rgba(16, 185, 129, 0.22)',
    borderWidth: 1,
    borderColor: COLORS.primary,
  },
  tabText: {
    fontSize: 12,
    fontWeight: '600',
    color: COLORS.textMuted,
  },
  tabTextActive: {
    color: COLORS.brightAccent,
    fontWeight: '700',
  },
  listContent: {
    paddingHorizontal: 16,
    paddingTop: 10,
    paddingBottom: 110,
    gap: 12,
  },
  cardTouchable: {
    width: '100%',
  },
  card: {
    width: '100%',
  },
  cardHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 8,
  },
  typeBadgeContainer: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingVertical: 3,
    paddingHorizontal: 8,
    borderRadius: 8,
    backgroundColor: 'rgba(239, 68, 68, 0.12)',
    borderWidth: 1,
    borderColor: 'rgba(239, 68, 68, 0.35)',
  },
  typeBadgeTextIncident: {
    fontSize: 10,
    fontWeight: '800',
    color: COLORS.danger,
    letterSpacing: 0.4,
  },
  typeBadgeContainerRemediation: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingVertical: 3,
    paddingHorizontal: 8,
    borderRadius: 8,
    backgroundColor: 'rgba(16, 185, 129, 0.15)',
    borderWidth: 1,
    borderColor: COLORS.glassBorderGreen,
  },
  typeBadgeTextRemediation: {
    fontSize: 10,
    fontWeight: '800',
    color: COLORS.brightAccent,
    letterSpacing: 0.4,
  },
  title: {
    fontSize: 15,
    fontWeight: '700',
    color: COLORS.text,
    marginBottom: 4,
  },
  description: {
    fontSize: 13,
    color: COLORS.textSecondary,
    lineHeight: 18,
    marginBottom: 10,
  },
  cardFooter: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    borderTopWidth: 1,
    borderTopColor: COLORS.glassBorderSubtle,
    paddingTop: 10,
  },
  dateText: {
    fontSize: 12,
    color: COLORS.textMuted,
  },
  center: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'center',
    padding: 24,
  },
  loadingText: {
    marginTop: 12,
    fontSize: 14,
    color: COLORS.textSecondary,
  },
  errorCard: {
    alignItems: 'center',
    borderColor: 'rgba(239, 68, 68, 0.35)',
    backgroundColor: 'rgba(239, 68, 68, 0.08)',
  },
  errorText: {
    fontSize: 14,
    color: COLORS.danger,
    textAlign: 'center',
    marginVertical: 10,
  },
  retryBtn: {
    paddingVertical: 8,
    paddingHorizontal: 16,
    borderRadius: 8,
    backgroundColor: COLORS.danger,
  },
  retryBtnText: {
    color: COLORS.white,
    fontWeight: '700',
  },
  emptyCard: {
    alignItems: 'center',
    width: '100%',
  },
  emptyTitle: {
    fontSize: 16,
    fontWeight: '700',
    color: COLORS.text,
    marginTop: 10,
    marginBottom: 4,
  },
  emptySubtitle: {
    fontSize: 13,
    color: COLORS.textSecondary,
    textAlign: 'center',
  },
});
