import React, { useState } from 'react';
import {
  Modal,
  View,
  Text,
  StyleSheet,
  TouchableOpacity,
  Image,
  ScrollView,
  TextInput,
  ActivityIndicator,
  Alert,
  Platform,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
// expo-image-picker requires a native module that must be included in the
// dev-client build. We lazy-require it so the app never crashes if the current
// build doesn't have it yet.
let ImagePicker: typeof import('expo-image-picker') | null = null;
try {
  ImagePicker = require('expo-image-picker');
} catch {
  // Native module not available in this dev-client build.
  // The Gallery / Camera buttons will prompt the user to rebuild.
  ImagePicker = null;
}
import { GlassCard } from '../glass/GlassCard';
import { GlassButton } from '../glass/GlassButton';
import { COLORS } from '../../theme/colors';

export interface ProfilePictureModalProps {
  visible: boolean;
  onClose: () => void;
  currentAvatar?: string;
  onSaveAvatar: (avatarUrl: string | null) => Promise<void>;
  userInitials: string;
}

const PRESET_AVATARS = [
  { id: '1', label: 'Sentinel', uri: 'https://api.dicebear.com/7.x/bottts/png?seed=SentinelShield&backgroundColor=10b981' },
  { id: '2', label: 'SOC Hunter', uri: 'https://api.dicebear.com/7.x/bottts/png?seed=SocHunter&backgroundColor=059669' },
  { id: '3', label: 'Cyber Ops', uri: 'https://api.dicebear.com/7.x/bottts/png?seed=CyberOperator&backgroundColor=0ea5e9' },
  { id: '4', label: 'Responder', uri: 'https://api.dicebear.com/7.x/bottts/png?seed=IncidentResponder&backgroundColor=6366f1' },
  { id: '5', label: 'Analyst', uri: 'https://api.dicebear.com/7.x/bottts/png?seed=ThreatAnalyst&backgroundColor=14b8a6' },
  { id: '6', label: 'Architect', uri: 'https://api.dicebear.com/7.x/bottts/png?seed=SecurityArchitect&backgroundColor=f59e0b' },
  { id: '7', label: 'Guardian', uri: 'https://api.dicebear.com/7.x/bottts/png?seed=ZeroTrust&backgroundColor=ec4899' },
  { id: '8', label: 'AI Guard', uri: 'https://api.dicebear.com/7.x/bottts/png?seed=AiDefense&backgroundColor=8b5cf6' },
];

export const ProfilePictureModal: React.FC<ProfilePictureModalProps> = ({
  visible,
  onClose,
  currentAvatar,
  onSaveAvatar,
  userInitials,
}) => {
  const [selectedUri, setSelectedUri] = useState<string | null>(currentAvatar || null);
  const [customUrl, setCustomUrl] = useState('');
  const [isCustomMode, setIsCustomMode] = useState(false);
  const [saving, setSaving] = useState(false);
  const [pickingImage, setPickingImage] = useState(false);

  const handleSelectPreset = (uri: string) => {
    setSelectedUri(uri);
    setIsCustomMode(false);
  };

  const handleApplyCustomUrl = () => {
    const trimmed = customUrl.trim();
    if (!trimmed) {
      Alert.alert('Invalid URL', 'Please enter a valid image URL');
      return;
    }
    setSelectedUri(trimmed);
  };

  const handleClearAvatar = () => {
    setSelectedUri(null);
    setCustomUrl('');
    setIsCustomMode(false);
  };

  // ─── Pick from Gallery ──────────────────────────────────────────────────────
  const handlePickFromGallery = async () => {
    if (!ImagePicker) {
      Alert.alert(
        'Rebuild Required',
        'Gallery access requires a new dev-client build that includes expo-image-picker. Run `eas build --profile development` to rebuild, or use a preset avatar / custom URL for now.'
      );
      return;
    }
    setPickingImage(true);
    try {
      const { status } = await ImagePicker.requestMediaLibraryPermissionsAsync();
      if (status !== 'granted') {
        Alert.alert(
          'Permission Required',
          'SentinelAI needs access to your photo library to set a profile picture. Please grant access in your device settings.'
        );
        return;
      }
      const result = await ImagePicker.launchImageLibraryAsync({
        mediaTypes: ImagePicker.MediaTypeOptions.Images,
        allowsEditing: true,
        aspect: [1, 1],
        quality: 0.75,
        base64: true,
      });

      if (!result.canceled && result.assets && result.assets.length > 0) {
        const asset = result.assets[0];
        if (asset.base64) {
          const ext = asset.mimeType === 'image/png' ? 'png' : 'jpeg';
          setSelectedUri(`data:image/${ext};base64,${asset.base64}`);
        } else if (asset.uri) {
          setSelectedUri(asset.uri);
        }
        setIsCustomMode(false);
      }
    } catch (e: any) {
      Alert.alert('Gallery Error', e?.message || 'Failed to open photo library.');
    } finally {
      setPickingImage(false);
    }
  };

  // ─── Take Photo from Camera ─────────────────────────────────────────────────
  const handleTakePhoto = async () => {
    if (!ImagePicker) {
      Alert.alert(
        'Rebuild Required',
        'Camera access requires a new dev-client build that includes expo-image-picker. Run `eas build --profile development` to rebuild, or use a preset avatar / custom URL for now.'
      );
      return;
    }
    setPickingImage(true);
    try {
      const { status } = await ImagePicker.requestCameraPermissionsAsync();
      if (status !== 'granted') {
        Alert.alert(
          'Camera Permission Required',
          'SentinelAI needs camera access to take a profile photo. Please grant access in your device settings.'
        );
        return;
      }
      const result = await ImagePicker.launchCameraAsync({
        allowsEditing: true,
        aspect: [1, 1],
        quality: 0.75,
        base64: true,
      });

      if (!result.canceled && result.assets && result.assets.length > 0) {
        const asset = result.assets[0];
        if (asset.base64) {
          const ext = asset.mimeType === 'image/png' ? 'png' : 'jpeg';
          setSelectedUri(`data:image/${ext};base64,${asset.base64}`);
        } else if (asset.uri) {
          setSelectedUri(asset.uri);
        }
        setIsCustomMode(false);
      }
    } catch (e: any) {
      Alert.alert('Camera Error', e?.message || 'Failed to open camera.');
    } finally {
      setPickingImage(false);
    }
  };

  const handleSave = async () => {
    setSaving(true);
    try {
      await onSaveAvatar(selectedUri);
      onClose();
    } catch (e: any) {
      Alert.alert('Save Failed', e?.message || 'Could not update profile picture.');
    } finally {
      setSaving(false);
    }
  };

  const isLocalImage =
    selectedUri?.startsWith('data:') ||
    selectedUri?.startsWith('file://') ||
    selectedUri?.startsWith('content://');

  return (
    <Modal
      visible={visible}
      transparent
      animationType="fade"
      onRequestClose={onClose}
    >
      <View style={styles.overlay}>
        <GlassCard style={styles.modalCard} padding={22}>

          {/* Header */}
          <View style={styles.headerRow}>
            <View style={styles.headerTitleRow}>
              <Ionicons name="camera-outline" size={20} color={COLORS.primary} style={{ marginRight: 8 }} />
              <Text style={styles.headerTitle}>Change Profile Picture</Text>
            </View>
            <TouchableOpacity onPress={onClose} style={styles.closeBtn}>
              <Ionicons name="close" size={20} color={COLORS.textSecondary} />
            </TouchableOpacity>
          </View>

          {/* Current Preview */}
          <View style={styles.previewContainer}>
            <View style={styles.previewCircle}>
              {selectedUri ? (
                <Image
                  source={{ uri: selectedUri }}
                  style={styles.previewImage}
                  resizeMode="cover"
                />
              ) : (
                <Text style={styles.previewInitials}>{userInitials}</Text>
              )}
            </View>
            <Text style={styles.previewSubtext}>
              {isLocalImage
                ? 'Photo from your device'
                : selectedUri
                ? 'Selected Preset Avatar'
                : 'Default Initials Avatar'}
            </Text>
          </View>

          {/* ── DEVICE PHOTO ACTIONS ── */}
          <View style={styles.deviceActionsRow}>
            <TouchableOpacity
              style={styles.deviceActionBtn}
              onPress={handlePickFromGallery}
              disabled={pickingImage || saving}
              activeOpacity={0.75}
            >
              {pickingImage ? (
                <ActivityIndicator size="small" color={COLORS.primary} />
              ) : (
                <Ionicons name="images-outline" size={20} color={COLORS.primary} />
              )}
              <Text style={styles.deviceActionLabel}>Gallery</Text>
            </TouchableOpacity>

            <TouchableOpacity
              style={styles.deviceActionBtn}
              onPress={handleTakePhoto}
              disabled={pickingImage || saving}
              activeOpacity={0.75}
            >
              <Ionicons name="camera-outline" size={20} color={COLORS.primary} />
              <Text style={styles.deviceActionLabel}>Camera</Text>
            </TouchableOpacity>
          </View>

          <View style={styles.dividerRow}>
            <View style={styles.dividerLine} />
            <Text style={styles.dividerText}>or choose a preset</Text>
            <View style={styles.dividerLine} />
          </View>

          {/* Preset Grid */}
          <Text style={styles.sectionLabel}>Cybersecurity Avatars</Text>
          <ScrollView
            horizontal
            showsHorizontalScrollIndicator={false}
            contentContainerStyle={styles.presetsRow}
          >
            {PRESET_AVATARS.map((preset) => {
              const isSelected = selectedUri === preset.uri;
              return (
                <TouchableOpacity
                  key={preset.id}
                  style={[styles.presetItem, isSelected && styles.presetItemSelected]}
                  onPress={() => handleSelectPreset(preset.uri)}
                  activeOpacity={0.8}
                >
                  <Image source={{ uri: preset.uri }} style={styles.presetImage} />
                  <Text style={[styles.presetLabel, isSelected && styles.presetLabelSelected]}>
                    {preset.label}
                  </Text>
                  {isSelected && (
                    <View style={styles.selectedCheck}>
                      <Ionicons name="checkmark" size={10} color="#FFFFFF" />
                    </View>
                  )}
                </TouchableOpacity>
              );
            })}
          </ScrollView>

          {/* Custom URL Option */}
          <View style={styles.customSection}>
            <TouchableOpacity
              style={styles.toggleCustomRow}
              onPress={() => setIsCustomMode(!isCustomMode)}
              activeOpacity={0.7}
            >
              <Ionicons
                name={isCustomMode ? 'chevron-down' : 'chevron-forward'}
                size={16}
                color={COLORS.textSecondary}
              />
              <Text style={styles.toggleCustomText}>Or paste custom image URL</Text>
            </TouchableOpacity>

            {isCustomMode && (
              <View style={styles.customInputContainer}>
                <TextInput
                  style={styles.customInput}
                  placeholder="https://example.com/avatar.jpg"
                  placeholderTextColor={COLORS.textMuted}
                  value={customUrl}
                  onChangeText={setCustomUrl}
                  autoCapitalize="none"
                  autoCorrect={false}
                />
                <TouchableOpacity
                  style={styles.applyBtn}
                  onPress={handleApplyCustomUrl}
                  activeOpacity={0.8}
                >
                  <Text style={styles.applyBtnText}>Apply</Text>
                </TouchableOpacity>
              </View>
            )}
          </View>

          {/* Action Buttons */}
          <View style={styles.actionsRow}>
            {selectedUri && (
              <TouchableOpacity
                style={styles.resetBtn}
                onPress={handleClearAvatar}
                disabled={saving}
              >
                <Ionicons name="trash-outline" size={16} color={COLORS.danger} />
                <Text style={styles.resetBtnText}>Remove</Text>
              </TouchableOpacity>
            )}

            <View style={{ flex: 1 }} />

            <GlassButton
              title="Cancel"
              variant="secondary"
              size="md"
              onPress={onClose}
              disabled={saving || pickingImage}
              style={{ marginRight: 8, paddingHorizontal: 16 }}
            />

            <GlassButton
              title="Save Photo"
              variant="primary"
              size="md"
              loading={saving}
              onPress={handleSave}
              disabled={pickingImage}
              style={{ paddingHorizontal: 20 }}
            />
          </View>

        </GlassCard>
      </View>
    </Modal>
  );
};

const styles = StyleSheet.create({
  overlay: {
    flex: 1,
    backgroundColor: 'rgba(15, 23, 42, 0.50)',
    justifyContent: 'center',
    alignItems: 'center',
    padding: 16,
  },
  modalCard: {
    width: '100%',
    maxWidth: 440,
    backgroundColor: '#FFFFFF',
    borderRadius: 24,
    shadowColor: '#0F172A',
    shadowOffset: { width: 0, height: 10 },
    shadowOpacity: 0.15,
    shadowRadius: 20,
    elevation: 8,
  },
  headerRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 16,
  },
  headerTitleRow: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  headerTitle: {
    fontSize: 17,
    fontWeight: '700',
    color: COLORS.text,
  },
  closeBtn: {
    padding: 4,
  },
  previewContainer: {
    alignItems: 'center',
    marginBottom: 16,
  },
  previewCircle: {
    width: 86,
    height: 86,
    borderRadius: 43,
    backgroundColor: '#ECFDF5',
    borderWidth: 3,
    borderColor: COLORS.primary,
    alignItems: 'center',
    justifyContent: 'center',
    overflow: 'hidden',
    shadowColor: COLORS.primary,
    shadowOffset: { width: 0, height: 4 },
    shadowOpacity: 0.22,
    shadowRadius: 10,
    elevation: 4,
  },
  previewImage: {
    width: '100%',
    height: '100%',
  },
  previewInitials: {
    fontSize: 34,
    fontWeight: '800',
    color: COLORS.primary,
  },
  previewSubtext: {
    fontSize: 12,
    color: COLORS.textMuted,
    marginTop: 8,
    fontWeight: '500',
  },
  // ── Device Actions ──────────────────────────────────────────────────────────
  deviceActionsRow: {
    flexDirection: 'row',
    gap: 12,
    marginBottom: 16,
  },
  deviceActionBtn: {
    flex: 1,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 8,
    paddingVertical: 12,
    borderRadius: 14,
    backgroundColor: '#F0FDF4',
    borderWidth: 1.5,
    borderColor: 'rgba(16, 185, 129, 0.35)',
  },
  deviceActionLabel: {
    fontSize: 14,
    fontWeight: '700',
    color: COLORS.primary,
  },
  // ── Divider ─────────────────────────────────────────────────────────────────
  dividerRow: {
    flexDirection: 'row',
    alignItems: 'center',
    marginBottom: 12,
    gap: 8,
  },
  dividerLine: {
    flex: 1,
    height: 1,
    backgroundColor: '#E2E8F0',
  },
  dividerText: {
    fontSize: 11,
    color: COLORS.textMuted,
    fontWeight: '600',
    textTransform: 'uppercase',
    letterSpacing: 0.4,
  },
  // ── Presets ─────────────────────────────────────────────────────────────────
  sectionLabel: {
    fontSize: 12,
    fontWeight: '700',
    color: COLORS.textSecondary,
    marginBottom: 8,
    textTransform: 'uppercase',
    letterSpacing: 0.3,
  },
  presetsRow: {
    paddingVertical: 4,
    gap: 10,
    marginBottom: 12,
  },
  presetItem: {
    alignItems: 'center',
    padding: 6,
    borderRadius: 14,
    borderWidth: 2,
    borderColor: '#E2E8F0',
    backgroundColor: '#F8FAFC',
    position: 'relative',
  },
  presetItemSelected: {
    borderColor: COLORS.primary,
    backgroundColor: '#ECFDF5',
  },
  presetImage: {
    width: 48,
    height: 48,
    borderRadius: 24,
    marginBottom: 4,
  },
  presetLabel: {
    fontSize: 10,
    color: COLORS.textSecondary,
    fontWeight: '600',
  },
  presetLabelSelected: {
    color: COLORS.primary,
    fontWeight: '700',
  },
  selectedCheck: {
    position: 'absolute',
    top: 4,
    right: 4,
    width: 16,
    height: 16,
    borderRadius: 8,
    backgroundColor: COLORS.primary,
    alignItems: 'center',
    justifyContent: 'center',
  },
  // ── Custom URL ──────────────────────────────────────────────────────────────
  customSection: {
    marginBottom: 16,
    borderTopWidth: 1,
    borderTopColor: '#F1F5F9',
    paddingTop: 10,
  },
  toggleCustomRow: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingVertical: 2,
  },
  toggleCustomText: {
    fontSize: 13,
    color: COLORS.textSecondary,
    fontWeight: '600',
    marginLeft: 6,
  },
  customInputContainer: {
    flexDirection: 'row',
    alignItems: 'center',
    marginTop: 8,
    gap: 8,
  },
  customInput: {
    flex: 1,
    height: 42,
    backgroundColor: '#F8FAFC',
    borderWidth: 1,
    borderColor: '#E2E8F0',
    borderRadius: 12,
    paddingHorizontal: 12,
    fontSize: 13,
    color: COLORS.text,
  },
  applyBtn: {
    height: 42,
    backgroundColor: '#ECFDF5',
    borderWidth: 1,
    borderColor: 'rgba(16, 185, 129, 0.4)',
    borderRadius: 12,
    paddingHorizontal: 14,
    justifyContent: 'center',
    alignItems: 'center',
  },
  applyBtnText: {
    color: COLORS.primary,
    fontWeight: '700',
    fontSize: 13,
  },
  // ── Bottom actions ──────────────────────────────────────────────────────────
  actionsRow: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  resetBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingVertical: 8,
    paddingHorizontal: 10,
    gap: 4,
  },
  resetBtnText: {
    color: COLORS.danger,
    fontSize: 13,
    fontWeight: '600',
  },
});
