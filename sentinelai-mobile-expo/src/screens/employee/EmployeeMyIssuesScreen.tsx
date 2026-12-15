import React, { useState, useCallback } from 'react';
import {
  View,
  Text,
  StyleSheet,
  FlatList,
  TouchableOpacity,
  ActivityIndicator,
  RefreshControl,
  TextInput,
  Platform,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { useNavigation, useFocusEffect } from '@react-navigation/native';
import { NativeStackNavigationProp } from '@react-navigation/native-stack';
import api from '../../lib/api';
import { Incident } from '../../types';
import { EmployeeIssuesStackParamList } from '../../navigation/types';
import { COLORS } from '../../theme/colors';
import { GlassCard, GlassBadge } from '../../components/glass';

const FILTER_TABS = [
  { id: 'ALL', label: 'All' },
  { id: 'OPEN', label: 'Open' },
  { id: 'IN_PROGRESS', label: 'In Progress' },
  { id: 'RESOLVED', label: 'Resolved' },
  { id: 'CLOSED', label: 'Closed' },
];

type MyIssuesNavProp = NativeStackNavigationProp<EmployeeIssuesStackParamList, 'MyIssuesList'>;

export const EmployeeMyIssuesScreen = () => {
  const navigation = useNavigation<MyIssuesNavProp>();

  const [incidents, setIncidents] = useState<Incident[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [activeFilter, setActiveFilter] = useState('ALL');
  const [searchQuery, setSearchQuery] = useState('');

  const fetchIncidents = useCallback(async (isRefresh = false) => {
    if (!isRefresh) setLoading(true);
    try {
      const res = await api.get('/incidents');
      if (res.data && res.data.data) {
        setIncidents(res.data.data);
      }
      setError(null);
    } catch (err: any) {
      setError(err.response?.data?.message || err.message || 'Failed to fetch incidents');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      fetchIncidents(false);
    }, [fetchIncidents])
  );

  const onRefresh = () => {
    setRefreshing(true);
    fetchIncidents(true);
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

  const getSeverityColor = (severity?: string) => {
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

  const filteredIncidents = incidents.filter(item => {
    if (activeFilter !== 'ALL') {
      const status = item.status?.toUpperCase();
      if (activeFilter === 'IN_PROGRESS' && status !== 'IN_PROGRESS') return false;
      if (activeFilter === 'OPEN' && status !== 'OPEN') return false;
      if (activeFilter === 'RESOLVED' && status !== 'RESOLVED') return false;
      if (activeFilter === 'CLOSED' && status !== 'CLOSED') return false;
    }

    if (searchQuery.trim()) {
      const q = searchQuery.toLowerCase();
      const matchTitle = item.title?.toLowerCase().includes(q);
      const matchDesc = item.description?.toLowerCase().includes(q);
      const matchId = item.id?.toLowerCase().includes(q);
      return matchTitle || matchDesc || matchId;
    }

    return true;
  });

  const renderIncidentCard = ({ item }: { item: Incident }) => {
    const badgeVariant = getBadgeVariant(item.status);
    const severityColor = getSeverityColor(item.severity);
    const formattedDate = item.createdAt
      ? new Date(item.createdAt).toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' })
      : 'Recent';

    return (
      <TouchableOpacity
        activeOpacity={0.82}
        onPress={() => navigation.navigate('IssueDetails', { incidentId: item.id })}
        style={styles.cardTouchable}
      >
        <GlassCard style={styles.incidentCard} padding={16}>
          <View style={styles.cardHeader}>
            <View style={styles.titleRow}>
              <View style={[styles.severityDot, { backgroundColor: severityColor }]} />
              <Text style={styles.incidentTitle} numberOfLines={1}>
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
            <Text style={styles.incidentDesc} numberOfLines={2}>
              {item.description}
            </Text>
          ) : null}

          <View style={styles.cardFooter}>
            <View style={styles.idChip}>
              <Ionicons name="pricetag-outline" size={12} color={COLORS.textMuted} style={{ marginRight: 4 }} />
              <Text style={styles.idText}>
                #{item.id?.slice(0, 10) || 'INC-PENDING'}
              </Text>
            </View>
            <Text style={styles.dateText}>{formattedDate}</Text>
          </View>
        </GlassCard>
      </TouchableOpacity>
    );
  };

  return (
    <View style={styles.container}>
      {/* Header bar with Search and Report Button */}
      <View style={styles.topBar}>
        <View style={styles.searchContainer}>
          <Ionicons name="search-outline" size={18} color={COLORS.textMuted} style={styles.searchIcon} />
          <TextInput
            placeholder="Search by title, description or ID..."
            placeholderTextColor={COLORS.textMuted}
            value={searchQuery}
            onChangeText={setSearchQuery}
            style={styles.searchInput}
            selectionColor={COLORS.primary}
          />
          {searchQuery.length > 0 && (
            <TouchableOpacity onPress={() => setSearchQuery('')} style={styles.clearSearchBtn}>
              <Ionicons name="close-circle" size={16} color={COLORS.textMuted} />
            </TouchableOpacity>
          )}
        </View>

        <TouchableOpacity
          style={styles.newReportBtn}
          activeOpacity={0.8}
          onPress={() => navigation.navigate('ReportIncident')}
        >
          <Ionicons name="add" size={20} color={COLORS.white} />
        </TouchableOpacity>
      </View>

      {/* Horizontal Filter Tabs */}
      <View style={styles.filterWrapper}>
        <FlatList
          horizontal
          showsHorizontalScrollIndicator={false}
          data={FILTER_TABS}
          keyExtractor={item => item.id}
          contentContainerStyle={styles.filterList}
          renderItem={({ item }) => {
            const isActive = activeFilter === item.id;
            return (
              <TouchableOpacity
                onPress={() => setActiveFilter(item.id)}
                activeOpacity={0.8}
                style={[styles.filterChip, isActive && styles.filterChipActive]}
              >
                <Text style={[styles.filterChipText, isActive && styles.filterChipTextActive]}>
                  {item.label}
                </Text>
              </TouchableOpacity>
            );
          }}
        />
      </View>

      {/* Incident List */}
      {loading && !refreshing ? (
        <View style={styles.centerContainer}>
          <ActivityIndicator size="large" color={COLORS.primary} />
          <Text style={styles.loadingText}>Fetching Security Incidents...</Text>
        </View>
      ) : error ? (
        <View style={styles.centerContainer}>
          <GlassCard style={styles.errorCard} padding={20}>
            <Ionicons name="alert-circle-outline" size={36} color={COLORS.danger} />
            <Text style={styles.errorText}>{error}</Text>
            <TouchableOpacity style={styles.retryBtn} onPress={() => fetchIncidents(false)}>
              <Text style={styles.retryBtnText}>Try Again</Text>
            </TouchableOpacity>
          </GlassCard>
        </View>
      ) : filteredIncidents.length === 0 ? (
        <View style={styles.centerContainer}>
          <GlassCard style={styles.emptyCard} padding={28}>
            <View style={styles.emptyIconCircle}>
              <Ionicons name="file-tray-outline" size={36} color={COLORS.primary} />
            </View>
            <Text style={styles.emptyTitle}>
              {searchQuery ? 'No Matching Issues' : 'No Issues Found'}
            </Text>
            <Text style={styles.emptySubtitle}>
              {searchQuery
                ? 'Try adjusting your search query or filter criteria.'
                : 'You have not reported any issues in this category yet.'}
            </Text>
            {activeFilter !== 'ALL' && (
              <TouchableOpacity style={styles.resetFilterBtn} onPress={() => setActiveFilter('ALL')}>
                <Text style={styles.resetFilterText}>Clear Filters</Text>
              </TouchableOpacity>
            )}
          </GlassCard>
        </View>
      ) : (
        <FlatList
          data={filteredIncidents}
          keyExtractor={item => item.id}
          renderItem={renderIncidentCard}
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
  topBar: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingHorizontal: 16,
    paddingTop: 12,
    paddingBottom: 8,
    gap: 10,
  },
  searchContainer: {
    flex: 1,
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: COLORS.glassInput,
    borderWidth: 1,
    borderColor: COLORS.glassBorder,
    borderRadius: 14,
    paddingHorizontal: 12,
    height: 46,
  },
  searchIcon: {
    marginRight: 8,
  },
  searchInput: {
    flex: 1,
    color: COLORS.text,
    fontSize: 14,
    paddingVertical: 8,
  },
  clearSearchBtn: {
    padding: 4,
  },
  newReportBtn: {
    width: 46,
    height: 46,
    borderRadius: 14,
    backgroundColor: COLORS.primary,
    alignItems: 'center',
    justifyContent: 'center',
    shadowColor: COLORS.primary,
    shadowOffset: { width: 0, height: 4 },
    shadowOpacity: 0.35,
    shadowRadius: 8,
    elevation: 3,
  },
  filterWrapper: {
    paddingVertical: 8,
  },
  filterList: {
    paddingHorizontal: 16,
    gap: 8,
  },
  filterChip: {
    paddingVertical: 7,
    paddingHorizontal: 14,
    borderRadius: 20,
    backgroundColor: COLORS.glassSecondary,
    borderWidth: 1,
    borderColor: COLORS.glassBorderSubtle,
  },
  filterChipActive: {
    backgroundColor: 'rgba(16, 185, 129, 0.20)',
    borderColor: COLORS.primary,
  },
  filterChipText: {
    fontSize: 13,
    fontWeight: '600',
    color: COLORS.textSecondary,
  },
  filterChipTextActive: {
    color: COLORS.brightAccent,
    fontWeight: '700',
  },
  listContent: {
    paddingHorizontal: 16,
    paddingTop: 8,
    paddingBottom: 110,
    gap: 12,
  },
  cardTouchable: {
    width: '100%',
  },
  incidentCard: {
    width: '100%',
  },
  cardHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginBottom: 8,
  },
  titleRow: {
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
  incidentTitle: {
    fontSize: 15,
    fontWeight: '700',
    color: COLORS.text,
    flex: 1,
  },
  incidentDesc: {
    fontSize: 13,
    color: COLORS.textSecondary,
    lineHeight: 18,
    marginBottom: 10,
  },
  cardFooter: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    borderTopWidth: 1,
    borderTopColor: COLORS.glassBorderSubtle,
    paddingTop: 10,
  },
  idChip: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  idText: {
    fontSize: 12,
    color: COLORS.textMuted,
    fontFamily: Platform.OS === 'ios' ? 'Courier' : 'monospace',
    fontWeight: '600',
  },
  dateText: {
    fontSize: 12,
    color: COLORS.textMuted,
    fontWeight: '500',
  },
  centerContainer: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'center',
    padding: 24,
  },
  loadingText: {
    marginTop: 12,
    fontSize: 14,
    color: COLORS.textSecondary,
    fontWeight: '500',
  },
  errorCard: {
    alignItems: 'center',
    borderColor: 'rgba(239, 68, 68, 0.35)',
    backgroundColor: 'rgba(239, 68, 68, 0.08)',
    width: '100%',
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
    borderRadius: 10,
    backgroundColor: COLORS.danger,
  },
  retryBtnText: {
    color: COLORS.white,
    fontWeight: '700',
    fontSize: 13,
  },
  emptyCard: {
    alignItems: 'center',
    width: '100%',
  },
  emptyIconCircle: {
    width: 64,
    height: 64,
    borderRadius: 32,
    backgroundColor: 'rgba(16, 185, 129, 0.12)',
    borderWidth: 1,
    borderColor: COLORS.glassBorderGreen,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: 12,
  },
  emptyTitle: {
    fontSize: 16,
    fontWeight: '700',
    color: COLORS.text,
    marginBottom: 6,
  },
  emptySubtitle: {
    fontSize: 13,
    color: COLORS.textSecondary,
    textAlign: 'center',
    lineHeight: 18,
    marginBottom: 12,
  },
  resetFilterBtn: {
    paddingVertical: 6,
    paddingHorizontal: 12,
    borderRadius: 8,
    backgroundColor: 'rgba(16, 185, 129, 0.15)',
    borderWidth: 1,
    borderColor: COLORS.glassBorderGreen,
  },
  resetFilterText: {
    color: COLORS.brightAccent,
    fontSize: 12,
    fontWeight: '700',
  },
});
