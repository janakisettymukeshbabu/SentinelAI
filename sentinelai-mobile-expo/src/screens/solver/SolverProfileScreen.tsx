import React, { useState, useEffect } from 'react';
import { View, Text, StyleSheet, ActivityIndicator, Alert, ScrollView, TouchableOpacity, Image, Linking } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import api from '../../lib/api';
import { useAuth } from '../../context/AuthContext';
import { User } from '../../types';
import { COLORS } from '../../theme/colors';
import { GlassCard, GlassBadge, GlassButton } from '../../components/glass';
import { ProfilePictureModal } from '../../components/profile/ProfilePictureModal';

export const SolverProfileScreen = () => {
  const { signOut, updateUser, pushPermissionDenied, requestPushPermissions } = useAuth();
  const [profile, setProfile] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [showAvatarModal, setShowAvatarModal] = useState(false);
  const [saveSuccessMessage, setSaveSuccessMessage] = useState<string | null>(null);

  useEffect(() => {
    const fetchProfile = async () => {
      try {
        setLoading(true);
        const res = await api.get('/auth/me');
        if (res.data && res.data.data) {
          setProfile(res.data.data);
        }
      } catch (err: any) {
        setError(err.message || 'Failed to load profile');
      } finally {
        setLoading(false);
      }
    };

    fetchProfile();
  }, []);

  const formatRole = (role?: string) => {
    if (!role) return 'Security Analyst';
    if (role.toLowerCase() === 'issue_solver' || role.toLowerCase() === 'role_issue_solver') {
      return 'SOC Issue Solver';
    }
    return role.replace(/_/g, ' ').toUpperCase();
  };

  const handleSignOut = () => {
    Alert.alert('Sign Out', 'Are you sure you want to log out of SentinelAI SOC Console?', [
      { text: 'Cancel', style: 'cancel' },
      { text: 'Log Out', style: 'destructive', onPress: signOut },
    ]);
  };

  const handleSaveAvatar = async (avatarUrl: string | null) => {
    const trimmedName = (profile?.name || 'Analyst').trim();
    try {
      const res = await api.put('/auth/me', {
        name: trimmedName,
        avatar: avatarUrl || '',
      });
      if (res.data?.data) {
        setProfile(res.data.data);
      } else {
        setProfile((prev: any) => ({ ...prev, avatar: avatarUrl || undefined }));
      }
      updateUser({ avatar: avatarUrl || undefined });
      setSaveSuccessMessage('Profile picture updated successfully.');
      setTimeout(() => setSaveSuccessMessage(null), 3000);
    } catch (err: any) {
      Alert.alert(
        'Update Failed',
        err.response?.data?.message || err.message || 'Could not update profile picture.'
      );
    }
  };

  if (loading) {
    return (
      <View style={styles.center}>
        <ActivityIndicator size="large" color={COLORS.primary} />
        <Text style={styles.loadingText}>Retrieving analyst profile...</Text>
      </View>
    );
  }

  if (error || !profile) {
    return (
      <View style={styles.center}>
        <GlassCard style={styles.errorCard} padding={24}>
          <Ionicons name="alert-circle-outline" size={40} color={COLORS.danger} />
          <Text style={styles.errorText}>{error || 'Failed to load profile'}</Text>
          <GlassButton
            title="Sign Out Anyway"
            variant="secondary"
            onPress={signOut}
            style={{ marginTop: 14 }}
          />
        </GlassCard>
      </View>
    );
  }

  const avatarLetter = (profile.name || 'S').charAt(0).toUpperCase();

  return (
    <>
      <ScrollView style={styles.container} contentContainerStyle={styles.contentContainer} showsVerticalScrollIndicator={false}>
        {/* Profile Header Card */}
        <GlassCard highlightGreen={true} style={styles.card} padding={24}>
          {/* Tappable Avatar */}
          <TouchableOpacity
            style={styles.avatarContainer}
            onPress={() => setShowAvatarModal(true)}
            activeOpacity={0.8}
          >
            <View style={styles.avatarGlowCircle}>
              {profile.avatar ? (
                <Image source={{ uri: profile.avatar }} style={styles.avatarImage} />
              ) : (
                <Text style={styles.avatarText}>{avatarLetter}</Text>
              )}
            </View>
            <View style={styles.cameraBadge}>
              <Ionicons name="camera" size={12} color="#FFFFFF" />
            </View>
          </TouchableOpacity>

          <Text style={styles.name}>{profile.name}</Text>
          <Text style={styles.email}>{profile.email}</Text>

          {saveSuccessMessage && (
            <View style={styles.successBanner}>
              <Ionicons name="checkmark-circle" size={14} color={COLORS.primary} />
              <Text style={styles.successBannerText}>{saveSuccessMessage}</Text>
            </View>
          )}

          <View style={styles.badgeRow}>
            <GlassBadge label={formatRole(profile.role)} variant="primary" size="md" />
            <GlassBadge label="SOC TIER 2" variant="success" size="md" />
          </View>
        </GlassCard>

        {/* Analyst Security Credentials */}
        <GlassCard style={styles.card} padding={18}>
          <Text style={styles.sectionTitle}>Analyst Authorization</Text>
          
          <View style={styles.detailRow}>
            <Text style={styles.detailLabel}>Clearance Level</Text>
            <Text style={styles.detailValue}>Secret / SOC Operator</Text>
          </View>

          <View style={styles.detailRow}>
            <Text style={styles.detailLabel}>Assigned Queue</Text>
            <Text style={styles.detailValue}>Triage & Containment</Text>
          </View>

          <View style={styles.detailRow}>
            <Text style={styles.detailLabel}>Incident Override</Text>
            <Text style={styles.detailValue}>Authorized</Text>
          </View>

          <View style={styles.detailRow}>
            <Text style={styles.detailLabel}>TLS Client Auth</Text>
            <Text style={styles.detailValue}>Active Session</Text>
          </View>
        </GlassCard>

        {/* Device Notifications Section */}
        <GlassCard style={styles.card} padding={18}>
          <View style={styles.sectionHeaderRow}>
            <View style={[styles.sectionIconCircle, pushPermissionDenied && { backgroundColor: 'rgba(239, 68, 68, 0.12)', borderColor: 'rgba(239, 68, 68, 0.3)' }]}>
              <Ionicons
                name={pushPermissionDenied ? "notifications-off-outline" : "notifications-outline"}
                size={20}
                color={pushPermissionDenied ? COLORS.danger : COLORS.primary}
              />
            </View>
            <View style={{ flex: 1 }}>
              <Text style={styles.sectionTitle}>Device Notifications</Text>
              <Text style={styles.sectionSubtitle}>SOC Incident Push Alerts</Text>
            </View>
            <GlassBadge
              label={pushPermissionDenied ? "DISABLED" : "ACTIVE"}
              variant={pushPermissionDenied ? "warning" : "success"}
              size="sm"
            />
          </View>

          <Text style={styles.notifDescription}>
            {pushPermissionDenied
              ? 'Push notifications are currently blocked on this device. You will miss immediate alert triggers for high-severity incidents.'
              : 'Push notifications are active. Instant notifications will be delivered for newly assigned SOC alerts.'}
          </Text>

          {pushPermissionDenied && (
            <View style={{ flexDirection: 'row', gap: 10, marginTop: 12 }}>
              <TouchableOpacity
                style={styles.notifActionBtn}
                onPress={() => Linking.openSettings()}
                activeOpacity={0.8}
              >
                <Ionicons name="settings-outline" size={14} color={COLORS.primary} style={{ marginRight: 6 }} />
                <Text style={styles.notifActionBtnText}>Open Settings</Text>
              </TouchableOpacity>

              <TouchableOpacity
                style={[styles.notifActionBtn, styles.notifRetryBtn]}
                onPress={async () => {
                  const granted = await requestPushPermissions();
                  if (granted) {
                    Alert.alert('Notifications Enabled', 'Push alerts are now registered.');
                  }
                }}
                activeOpacity={0.8}
              >
                <Ionicons name="refresh-outline" size={14} color={COLORS.textSecondary} style={{ marginRight: 6 }} />
                <Text style={styles.notifRetryBtnText}>Check Again</Text>
              </TouchableOpacity>
            </View>
          )}
        </GlassCard>

        {/* Sign Out Button */}
        <GlassButton
          title="Sign Out of SOC Console"
          icon="log-out-outline"
          iconPosition="left"
          variant="danger"
          size="lg"
          onPress={handleSignOut}
          style={styles.logoutButton}
        />
      </ScrollView>

      <ProfilePictureModal
        visible={showAvatarModal}
        onClose={() => setShowAvatarModal(false)}
        currentAvatar={profile?.avatar}
        onSaveAvatar={handleSaveAvatar}
        userInitials={avatarLetter}
      />
    </>
  );
};

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: 'transparent' },
  contentContainer: { padding: 16, paddingBottom: 110 },
  center: { flex: 1, justifyContent: 'center', alignItems: 'center', backgroundColor: COLORS.background, padding: 24 },
  loadingText: { marginTop: 12, color: COLORS.textSecondary, fontSize: 14 },
  card: { width: '100%', alignItems: 'center', marginBottom: 16 },
  avatarContainer: {
    position: 'relative',
    marginBottom: 14,
  },
  avatarGlowCircle: {
    width: 76,
    height: 76,
    borderRadius: 38,
    backgroundColor: '#ECFDF5',
    borderWidth: 2,
    borderColor: COLORS.primary,
    alignItems: 'center',
    justifyContent: 'center',
    overflow: 'hidden',
    shadowColor: COLORS.primary,
    shadowOffset: { width: 0, height: 4 },
    shadowOpacity: 0.25,
    shadowRadius: 12,
    elevation: 4,
  },
  avatarImage: {
    width: '100%',
    height: '100%',
  },
  avatarText: { fontSize: 32, fontWeight: '800', color: COLORS.primary },
  cameraBadge: {
    position: 'absolute',
    bottom: 0,
    right: 0,
    width: 22,
    height: 22,
    borderRadius: 11,
    backgroundColor: COLORS.primary,
    borderWidth: 2,
    borderColor: '#FFFFFF',
    alignItems: 'center',
    justifyContent: 'center',
  },
  successBanner: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: '#ECFDF5',
    borderWidth: 1,
    borderColor: 'rgba(16, 185, 129, 0.3)',
    borderRadius: 10,
    paddingHorizontal: 12,
    paddingVertical: 6,
    marginBottom: 10,
    gap: 6,
  },
  successBannerText: {
    color: '#047857',
    fontSize: 12,
    fontWeight: '600',
  },
  name: { fontSize: 20, fontWeight: '700', color: COLORS.text, marginBottom: 3 },
  email: { fontSize: 13, color: COLORS.textSecondary, marginBottom: 10 },
  badgeRow: { flexDirection: 'row', gap: 8 },
  sectionTitle: { fontSize: 14, fontWeight: '700', color: COLORS.text, letterSpacing: 0.3, marginBottom: 12, textTransform: 'uppercase', alignSelf: 'flex-start' },
  detailRow: {
    width: '100%',
    flexDirection: 'row',
    justifyContent: 'space-between',
    paddingVertical: 10,
    borderBottomWidth: 1,
    borderBottomColor: '#E2E8F0',
  },
  detailLabel: { fontSize: 13, color: COLORS.textMuted },
  detailValue: { fontSize: 13, color: COLORS.text, fontWeight: '600' },
  logoutButton: { width: '100%', marginTop: 8 },
  errorCard: { alignItems: 'center', width: '100%' },
  errorText: { color: COLORS.danger, fontSize: 14, marginVertical: 8 },
  sectionHeaderRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
    marginBottom: 8,
  },
  sectionIconCircle: {
    width: 36,
    height: 36,
    borderRadius: 10,
    backgroundColor: 'rgba(16, 185, 129, 0.1)',
    alignItems: 'center',
    justifyContent: 'center',
    borderWidth: 1,
    borderColor: 'rgba(16, 185, 129, 0.2)',
  },
  sectionSubtitle: {
    fontSize: 12,
    color: COLORS.textMuted,
  },
  notifDescription: {
    fontSize: 12,
    color: COLORS.textSecondary,
    lineHeight: 18,
    marginTop: 4,
  },
  notifActionBtn: {
    flex: 1,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    paddingVertical: 9,
    paddingHorizontal: 12,
    borderRadius: 8,
    backgroundColor: 'rgba(16, 185, 129, 0.1)',
    borderWidth: 1,
    borderColor: 'rgba(16, 185, 129, 0.25)',
  },
  notifActionBtnText: {
    fontSize: 12,
    fontWeight: '600',
    color: COLORS.primary,
  },
  notifRetryBtn: {
    backgroundColor: 'rgba(255, 255, 255, 0.04)',
    borderColor: 'rgba(255, 255, 255, 0.12)',
  },
  notifRetryBtnText: {
    fontSize: 12,
    fontWeight: '600',
    color: COLORS.textSecondary,
  },
});
