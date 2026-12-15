import React, { useState, useEffect, useCallback } from 'react';
import {
  View,
  Text,
  StyleSheet,
  ScrollView,
  TouchableOpacity,
  TextInput,
  ActivityIndicator,
  Alert,
  RefreshControl,
  Platform,
  Image,
  Linking,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import api from '../../lib/api';
import { useAuth } from '../../context/AuthContext';
import { User } from '../../types';
import { COLORS } from '../../theme/colors';
import { GlassCard, GlassBadge, GlassButton } from '../../components/glass';
import { ProfilePictureModal } from '../../components/profile/ProfilePictureModal';

export const EmployeeProfileScreen = () => {
  const { signOut, updateUser, pushPermissionDenied, requestPushPermissions } = useAuth();

  const [profile, setProfile] = useState<User | null>(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState<string | null>(null);

  // Editable Name State
  const [isEditingName, setIsEditingName] = useState(false);
  const [editedName, setEditedName] = useState('');
  const [savingName, setSavingName] = useState(false);
  const [saveSuccessMessage, setSaveSuccessMessage] = useState<string | null>(null);

  const fetchProfile = useCallback(async (isRefresh = false) => {
    if (!isRefresh) setLoading(true);
    setError(null);
    try {
      const res = await api.get('/auth/me');
      if (res.data && res.data.data) {
        setProfile(res.data.data);
        setEditedName(res.data.data.name || '');
      } else {
        setError('No profile data returned');
      }
    } catch (err: any) {
      setError(err.response?.data?.message || err.message || 'Failed to load profile');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => {
    fetchProfile(false);
  }, [fetchProfile]);

  const onRefresh = () => {
    setRefreshing(true);
    fetchProfile(true);
  };

  const handleSaveName = async () => {
    const trimmed = editedName.trim();
    if (!trimmed) {
      Alert.alert('Validation Error', 'Name cannot be empty.');
      return;
    }

    setSavingName(true);
    setSaveSuccessMessage(null);
    try {
      const res = await api.put('/auth/me', { name: trimmed });
      const updatedData = res.data?.data;
      if (updatedData) {
        setProfile(updatedData);
        setEditedName(updatedData.name);
      } else {
        setProfile(prev => (prev ? { ...prev, name: trimmed } : null));
      }
      updateUser({ name: trimmed });
      setIsEditingName(false);
      setSaveSuccessMessage('Profile name updated successfully.');
      setTimeout(() => setSaveSuccessMessage(null), 3000);
    } catch (err: any) {
      Alert.alert(
        'Update Failed',
        err.response?.data?.message || err.message || 'Could not update profile name.'
      );
    } finally {
      setSavingName(false);
    }
  };

  const handleCancelEdit = () => {
    setEditedName(profile?.name || '');
    setIsEditingName(false);
  };

  // Avatar Modal State & Handler
  const [showAvatarModal, setShowAvatarModal] = useState(false);

  const handleSaveAvatar = async (avatarUrl: string | null) => {
    const trimmedName = (profile?.name || 'Employee').trim();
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

  const handleSignOut = async () => {
    Alert.alert('Sign Out', 'Are you sure you want to sign out of SentinelAI?', [
      { text: 'Cancel', style: 'cancel' },
      {
        text: 'Sign Out',
        style: 'destructive',
        onPress: async () => {
          try {
            await signOut();
          } catch (e: any) {
            console.error('Sign out error:', e);
          }
        },
      },
    ]);
  };

  if (loading && !refreshing) {
    return (
      <View style={styles.center}>
        <ActivityIndicator size="large" color={COLORS.primary} />
        <Text style={styles.loadingText}>Loading profile details...</Text>
      </View>
    );
  }

  if (error && !profile) {
    return (
      <View style={styles.center}>
        <GlassCard style={styles.errorCard} padding={24}>
          <Ionicons name="alert-circle-outline" size={40} color={COLORS.danger} />
          <Text style={styles.errorTitle}>Error Loading Profile</Text>
          <Text style={styles.errorMessage}>{error}</Text>
          <GlassButton
            title="Retry"
            variant="primary"
            onPress={() => fetchProfile(false)}
            style={{ marginTop: 14 }}
          />
        </GlassCard>
      </View>
    );
  }

  const displayDepartment =
    profile?.department && profile.department.trim().length > 0
      ? profile.department
      : 'Enterprise Staff';

  const displayName = profile?.name || 'Employee';
  const avatarLetter = displayName.charAt(0).toUpperCase();
  const accountStatus = (profile?.status || 'ACTIVE').toUpperCase();

  return (
    <>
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
      {/* Profile Overview Card with Large Avatar */}
      <GlassCard highlightGreen={true} style={styles.profileHeaderCard} padding={22}>
        <View style={styles.avatarRow}>
          <TouchableOpacity
            style={styles.largeAvatarContainer}
            onPress={() => setShowAvatarModal(true)}
            activeOpacity={0.8}
          >
            <View style={styles.avatarGlowCircle}>
              {profile?.avatar ? (
                <Image source={{ uri: profile.avatar }} style={styles.avatarImage} />
              ) : (
                <Text style={styles.avatarText}>{avatarLetter}</Text>
              )}
            </View>
            <View style={styles.cameraBadge}>
              <Ionicons name="camera" size={12} color="#FFFFFF" />
            </View>
          </TouchableOpacity>

          <View style={styles.profileInfo}>
            <Text style={styles.profileName} numberOfLines={1}>{displayName}</Text>
            <Text style={styles.profileEmail} numberOfLines={1}>{profile?.email}</Text>
            <View style={styles.badgeRow}>
              <GlassBadge
                label={profile?.role ? profile.role.replace(/_/g, ' ') : 'EMPLOYEE'}
                variant="primary"
                size="sm"
              />
              <GlassBadge
                label={accountStatus}
                variant="success"
                size="sm"
              />
            </View>
          </View>
        </View>
      </GlassCard>

      {saveSuccessMessage && (
        <GlassCard style={styles.successBanner} padding={12}>
          <View style={styles.bannerRow}>
            <Ionicons name="checkmark-circle" size={18} color={COLORS.primary} />
            <Text style={styles.successBannerText}>{saveSuccessMessage}</Text>
          </View>
        </GlassCard>
      )}

      {/* Account Details Glass Card */}
      <GlassCard style={styles.sectionCard} padding={18}>
        <Text style={styles.sectionTitle}>Account & Organization</Text>

        {/* Full Name Field (Editable) */}
        <View style={styles.fieldItem}>
          <View style={styles.fieldHeader}>
            <Text style={styles.fieldLabel}>Full Name</Text>
            {!isEditingName && (
              <TouchableOpacity
                style={styles.editAction}
                onPress={() => setIsEditingName(true)}
                activeOpacity={0.7}
              >
                <Ionicons name="pencil" size={14} color={COLORS.primary} style={{ marginRight: 4 }} />
                <Text style={styles.editText}>Edit</Text>
              </TouchableOpacity>
            )}
          </View>

          {isEditingName ? (
            <View style={styles.editContainer}>
              <TextInput
                style={styles.nameInput}
                value={editedName}
                onChangeText={setEditedName}
                autoFocus
                placeholder="Enter full name"
                placeholderTextColor={COLORS.textMuted}
                selectionColor={COLORS.primary}
              />
              <View style={styles.editButtonsRow}>
                <TouchableOpacity
                  style={[styles.saveBtn, savingName && { opacity: 0.7 }]}
                  onPress={handleSaveName}
                  disabled={savingName}
                >
                  {savingName ? (
                    <ActivityIndicator size="small" color="#ffffff" />
                  ) : (
                    <Text style={styles.saveBtnText}>Save</Text>
                  )}
                </TouchableOpacity>
                <TouchableOpacity
                  style={styles.cancelBtn}
                  onPress={handleCancelEdit}
                  disabled={savingName}
                >
                  <Text style={styles.cancelBtnText}>Cancel</Text>
                </TouchableOpacity>
              </View>
            </View>
          ) : (
            <Text style={styles.fieldValue}>{displayName}</Text>
          )}
        </View>

        <View style={styles.fieldDivider} />

        {/* Email Address */}
        <View style={styles.fieldItem}>
          <View style={styles.fieldHeader}>
            <Text style={styles.fieldLabel}>Corporate Email</Text>
            <View style={styles.lockBadge}>
              <Ionicons name="lock-closed" size={11} color={COLORS.textMuted} style={{ marginRight: 3 }} />
              <Text style={styles.lockBadgeText}>Verified</Text>
            </View>
          </View>
          <Text style={styles.fieldValue}>{profile?.email}</Text>
        </View>

        <View style={styles.fieldDivider} />

        {/* Department */}
        <View style={styles.fieldItem}>
          <Text style={styles.fieldLabel}>Department / Unit</Text>
          <Text style={styles.fieldValue}>{displayDepartment}</Text>
        </View>

        <View style={styles.fieldDivider} />

        {/* Organization Role */}
        <View style={styles.fieldItem}>
          <Text style={styles.fieldLabel}>Access Level</Text>
          <Text style={styles.fieldValue}>
            {profile?.role ? profile.role.replace(/_/g, ' ').toUpperCase() : 'EMPLOYEE'}
          </Text>
        </View>
      </GlassCard>

      {/* Security & Multi-Factor Authentication Section */}
      <GlassCard style={styles.sectionCard} padding={18}>
        <View style={styles.mfaHeaderRow}>
          <View style={styles.mfaIconCircle}>
            <Ionicons name="shield-half-outline" size={22} color={COLORS.primary} />
          </View>
          <View style={styles.mfaHeaderText}>
            <Text style={styles.mfaTitle}>Two-Factor Authentication (MFA)</Text>
            <Text style={styles.mfaSubtitle}>Enterprise Identity Policy</Text>
          </View>
        </View>

        <View style={styles.mfaPolicyBox}>
          <Ionicons name="information-circle-outline" size={18} color={COLORS.info} style={{ marginRight: 8 }} />
          <Text style={styles.mfaPolicyText}>
            Corporate Two-Factor Authentication is enforced and managed by your Enterprise SOC Administrator.
          </Text>
        </View>

        <View style={styles.mfaStatusRow}>
          <Text style={styles.mfaStatusLabel}>Protection Status</Text>
          <GlassBadge label="ENFORCED BY POLICY" variant="success" size="sm" />
        </View>
      </GlassCard>

      {/* Device Notifications Section */}
      <GlassCard style={styles.sectionCard} padding={18}>
        <View style={styles.mfaHeaderRow}>
          <View style={[styles.mfaIconCircle, pushPermissionDenied && { backgroundColor: 'rgba(239, 68, 68, 0.12)', borderColor: 'rgba(239, 68, 68, 0.3)' }]}>
            <Ionicons
              name={pushPermissionDenied ? "notifications-off-outline" : "notifications-outline"}
              size={22}
              color={pushPermissionDenied ? COLORS.danger : COLORS.primary}
            />
          </View>
          <View style={styles.mfaHeaderText}>
            <Text style={styles.mfaTitle}>Device Notifications</Text>
            <Text style={styles.mfaSubtitle}>Push Alert Preferences</Text>
          </View>
        </View>

        <View style={styles.mfaPolicyBox}>
          <Ionicons
            name={pushPermissionDenied ? "alert-circle-outline" : "checkmark-circle-outline"}
            size={18}
            color={pushPermissionDenied ? "#D97706" : COLORS.primary}
            style={{ marginRight: 8 }}
          />
          <Text style={styles.mfaPolicyText}>
            {pushPermissionDenied
              ? 'Push notifications are currently disabled on this device. You will not receive lock screen alerts for assigned security incidents.'
              : 'Push notifications are active. You will receive real-time alerts when incidents are assigned to your team.'}
          </Text>
        </View>

        <View style={styles.mfaStatusRow}>
          <Text style={styles.mfaStatusLabel}>Status</Text>
          <GlassBadge
            label={pushPermissionDenied ? "MUTED / DISABLED" : "ACTIVE"}
            variant={pushPermissionDenied ? "warning" : "success"}
            size="sm"
          />
        </View>

        {pushPermissionDenied && (
          <View style={{ flexDirection: 'row', gap: 10, marginTop: 14 }}>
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
        title="Sign Out of SentinelAI"
        icon="log-out-outline"
        iconPosition="left"
        variant="danger"
        size="lg"
        onPress={handleSignOut}
        style={styles.signOutBtn}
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
  container: {
    flex: 1,
    backgroundColor: 'transparent',
  },
  contentContainer: {
    paddingHorizontal: 16,
    paddingTop: 16,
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
  profileHeaderCard: {
    marginBottom: 16,
  },
  avatarRow: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  largeAvatarContainer: {
    position: 'relative',
    marginRight: 16,
  },
  avatarGlowCircle: {
    width: 64,
    height: 64,
    borderRadius: 32,
    backgroundColor: 'rgba(16, 185, 129, 0.15)',
    borderWidth: 2,
    borderColor: COLORS.primary,
    alignItems: 'center',
    justifyContent: 'center',
    shadowColor: COLORS.primary,
    shadowOffset: { width: 0, height: 4 },
    shadowOpacity: 0.35,
    shadowRadius: 10,
    elevation: 4,
  },
  avatarImage: {
    width: '100%',
    height: '100%',
    borderRadius: 32,
  },
  avatarText: {
    fontSize: 26,
    fontWeight: '800',
    color: COLORS.primary,
  },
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
  profileInfo: {
    flex: 1,
  },
  profileName: {
    fontSize: 18,
    fontWeight: '700',
    color: COLORS.text,
    letterSpacing: -0.3,
    marginBottom: 2,
  },
  profileEmail: {
    fontSize: 13,
    color: COLORS.textSecondary,
    marginBottom: 8,
  },
  badgeRow: {
    flexDirection: 'row',
    gap: 6,
  },
  successBanner: {
    marginBottom: 16,
    borderColor: 'rgba(16, 185, 129, 0.35)',
    backgroundColor: 'rgba(16, 185, 129, 0.10)',
  },
  bannerRow: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  successBannerText: {
    fontSize: 13,
    color: COLORS.brightAccent,
    marginLeft: 8,
    fontWeight: '600',
  },
  sectionCard: {
    marginBottom: 16,
  },
  sectionTitle: {
    fontSize: 15,
    fontWeight: '700',
    color: COLORS.text,
    textTransform: 'uppercase',
    letterSpacing: 0.3,
    marginBottom: 14,
  },
  fieldItem: {
    paddingVertical: 4,
  },
  fieldHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 4,
  },
  fieldLabel: {
    fontSize: 12,
    color: COLORS.textMuted,
    fontWeight: '500',
  },
  fieldValue: {
    fontSize: 15,
    fontWeight: '600',
    color: COLORS.text,
  },
  fieldDivider: {
    height: 1,
    backgroundColor: COLORS.glassBorderSubtle,
    marginVertical: 10,
  },
  editAction: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  editText: {
    fontSize: 12,
    color: COLORS.primary,
    fontWeight: '600',
  },
  editContainer: {
    marginTop: 6,
  },
  nameInput: {
    backgroundColor: COLORS.glassInput,
    borderWidth: 1,
    borderColor: COLORS.primary,
    borderRadius: 10,
    paddingHorizontal: 12,
    paddingVertical: 8,
    color: COLORS.text,
    fontSize: 15,
    marginBottom: 8,
  },
  editButtonsRow: {
    flexDirection: 'row',
    gap: 8,
  },
  saveBtn: {
    backgroundColor: COLORS.primary,
    paddingVertical: 7,
    paddingHorizontal: 14,
    borderRadius: 8,
  },
  saveBtnText: {
    color: COLORS.white,
    fontWeight: '700',
    fontSize: 13,
  },
  cancelBtn: {
    paddingVertical: 7,
    paddingHorizontal: 14,
    borderRadius: 8,
    backgroundColor: COLORS.glassSecondary,
    borderWidth: 1,
    borderColor: COLORS.glassBorderSubtle,
  },
  cancelBtnText: {
    color: COLORS.textSecondary,
    fontSize: 13,
  },
  lockBadge: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  lockBadgeText: {
    fontSize: 11,
    color: COLORS.textMuted,
  },
  mfaHeaderRow: {
    flexDirection: 'row',
    alignItems: 'center',
    marginBottom: 12,
  },
  mfaIconCircle: {
    width: 40,
    height: 40,
    borderRadius: 20,
    backgroundColor: 'rgba(16, 185, 129, 0.15)',
    alignItems: 'center',
    justifyContent: 'center',
    marginRight: 12,
    borderWidth: 1,
    borderColor: COLORS.glassBorderGreen,
  },
  mfaHeaderText: {
    flex: 1,
  },
  mfaTitle: {
    fontSize: 15,
    fontWeight: '700',
    color: COLORS.text,
  },
  mfaSubtitle: {
    fontSize: 12,
    color: COLORS.textSecondary,
  },
  mfaPolicyBox: {
    flexDirection: 'row',
    padding: 12,
    borderRadius: 12,
    backgroundColor: COLORS.glassSecondary,
    borderWidth: 1,
    borderColor: COLORS.glassBorderSubtle,
    marginBottom: 12,
  },
  mfaPolicyText: {
    flex: 1,
    fontSize: 12,
    color: COLORS.textSecondary,
    lineHeight: 17,
  },
  mfaStatusRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  mfaStatusLabel: {
    fontSize: 13,
    color: COLORS.textMuted,
  },
  signOutBtn: {
    marginTop: 8,
    marginBottom: 20,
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
  notifActionBtn: {
    flex: 1,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    paddingVertical: 10,
    paddingHorizontal: 14,
    borderRadius: 10,
    backgroundColor: 'rgba(16, 185, 129, 0.1)',
    borderWidth: 1,
    borderColor: 'rgba(16, 185, 129, 0.25)',
  },
  notifActionBtnText: {
    fontSize: 13,
    fontWeight: '600',
    color: COLORS.primary,
  },
  notifRetryBtn: {
    backgroundColor: 'rgba(255, 255, 255, 0.04)',
    borderColor: 'rgba(255, 255, 255, 0.12)',
  },
  notifRetryBtnText: {
    fontSize: 13,
    fontWeight: '600',
    color: COLORS.textSecondary,
  },
});
