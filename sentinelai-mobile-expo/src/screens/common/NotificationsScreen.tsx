import React, { useState, useCallback } from 'react';
import {
  View,
  Text,
  StyleSheet,
  FlatList,
  TouchableOpacity,
  ActivityIndicator,
  RefreshControl,
  Platform,
  Linking,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import api from '../../lib/api';
import { useNavigation, useFocusEffect } from '@react-navigation/native';
import { useAuth } from '../../context/AuthContext';
import { Notification } from '../../types';
import { COLORS } from '../../theme/colors';
import { GlassCard } from '../../components/glass';

export const NotificationsScreen = () => {
  const navigation = useNavigation<any>();
  const { role, pushPermissionDenied, requestPushPermissions } = useAuth();
  const [permissionDismissed, setPermissionDismissed] = useState(false);

  const [notifications, setNotifications] = useState<Notification[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const fetchNotifications = useCallback(async (isRefresh = false) => {
    if (!isRefresh) setLoading(true);
    setError(null);
    try {
      const res = await api.get('/notifications?unreadOnly=false');
      if (res.data && res.data.data) {
        setNotifications(res.data.data);
      }
    } catch (err: any) {
      setError(err.response?.data?.message || err.message || 'Failed to fetch notifications');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      fetchNotifications(false);
    }, [fetchNotifications])
  );

  const onRefresh = () => {
    setRefreshing(true);
    fetchNotifications(true);
  };

  const markAsRead = async (id: string) => {
    try {
      await api.patch(`/notifications/${id}/read`);
      setNotifications(prev =>
        prev.map(n => (n.id === id ? { ...n, read: true, isRead: true } : n))
      );
    } catch (err) {
      console.error('Failed to mark notification as read:', err);
    }
  };

  const markAllAsRead = async () => {
    try {
      await api.patch('/notifications/read-all');
      setNotifications(prev => prev.map(n => ({ ...n, read: true, isRead: true })));
    } catch (err) {
      console.error('Failed to mark all as read:', err);
    }
  };

  const handleNotificationPress = (item: any) => {
    const isRead = !!(item.read ?? item.isRead);
    if (!isRead) {
      markAsRead(item.id);
    }

    const targetTaskId = item.metadata?.taskId || (item.type?.startsWith('TASK_') ? (item.incidentId || item.metadata?.id) : null);
    if (targetTaskId) {
      navigation.navigate('Assigned Issues', {
        screen: 'RemediationTaskDetails',
        params: { taskId: targetTaskId },
      });
      return;
    }

    const targetIncidentId = item.incidentId || item.metadata?.incidentId;
    if (targetIncidentId) {
      if (role?.toLowerCase().includes('employee')) {
        navigation.navigate('My Issues', {
          screen: 'IssueDetails',
          params: { incidentId: targetIncidentId },
        });
      } else if (role?.toLowerCase().includes('solver') || role?.toLowerCase().includes('issue_solver')) {
        navigation.navigate('Assigned Issues', {
          screen: 'IssueDetails',
          params: { incidentId: targetIncidentId },
        });
      } else {
        navigation.navigate('IssueDetails', { incidentId: targetIncidentId });
      }
    }
  };

  const hasUnread = notifications.some(n => !(n.read ?? (n as any).isRead));

  const getNotificationIcon = (type?: string): keyof typeof Ionicons.glyphMap => {
    switch (type) {
      case 'TASK_ASSIGNED':
        return 'shield-checkmark-outline';
      case 'TASK_RESOLVED':
        return 'checkmark-done-circle-outline';
      case 'TASK_VERIFIED':
        return 'ribbon-outline';
      case 'TASK_CLOSED':
        return 'lock-closed-outline';
      case 'INCIDENT_ASSIGNED':
        return 'person-add-outline';
      case 'STATUS_CHANGED':
      case 'TASK_STATUS_CHANGED':
        return 'sync-outline';
      default:
        return 'notifications-outline';
    }
  };

  const renderItem = ({ item }: { item: any }) => {
    const isRead = !!(item.read ?? item.isRead);
    const iconName = getNotificationIcon(item.type);

    return (
      <TouchableOpacity
        activeOpacity={0.8}
        onPress={() => handleNotificationPress(item)}
        style={styles.cardTouchable}
      >
        <GlassCard
          highlightGreen={!isRead}
          style={styles.notificationCard}
          padding={16}
        >
          <View style={styles.cardRow}>
            <View
              style={[
                styles.iconContainer,
                { backgroundColor: !isRead ? 'rgba(16, 185, 129, 0.18)' : 'rgba(255, 255, 255, 0.06)' },
              ]}
            >
              <Ionicons
                name={iconName}
                size={20}
                color={!isRead ? COLORS.brightAccent : COLORS.textMuted}
              />
            </View>

            <View style={styles.textContainer}>
              <View style={styles.titleRow}>
                <Text style={styles.title} numberOfLines={1}>
                  {item.title}
                </Text>
                {!isRead && <View style={styles.unreadDot} />}
              </View>

              <Text style={styles.body} numberOfLines={2}>
                {item.message}
              </Text>

              <Text style={styles.time}>
                {item.createdAt ? new Date(item.createdAt).toLocaleString() : 'Just now'}
              </Text>
            </View>
          </View>
        </GlassCard>
      </TouchableOpacity>
    );
  };

  if (loading && !refreshing) {
    return (
      <View style={styles.center}>
        <ActivityIndicator size="large" color={COLORS.primary} />
        <Text style={styles.loadingText}>Loading notifications...</Text>
      </View>
    );
  }

  return (
    <View style={styles.container}>
      {/* Header Bar */}
      <View style={styles.header}>
        <Text style={styles.headerTitle}>Security Notifications</Text>
        {hasUnread && (
          <TouchableOpacity onPress={markAllAsRead} style={styles.markAllButton} activeOpacity={0.8}>
            <Ionicons name="checkmark-done" size={16} color={COLORS.primary} style={{ marginRight: 4 }} />
            <Text style={styles.markAllText}>Mark all as read</Text>
          </TouchableOpacity>
        )}
      </View>

      {/* Push Notification Permission Denied Banner */}
      {pushPermissionDenied && !permissionDismissed && (
        <View style={styles.permissionBannerContainer}>
          <GlassCard style={styles.permissionCard} padding={14}>
            <View style={styles.permissionBannerRow}>
              <View style={styles.permissionIconCircle}>
                <Ionicons name="notifications-off" size={20} color="#D97706" />
              </View>
              <View style={styles.permissionTextContainer}>
                <Text style={styles.permissionBannerTitle}>Push Notifications Disabled</Text>
                <Text style={styles.permissionBannerText}>
                  Instant alerts for critical incidents and task assignments will not reach your lock screen.
                </Text>
              </View>
              <TouchableOpacity
                onPress={() => setPermissionDismissed(true)}
                style={styles.permissionCloseBtn}
                hitSlop={{ top: 10, bottom: 10, left: 10, right: 10 }}
              >
                <Ionicons name="close" size={18} color={COLORS.textMuted} />
              </TouchableOpacity>
            </View>

            <View style={styles.permissionActionsRow}>
              <TouchableOpacity
                style={styles.settingsBtn}
                onPress={() => Linking.openSettings()}
                activeOpacity={0.8}
              >
                <Ionicons name="settings-outline" size={14} color="#B45309" style={{ marginRight: 6 }} />
                <Text style={styles.settingsBtnText}>Open Settings</Text>
              </TouchableOpacity>

              <TouchableOpacity
                style={styles.retryPermBtn}
                onPress={async () => {
                  const granted = await requestPushPermissions();
                  if (granted) {
                    setPermissionDismissed(true);
                  }
                }}
                activeOpacity={0.8}
              >
                <Text style={styles.retryPermBtnText}>Try Again</Text>
              </TouchableOpacity>
            </View>
          </GlassCard>
        </View>
      )}

      {/* Notifications List */}
      {error ? (
        <View style={styles.center}>
          <GlassCard style={styles.errorCard} padding={20}>
            <Ionicons name="alert-circle-outline" size={36} color={COLORS.danger} />
            <Text style={styles.errorText}>{error}</Text>
            <TouchableOpacity style={styles.retryBtn} onPress={() => fetchNotifications(false)}>
              <Text style={styles.retryBtnText}>Retry</Text>
            </TouchableOpacity>
          </GlassCard>
        </View>
      ) : notifications.length === 0 ? (
        <View style={styles.center}>
          <GlassCard style={styles.emptyCard} padding={28}>
            <View style={styles.emptyIconCircle}>
              <Ionicons name="notifications-off-outline" size={36} color={COLORS.primary} />
            </View>
            <Text style={styles.emptyTitle}>No Notifications</Text>
            <Text style={styles.emptySubtitle}>
              You are completely up to date. Security updates and incident assignments will appear here.
            </Text>
          </GlassCard>
        </View>
      ) : (
        <FlatList
          data={notifications}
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
  header: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    paddingHorizontal: 16,
    paddingTop: Platform.OS === 'ios' ? 56 : 40,
    paddingBottom: 14,
  },
  headerTitle: {
    fontSize: 20,
    fontWeight: '800',
    color: COLORS.text,
    letterSpacing: -0.4,
  },
  markAllButton: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: 'rgba(16, 185, 129, 0.12)',
    paddingVertical: 6,
    paddingHorizontal: 12,
    borderRadius: 14,
    borderWidth: 1,
    borderColor: COLORS.glassBorderGreen,
  },
  markAllText: {
    fontSize: 12,
    fontWeight: '700',
    color: COLORS.brightAccent,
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
  notificationCard: {
    width: '100%',
  },
  cardRow: {
    flexDirection: 'row',
    alignItems: 'flex-start',
  },
  iconContainer: {
    width: 42,
    height: 42,
    borderRadius: 21,
    alignItems: 'center',
    justifyContent: 'center',
    marginRight: 12,
    borderWidth: 1,
    borderColor: 'rgba(255, 255, 255, 0.12)',
  },
  textContainer: {
    flex: 1,
  },
  titleRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 4,
  },
  title: {
    fontSize: 15,
    fontWeight: '700',
    color: COLORS.text,
    flex: 1,
  },
  unreadDot: {
    width: 8,
    height: 8,
    borderRadius: 4,
    backgroundColor: COLORS.primary,
    marginLeft: 6,
  },
  body: {
    fontSize: 13,
    color: COLORS.textSecondary,
    lineHeight: 18,
    marginBottom: 6,
  },
  time: {
    fontSize: 11,
    color: COLORS.textMuted,
    fontWeight: '500',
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
  },
  permissionBannerContainer: {
    paddingHorizontal: 16,
    marginBottom: 8,
  },
  permissionCard: {
    backgroundColor: 'rgba(254, 243, 199, 0.65)',
    borderColor: '#FCD34D',
    borderWidth: 1,
  },
  permissionBannerRow: {
    flexDirection: 'row',
    alignItems: 'flex-start',
  },
  permissionIconCircle: {
    width: 32,
    height: 32,
    borderRadius: 16,
    backgroundColor: '#FEF3C7',
    alignItems: 'center',
    justifyContent: 'center',
    marginRight: 10,
  },
  permissionTextContainer: {
    flex: 1,
    paddingRight: 6,
  },
  permissionBannerTitle: {
    fontSize: 13,
    fontWeight: '700',
    color: '#92400E',
    marginBottom: 2,
  },
  permissionBannerText: {
    fontSize: 12,
    color: '#B45309',
    lineHeight: 16,
  },
  permissionCloseBtn: {
    padding: 2,
  },
  permissionActionsRow: {
    flexDirection: 'row',
    alignItems: 'center',
    marginTop: 10,
    gap: 8,
  },
  settingsBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: '#FEF3C7',
    paddingVertical: 6,
    paddingHorizontal: 12,
    borderRadius: 8,
    borderWidth: 1,
    borderColor: '#FCD34D',
  },
  settingsBtnText: {
    fontSize: 12,
    fontWeight: '700',
    color: '#92400E',
  },
  retryPermBtn: {
    paddingVertical: 6,
    paddingHorizontal: 12,
    borderRadius: 8,
    backgroundColor: 'rgba(255, 255, 255, 0.8)',
    borderWidth: 1,
    borderColor: '#E2E8F0',
  },
  retryPermBtnText: {
    fontSize: 12,
    fontWeight: '600',
    color: COLORS.textSecondary,
  },
});
