import React, { useState } from 'react';
import {
  View,
  Text,
  StyleSheet,
  ScrollView,
  TextInput,
  TouchableOpacity,
  Alert,
  Platform,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { useNavigation } from '@react-navigation/native';
import api from '../../lib/api';
import { useAuth } from '../../context/AuthContext';
import { COLORS } from '../../theme/colors';
import { GlassCard, GlassButton } from '../../components/glass';

const CATEGORIES = [
  { id: 'phishing', label: 'Phishing', icon: 'mail-unread-outline' as const },
  { id: 'malware', label: 'Malware', icon: 'bug-outline' as const },
  { id: 'unauthorized_access', label: 'Unauthorized Access', icon: 'key-outline' as const },
  { id: 'social_engineering', label: 'Social Engineering', icon: 'people-outline' as const },
  { id: 'data_breach', label: 'Data Breach', icon: 'alert-circle-outline' as const },
  { id: 'ransomware', label: 'Ransomware', icon: 'lock-closed-outline' as const },
  { id: 'ddos', label: 'DDoS Attack', icon: 'pulse-outline' as const },
  { id: 'insider_threat', label: 'Insider Threat', icon: 'eye-outline' as const },
  { id: 'vulnerability_exploit', label: 'Vulnerability', icon: 'warning-outline' as const },
  { id: 'other', label: 'Other Concern', icon: 'help-circle-outline' as const },
];

const SEVERITIES = [
  { id: 'low', label: 'Low', color: COLORS.success, desc: 'Minor anomaly' },
  { id: 'medium', label: 'Medium', color: COLORS.warning, desc: 'Noticeable issue' },
  { id: 'high', label: 'High', color: '#F97316', desc: 'Urgent risk' },
  { id: 'critical', label: 'Critical', color: COLORS.danger, desc: 'Severe breach' },
];

export const EmployeeReportIncidentScreen = () => {
  const navigation = useNavigation<any>();
  const { user } = useAuth();

  const [title, setTitle] = useState('');
  const [category, setCategory] = useState('');
  const [severity, setSeverity] = useState('medium');
  const [description, setDescription] = useState('');

  const [isSubmitting, setIsSubmitting] = useState(false);
  const [errorBanner, setErrorBanner] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<{
    title?: string;
    category?: string;
    severity?: string;
    description?: string;
  }>({});

  const validateForm = () => {
    const errors: {
      title?: string;
      category?: string;
      severity?: string;
      description?: string;
    } = {};

    const trimmedTitle = title.trim();
    if (!trimmedTitle) {
      errors.title = 'Title is required.';
    } else if (trimmedTitle.length > 300) {
      errors.title = 'Title cannot exceed 300 characters.';
    }

    if (!category) {
      errors.category = 'Please select an incident category.';
    }

    if (!severity) {
      errors.severity = 'Please select an incident severity.';
    }

    const trimmedDesc = description.trim();
    if (!trimmedDesc) {
      errors.description = 'Description is required.';
    } else if (trimmedDesc.length < 10) {
      errors.description = 'Please provide a more detailed description (at least 10 characters).';
    }

    setFieldErrors(errors);
    return Object.keys(errors).length === 0;
  };

  const handleSubmit = async () => {
    if (isSubmitting) return;

    setErrorBanner(null);

    if (!validateForm()) {
      return;
    }

    setIsSubmitting(true);

    try {
      const payload = {
        title: title.trim(),
        category,
        severity,
        description: description.trim(),
      };

      const response = await api.post('/incidents', payload);
      const createdIncident = response.data?.data;
      const createdId = createdIncident?.id;

      Alert.alert(
        'Incident Reported',
        `Incident ${createdId ? '#' + createdId : ''} has been reported successfully. The security response team has been notified.`,
        [
          {
            text: 'View Issue',
            onPress: () => {
              if (createdId) {
                navigation.navigate('My Issues', {
                  screen: 'IssueDetails',
                  params: { incidentId: createdId },
                });
              } else {
                navigation.navigate('My Issues', {
                  screen: 'MyIssuesList',
                });
              }
            },
          },
        ]
      );
    } catch (err: any) {
      const message =
        err.response?.data?.message ||
        err.message ||
        'Unable to report incident. Please check your connection and try again.';
      setErrorBanner(message);
    } finally {
      setIsSubmitting(false);
    }
  };

  const userDisplayName =
    ('name' in (user || {}) ? (user as any).name : user?.email) || 'Authenticated Employee';

  return (
    <ScrollView
      style={styles.container}
      contentContainerStyle={styles.contentContainer}
      keyboardShouldPersistTaps="handled"
      showsVerticalScrollIndicator={false}
    >
      {/* Intro Header */}
      <GlassCard highlightGreen={true} style={styles.introCard} padding={18}>
        <View style={styles.introRow}>
          <View style={styles.introIconBox}>
            <Ionicons name="shield-checkmark" size={26} color={COLORS.primary} />
          </View>
          <View style={styles.introTextContainer}>
            <Text style={styles.introTitle}>Report a Security Incident</Text>
            <Text style={styles.introSubtitle}>
              Submit suspicious activity or phishing directly to the SentinelAI SOC team.
            </Text>
          </View>
        </View>
      </GlassCard>

      {/* Global Error Banner */}
      {errorBanner && (
        <GlassCard style={styles.errorBanner} padding={12}>
          <View style={styles.errorRow}>
            <Ionicons name="alert-circle" size={18} color={COLORS.danger} />
            <Text style={styles.errorBannerText}>{errorBanner}</Text>
          </View>
        </GlassCard>
      )}

      {/* Form Fields Card */}
      <GlassCard style={styles.formCard} padding={20}>
        {/* Title Field */}
        <View style={styles.fieldGroup}>
          <View style={styles.labelRow}>
            <Text style={styles.label}>
              Incident Title <Text style={styles.requiredMark}>*</Text>
            </Text>
            <Text style={styles.charCount}>{title.length}/300</Text>
          </View>
          <TextInput
            style={[styles.input, fieldErrors.title ? styles.inputError : null]}
            placeholder="e.g., Suspicious phishing email from external vendor"
            placeholderTextColor={COLORS.textMuted}
            value={title}
            onChangeText={(text) => {
              setTitle(text);
              if (fieldErrors.title) setFieldErrors((prev) => ({ ...prev, title: undefined }));
            }}
            maxLength={300}
            editable={!isSubmitting}
            selectionColor={COLORS.primary}
          />
          {fieldErrors.title && <Text style={styles.errorText}>{fieldErrors.title}</Text>}
        </View>

        {/* Category Grid */}
        <View style={styles.fieldGroup}>
          <Text style={styles.label}>
            Incident Category <Text style={styles.requiredMark}>*</Text>
          </Text>
          <View style={styles.categoryGrid}>
            {CATEGORIES.map((cat) => {
              const isSelected = category === cat.id;
              return (
                <TouchableOpacity
                  key={cat.id}
                  style={[styles.categoryTile, isSelected && styles.categoryTileSelected]}
                  onPress={() => {
                    setCategory(cat.id);
                    if (fieldErrors.category) {
                      setFieldErrors((prev) => ({ ...prev, category: undefined }));
                    }
                  }}
                  disabled={isSubmitting}
                  activeOpacity={0.75}
                >
                  <Ionicons
                    name={cat.icon}
                    size={18}
                    color={isSelected ? COLORS.brightAccent : COLORS.textMuted}
                    style={{ marginBottom: 4 }}
                  />
                  <Text
                    style={[styles.categoryLabel, isSelected && styles.categoryLabelSelected]}
                    numberOfLines={1}
                  >
                    {cat.label}
                  </Text>
                </TouchableOpacity>
              );
            })}
          </View>
          {fieldErrors.category && <Text style={styles.errorText}>{fieldErrors.category}</Text>}
        </View>

        {/* Severity Selector */}
        <View style={styles.fieldGroup}>
          <Text style={styles.label}>
            Severity Assessment <Text style={styles.requiredMark}>*</Text>
          </Text>
          <View style={styles.severityRow}>
            {SEVERITIES.map((sev) => {
              const isSelected = severity === sev.id;
              return (
                <TouchableOpacity
                  key={sev.id}
                  style={[
                    styles.severityPill,
                    isSelected && { borderColor: sev.color, backgroundColor: 'rgba(255,255,255,0.08)' },
                  ]}
                  onPress={() => setSeverity(sev.id)}
                  disabled={isSubmitting}
                  activeOpacity={0.75}
                >
                  <View style={[styles.severityDot, { backgroundColor: sev.color }]} />
                  <Text
                    style={[
                      styles.severityText,
                      isSelected && { color: COLORS.white, fontWeight: '700' },
                    ]}
                  >
                    {sev.label}
                  </Text>
                </TouchableOpacity>
              );
            })}
          </View>
        </View>

        {/* Description Field */}
        <View style={styles.fieldGroup}>
          <Text style={styles.label}>
            Detailed Description <Text style={styles.requiredMark}>*</Text>
          </Text>
          <TextInput
            style={[styles.textArea, fieldErrors.description ? styles.inputError : null]}
            placeholder="Describe what occurred, any IOCs (URLs, email addresses, file names), and potential impact..."
            placeholderTextColor={COLORS.textMuted}
            value={description}
            onChangeText={(text) => {
              setDescription(text);
              if (fieldErrors.description) setFieldErrors((prev) => ({ ...prev, description: undefined }));
            }}
            multiline
            numberOfLines={5}
            textAlignVertical="top"
            editable={!isSubmitting}
            selectionColor={COLORS.primary}
          />
          {fieldErrors.description && <Text style={styles.errorText}>{fieldErrors.description}</Text>}
        </View>

        {/* Reporter Info Card */}
        <View style={styles.reporterInfoBox}>
          <Ionicons name="person-circle-outline" size={20} color={COLORS.primary} style={{ marginRight: 8 }} />
          <Text style={styles.reporterInfoText}>
            Reporting as <Text style={{ color: COLORS.text, fontWeight: '600' }}>{userDisplayName}</Text>
          </Text>
        </View>

        {/* Submit Button */}
        <GlassButton
          title={isSubmitting ? 'Transmitting Incident...' : 'Submit Security Report'}
          variant="primary"
          size="lg"
          icon="shield-outline"
          iconPosition="left"
          loading={isSubmitting}
          onPress={handleSubmit}
          style={styles.submitBtn}
        />
      </GlassCard>
    </ScrollView>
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
  introCard: {
    marginBottom: 16,
  },
  introRow: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  introIconBox: {
    width: 46,
    height: 46,
    borderRadius: 23,
    backgroundColor: 'rgba(16, 185, 129, 0.15)',
    alignItems: 'center',
    justifyContent: 'center',
    marginRight: 14,
    borderWidth: 1,
    borderColor: COLORS.glassBorderGreen,
  },
  introTextContainer: {
    flex: 1,
  },
  introTitle: {
    fontSize: 16,
    fontWeight: '700',
    color: COLORS.text,
    marginBottom: 2,
  },
  introSubtitle: {
    fontSize: 13,
    color: COLORS.textSecondary,
    lineHeight: 18,
  },
  errorBanner: {
    marginBottom: 16,
    borderColor: 'rgba(239, 68, 68, 0.35)',
    backgroundColor: 'rgba(239, 68, 68, 0.08)',
  },
  errorRow: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  errorBannerText: {
    flex: 1,
    fontSize: 13,
    color: COLORS.danger,
    marginLeft: 8,
  },
  formCard: {
    marginBottom: 20,
  },
  fieldGroup: {
    marginBottom: 20,
  },
  labelRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 6,
  },
  label: {
    fontSize: 14,
    fontWeight: '600',
    color: COLORS.text,
    marginBottom: 6,
  },
  requiredMark: {
    color: COLORS.danger,
  },
  charCount: {
    fontSize: 12,
    color: COLORS.textMuted,
  },
  input: {
    backgroundColor: COLORS.glassInput,
    borderWidth: 1,
    borderColor: COLORS.glassBorder,
    borderRadius: 14,
    paddingHorizontal: 14,
    paddingVertical: 12,
    fontSize: 15,
    color: COLORS.text,
  },
  textArea: {
    backgroundColor: COLORS.glassInput,
    borderWidth: 1,
    borderColor: COLORS.glassBorder,
    borderRadius: 14,
    paddingHorizontal: 14,
    paddingVertical: 12,
    fontSize: 15,
    color: COLORS.text,
    minHeight: 110,
  },
  inputError: {
    borderColor: COLORS.danger,
  },
  errorText: {
    fontSize: 12,
    color: COLORS.danger,
    marginTop: 4,
  },
  categoryGrid: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: 8,
  },
  categoryTile: {
    width: '48%',
    flexGrow: 1,
    paddingVertical: 10,
    paddingHorizontal: 12,
    borderRadius: 12,
    backgroundColor: COLORS.glassSecondary,
    borderWidth: 1,
    borderColor: COLORS.glassBorderSubtle,
    alignItems: 'center',
    justifyContent: 'center',
  },
  categoryTileSelected: {
    backgroundColor: 'rgba(16, 185, 129, 0.18)',
    borderColor: COLORS.primary,
  },
  categoryLabel: {
    fontSize: 12,
    color: COLORS.textSecondary,
    fontWeight: '500',
  },
  categoryLabelSelected: {
    color: COLORS.brightAccent,
    fontWeight: '700',
  },
  severityRow: {
    flexDirection: 'row',
    gap: 8,
  },
  severityPill: {
    flex: 1,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    paddingVertical: 10,
    borderRadius: 12,
    backgroundColor: COLORS.glassSecondary,
    borderWidth: 1,
    borderColor: COLORS.glassBorderSubtle,
  },
  severityDot: {
    width: 6,
    height: 6,
    borderRadius: 3,
    marginRight: 6,
  },
  severityText: {
    fontSize: 12,
    color: COLORS.textSecondary,
    fontWeight: '600',
  },
  reporterInfoBox: {
    flexDirection: 'row',
    alignItems: 'center',
    padding: 12,
    borderRadius: 12,
    backgroundColor: COLORS.glassSecondary,
    borderWidth: 1,
    borderColor: COLORS.glassBorderSubtle,
    marginBottom: 20,
  },
  reporterInfoText: {
    fontSize: 13,
    color: COLORS.textSecondary,
  },
  submitBtn: {
    width: '100%',
  },
});
