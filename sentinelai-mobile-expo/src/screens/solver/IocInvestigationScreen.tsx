import React, { useState, useEffect } from 'react';
import {
  View,
  Text,
  StyleSheet,
  ScrollView,
  TextInput,
  TouchableOpacity,
  ActivityIndicator,
  Alert,
  Image,
  Linking,
  Platform,
} from 'react-native';
import { useRoute, useNavigation } from '@react-navigation/native';
import { Ionicons } from '@expo/vector-icons';
import api from '../../lib/api';
import { iocService } from '../../api/ioc';
import { IocInvestigation, IocVerdict, IocRiskLevel } from '../../types';
import { COLORS } from '../../theme/colors';
import { GlassCard, GlassBadge, GlassButton } from '../../components/glass';

export const IocInvestigationScreen = () => {
  const route = useRoute<any>();
  const navigation = useNavigation<any>();
  const incidentId = route.params?.incidentId;
  const initialUrl = route.params?.initialUrl || '';

  const [iocValue, setIocValue] = useState(initialUrl);
  const [solverNotes, setSolverNotes] = useState('');
  const [newInvestigationNote, setNewInvestigationNote] = useState('');
  const [investigation, setInvestigation] = useState<IocInvestigation | null>(null);
  const [pastInvestigations, setPastInvestigations] = useState<IocInvestigation[]>([]);
  const [loading, setLoading] = useState(false);
  const [submittingNote, setSubmittingNote] = useState(false);
  const [updatingIncident, setUpdatingIncident] = useState(false);
  const [statusMessage, setStatusMessage] = useState<string | null>(null);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  useEffect(() => {
    if (incidentId) {
      loadPastInvestigations();
    }
  }, [incidentId]);

  const loadPastInvestigations = async () => {
    try {
      const history = await iocService.getIncidentInvestigations(incidentId);
      setPastInvestigations(history);
      if (history.length > 0 && !investigation) {
        setInvestigation(history[0]);
      }
    } catch (err) {
      console.warn('Could not load past investigations:', err);
    }
  };

  const handleAnalyze = async () => {
    if (!iocValue.trim()) {
      Alert.alert('Validation Error', 'Please enter a valid suspicious URL to inspect.');
      return;
    }

    if (!iocValue.toLowerCase().startsWith('http://') && !iocValue.toLowerCase().startsWith('https://')) {
      Alert.alert('Protocol Error', 'URL must begin with http:// or https://');
      return;
    }

    setLoading(true);
    setErrorMessage(null);
    setStatusMessage('Submitting URL to SentinelAI IOC Engine...');

    try {
      setStatusMessage('Querying VirusTotal & threat intelligence providers...');
      const result = await iocService.createInvestigation({
        incidentId,
        iocValue: iocValue.trim(),
        iocType: 'URL',
        solverNotes: solverNotes.trim() || undefined,
      });

      setInvestigation(result);
      setStatusMessage(null);
      await loadPastInvestigations();
    } catch (err: any) {
      const msg = err.response?.data?.message || err.message || 'Investigation request failed';
      setErrorMessage(msg);
      setStatusMessage(null);
    } finally {
      setLoading(false);
    }
  };

  const getVerdictBadgeColor = (verdict?: IocVerdict) => {
    switch (verdict) {
      case 'MALICIOUS':
        return COLORS.danger;
      case 'SUSPICIOUS':
        return COLORS.warning;
      case 'SAFE':
        return COLORS.success;
      default:
        return COLORS.textMuted;
    }
  };

  const getRiskLevelColor = (level?: IocRiskLevel) => {
    switch (level) {
      case 'CRITICAL':
      case 'HIGH':
        return COLORS.danger;
      case 'MEDIUM':
        return COLORS.warning;
      case 'LOW':
        return COLORS.success;
      default:
        return COLORS.textMuted;
    }
  };

  const handleAddInvestigationNote = async () => {
    if (!newInvestigationNote.trim() || !incidentId) {
      Alert.alert('Validation Error', 'Please enter a note before submitting.');
      return;
    }

    setSubmittingNote(true);
    try {
      await api.post(`/incidents/${incidentId}/notes`, { content: newInvestigationNote.trim() });
      setNewInvestigationNote('');
      Alert.alert('Success', 'Investigation note appended to incident timeline.');
      await loadPastInvestigations();
    } catch (err: any) {
      Alert.alert('Error', err.response?.data?.message || err.message || 'Failed to add note');
    } finally {
      setSubmittingNote(false);
    }
  };

  const handleUpdateIncidentStatus = async (status: 'in_progress' | 'resolved' | 'closed') => {
    if (!incidentId) {
      Alert.alert('Error', 'No associated incident ID found.');
      return;
    }

    setUpdatingIncident(true);
    try {
      await api.patch(`/incidents/${incidentId}/status`, { status });
      Alert.alert('Incident Updated', `Incident status updated to ${status.replace('_', ' ').toUpperCase()}`);
    } catch (err: any) {
      Alert.alert('Error', err.response?.data?.message || err.message || 'Failed to update incident status');
    } finally {
      setUpdatingIncident(false);
    }
  };

  return (
    <ScrollView style={styles.container} contentContainerStyle={styles.contentContainer} showsVerticalScrollIndicator={false}>
      {/* Header Banner */}
      <GlassCard highlightGreen={true} style={styles.headerCard} padding={18}>
        <View style={styles.headerTitleRow}>
          <View style={styles.headerIconBox}>
            <Ionicons name="shield-checkmark" size={24} color={COLORS.primary} />
          </View>
          <View style={{ flex: 1 }}>
            <Text style={styles.headerTitle}>Threat & IOC Investigation</Text>
            <Text style={styles.headerSubtitle}>
              Incident #{incidentId ? incidentId.substring(0, 14) : 'N/A'} • Automated Heuristics & AI Verdict
            </Text>
          </View>
        </View>
      </GlassCard>

      {/* Input Section */}
      <GlassCard style={styles.card} padding={18}>
        <View style={styles.iocTypeSelector}>
          <Text style={styles.iocTypeLabel}>Target Entity:</Text>
          <View style={styles.iocTypeBadge}>
            <Text style={styles.iocTypeBadgeText}>SUSPICIOUS URL</Text>
          </View>
        </View>

        <Text style={styles.cardTitle}>Submit Suspicious URL / IOC</Text>
        <Text style={styles.inputHelp}>
          Enter the reported URL or link for deterministic security scanning and telemetry analysis.
        </Text>

        <View style={styles.inputWrapper}>
          <Ionicons name="link-outline" size={18} color={COLORS.primary} style={styles.inputIcon} />
          <TextInput
            style={styles.input}
            placeholder="https://suspicious-domain.com/login"
            placeholderTextColor={COLORS.textMuted}
            value={iocValue}
            onChangeText={setIocValue}
            autoCapitalize="none"
            autoCorrect={false}
            keyboardType="url"
            editable={!loading}
            selectionColor={COLORS.primary}
          />
          {iocValue.length > 0 && !loading && (
            <TouchableOpacity onPress={() => setIocValue('')} style={styles.clearBtn}>
              <Ionicons name="close-circle" size={18} color={COLORS.textMuted} />
            </TouchableOpacity>
          )}
        </View>

        <TextInput
          style={[styles.input, styles.notesInput]}
          placeholder="Analyst notes (optional)"
          placeholderTextColor={COLORS.textMuted}
          value={solverNotes}
          onChangeText={setSolverNotes}
          multiline
          numberOfLines={2}
          editable={!loading}
          selectionColor={COLORS.primary}
        />

        <GlassButton
          title={loading ? 'Analyzing Threat Vector...' : 'Execute Deep Threat Scan'}
          icon="search-outline"
          iconPosition="left"
          variant="primary"
          size="lg"
          loading={loading}
          onPress={handleAnalyze}
          style={{ marginTop: 4 }}
        />
      </GlassCard>

      {/* Status Message */}
      {statusMessage && (
        <GlassCard style={styles.statusBox} padding={12}>
          <View style={styles.statusRow}>
            <ActivityIndicator size="small" color={COLORS.primary} />
            <Text style={styles.statusText}>{statusMessage}</Text>
          </View>
        </GlassCard>
      )}

      {/* Error State Banner */}
      {errorMessage && (
        <GlassCard style={styles.errorBox} padding={12}>
          <View style={styles.statusRow}>
            <Ionicons name="alert-circle" size={20} color={COLORS.danger} style={{ marginRight: 8 }} />
            <Text style={styles.errorText}>{errorMessage}</Text>
          </View>
        </GlassCard>
      )}

      {/* Investigation Results */}
      {investigation && (
        <View style={styles.resultContainer}>
          {/* THREAT ANALYSIS SCORECARD (CYBERSECURITY HIERARCHY) */}
          <GlassCard
            highlightGreen={investigation.verdict === 'SAFE'}
            style={styles.card}
            padding={20}
          >
            <Text style={styles.scorecardHeading}>THREAT ANALYSIS</Text>

            <View style={styles.scoreMeterContainer}>
              <View
                style={[
                  styles.scoreCircle,
                  { borderColor: getVerdictBadgeColor(investigation.verdict) },
                ]}
              >
                <Text style={styles.scoreNumber}>{investigation.riskScore ?? 0}</Text>
                <Text style={styles.scoreUnit}>/ 100</Text>
              </View>

              <View
                style={[
                  styles.verdictBadge,
                  { backgroundColor: getVerdictBadgeColor(investigation.verdict) + '22', borderColor: getVerdictBadgeColor(investigation.verdict) },
                ]}
              >
                <Text
                  style={[
                    styles.verdictText,
                    { color: getVerdictBadgeColor(investigation.verdict) },
                  ]}
                >
                  {investigation.verdict || 'UNKNOWN'}
                </Text>
              </View>

              <Text
                style={[
                  styles.riskLevelText,
                  { color: getRiskLevelColor(investigation.riskLevel) },
                ]}
              >
                RISK LEVEL: {(investigation.riskLevel || 'UNKNOWN').toUpperCase()}
              </Text>
            </View>

            {/* Risk Factors */}
            {investigation.riskFactors && investigation.riskFactors.length > 0 && (
              <View style={styles.factorsSection}>
                <Text style={styles.subHeading}>Detected Threat Indicators</Text>
                {investigation.riskFactors.map((factor, idx) => (
                  <View key={idx} style={styles.factorItem}>
                    <Ionicons name="warning-outline" size={16} color={COLORS.danger} style={{ marginRight: 8, marginTop: 2 }} />
                    <Text style={styles.factorText}>{factor}</Text>
                  </View>
                ))}
              </View>
            )}
          </GlassCard>

          {/* SECURITY EVIDENCE */}
          {investigation.normalizedEvidence && (
            <GlassCard style={styles.card} padding={18}>
              <View style={styles.sectionHeaderRow}>
                <Ionicons name="layers-outline" size={18} color={COLORS.primary} style={{ marginRight: 8 }} />
                <Text style={styles.cardTitle}>SECURITY EVIDENCE & TELEMETRY</Text>
              </View>

              <View style={styles.evidenceGrid}>
                <View style={styles.evidenceRow}>
                  <Text style={styles.evidenceLabel}>Submitted URL:</Text>
                  <Text style={styles.evidenceValue} numberOfLines={1}>
                    {investigation.normalizedEvidence.submittedUrl || investigation.iocValue}
                  </Text>
                </View>
                <View style={styles.evidenceRow}>
                  <Text style={styles.evidenceLabel}>Scan ID:</Text>
                  <Text style={styles.evidenceValue}>
                    {investigation.normalizedEvidence.scanId || investigation.providerScanId || 'N/A'}
                  </Text>
                </View>
                {investigation.normalizedEvidence.domain && (
                  <View style={styles.evidenceRow}>
                    <Text style={styles.evidenceLabel}>Domain:</Text>
                    <Text style={styles.evidenceValue}>{investigation.normalizedEvidence.domain}</Text>
                  </View>
                )}
                {investigation.normalizedEvidence.ipAddress && (
                  <View style={styles.evidenceRow}>
                    <Text style={styles.evidenceLabel}>IP Address:</Text>
                    <Text style={styles.evidenceValue}>
                      {investigation.normalizedEvidence.ipAddress}{' '}
                      {investigation.normalizedEvidence.ipCountry ? `(${investigation.normalizedEvidence.ipCountry})` : ''}
                    </Text>
                  </View>
                )}
                {investigation.normalizedEvidence.server && (
                  <View style={styles.evidenceRow}>
                    <Text style={styles.evidenceLabel}>Server Software:</Text>
                    <Text style={styles.evidenceValue}>{investigation.normalizedEvidence.server}</Text>
                  </View>
                )}
              </View>

              {investigation.urlscanReportUrl && (
                <TouchableOpacity
                  style={styles.reportLinkBtn}
                  onPress={() => Linking.openURL(investigation.urlscanReportUrl!)}
                  activeOpacity={0.8}
                >
                  <Ionicons name="open-outline" size={16} color={COLORS.brightAccent} style={{ marginRight: 6 }} />
                  <Text style={styles.reportLinkText}>Open Full Scan Report</Text>
                </TouchableOpacity>
              )}
            </GlassCard>
          )}

          {/* AI SECURITY ASSESSMENT */}
          {investigation.aiAnalysis && (
            <GlassCard highlightGreen={true} style={styles.card} padding={18}>
              <View style={styles.sectionHeaderRow}>
                <Ionicons name="sparkles" size={18} color={COLORS.brightAccent} style={{ marginRight: 8 }} />
                <Text style={styles.cardTitle}>AI THREAT INTELLIGENCE VERDICT</Text>
              </View>

              {investigation.aiAnalysis.aiThreatType && (
                <View style={styles.aiFieldRow}>
                  <Text style={styles.aiFieldLabel}>Threat Classification:</Text>
                  <Text style={styles.aiFieldValue}>{investigation.aiAnalysis.aiThreatType}</Text>
                </View>
              )}

              <Text style={styles.aiSummaryText}>
                {investigation.aiAnalysis.aiAssessment || investigation.aiAnalysis.threatSummary}
              </Text>
            </GlassCard>
          )}

          {/* RECOMMENDED MITIGATION ACTIONS */}
          {investigation.aiAnalysis && (
            <GlassCard style={styles.card} padding={18}>
              <View style={styles.sectionHeaderRow}>
                <Ionicons name="shield-outline" size={18} color={COLORS.primary} style={{ marginRight: 8 }} />
                <Text style={styles.cardTitle}>RECOMMENDED CONTAINMENT ACTIONS</Text>
              </View>

              {(investigation.aiAnalysis.aiRecommendedInvestigationActions || investigation.aiAnalysis.solverRecommendations || []).map((rec, i) => (
                <View key={i} style={styles.recItem}>
                  <Ionicons name="checkmark-circle-outline" size={16} color={COLORS.primary} style={{ marginRight: 8 }} />
                  <Text style={styles.recText}>{rec}</Text>
                </View>
              ))}
            </GlassCard>
          )}

          {/* INVESTIGATION NOTES */}
          <GlassCard style={styles.card} padding={18}>
            <View style={styles.sectionHeaderRow}>
              <Ionicons name="document-text-outline" size={18} color={COLORS.primary} style={{ marginRight: 8 }} />
              <Text style={styles.cardTitle}>ADD INVESTIGATION NOTE</Text>
            </View>

            <TextInput
              style={[styles.input, styles.notesInput]}
              placeholder="Record forensic findings or containment actions..."
              placeholderTextColor={COLORS.textMuted}
              value={newInvestigationNote}
              onChangeText={setNewInvestigationNote}
              multiline
              numberOfLines={3}
              editable={!submittingNote}
              selectionColor={COLORS.primary}
            />

            <GlassButton
              title={submittingNote ? 'Saving Note...' : 'Append Note to Incident'}
              variant="secondary"
              icon="add-circle-outline"
              iconPosition="left"
              loading={submittingNote}
              onPress={handleAddInvestigationNote}
            />
          </GlassCard>

          {/* INCIDENT LIFECYCLE ACTIONS */}
          <GlassCard style={styles.card} padding={18}>
            <Text style={styles.cardTitle}>UPDATE INCIDENT LIFECYCLE</Text>
            <View style={styles.actionsRow}>
              <GlassButton
                title="Resolve Incident"
                variant="primary"
                icon="checkmark-done"
                loading={updatingIncident}
                onPress={() => handleUpdateIncidentStatus('resolved')}
                style={{ flex: 1 }}
              />
              <GlassButton
                title="In Progress"
                variant="secondary"
                icon="time-outline"
                loading={updatingIncident}
                onPress={() => handleUpdateIncidentStatus('in_progress')}
                style={{ flex: 1 }}
              />
            </View>
          </GlassCard>
        </View>
      )}

      {/* Investigation History */}
      {pastInvestigations.length > 1 && (
        <GlassCard style={styles.card} padding={18}>
          <Text style={styles.cardTitle}>Investigation History ({pastInvestigations.length})</Text>
          {pastInvestigations.map((item, index) => (
            <TouchableOpacity
              key={index}
              style={styles.historyRow}
              onPress={() => setInvestigation(item)}
              activeOpacity={0.8}
            >
              <View style={{ flex: 1 }}>
                <Text style={styles.historyUrl} numberOfLines={1}>{item.iocValue}</Text>
                <Text style={styles.historyDate}>
                  {item.submittedAt ? new Date(item.submittedAt).toLocaleTimeString() : ''}
                </Text>
              </View>
              <GlassBadge
                label={item.verdict || 'UNKNOWN'}
                variant={item.verdict === 'MALICIOUS' ? 'danger' : item.verdict === 'SUSPICIOUS' ? 'warning' : 'success'}
                size="sm"
              />
            </TouchableOpacity>
          ))}
        </GlassCard>
      )}

      {/* Return Button */}
      <GlassButton
        title="Return to Incident Details"
        variant="secondary"
        icon="arrow-back"
        iconPosition="left"
        onPress={() => navigation.goBack()}
        style={{ marginTop: 8 }}
      />
    </ScrollView>
  );
};

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: 'transparent' },
  contentContainer: { padding: 16, paddingBottom: 110 },
  headerCard: { marginBottom: 16 },
  headerTitleRow: { flexDirection: 'row', alignItems: 'center' },
  headerIconBox: {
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
  headerTitle: { fontSize: 18, fontWeight: '800', color: COLORS.text, letterSpacing: -0.3 },
  headerSubtitle: { fontSize: 12, color: COLORS.textSecondary, marginTop: 2 },
  card: { marginBottom: 16 },
  iocTypeSelector: { flexDirection: 'row', alignItems: 'center', marginBottom: 10 },
  iocTypeLabel: { fontSize: 12, color: COLORS.textMuted, marginRight: 8, fontWeight: '600' },
  iocTypeBadge: {
    backgroundColor: 'rgba(16, 185, 129, 0.15)',
    paddingVertical: 2,
    paddingHorizontal: 8,
    borderRadius: 6,
    borderWidth: 1,
    borderColor: COLORS.glassBorderGreen,
  },
  iocTypeBadgeText: { fontSize: 10, fontWeight: '800', color: COLORS.brightAccent },
  cardTitle: { fontSize: 15, fontWeight: '700', color: COLORS.text, marginBottom: 6, letterSpacing: 0.2 },
  inputHelp: { fontSize: 13, color: COLORS.textSecondary, marginBottom: 12, lineHeight: 18 },
  inputWrapper: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: COLORS.glassInput,
    borderWidth: 1,
    borderColor: COLORS.glassBorder,
    borderRadius: 14,
    paddingHorizontal: 12,
    marginBottom: 10,
    height: 48,
  },
  inputIcon: { marginRight: 8 },
  input: { flex: 1, color: COLORS.text, fontSize: 14 },
  notesInput: {
    backgroundColor: COLORS.glassInput,
    borderWidth: 1,
    borderColor: COLORS.glassBorder,
    borderRadius: 14,
    padding: 12,
    marginBottom: 12,
    minHeight: 64,
    textAlignVertical: 'top',
  },
  clearBtn: { padding: 4 },
  statusBox: { marginBottom: 16 },
  statusRow: { flexDirection: 'row', alignItems: 'center' },
  statusText: { color: COLORS.brightAccent, marginLeft: 10, fontSize: 13, fontWeight: '600' },
  errorBox: {
    marginBottom: 16,
    borderColor: 'rgba(239, 68, 68, 0.35)',
    backgroundColor: 'rgba(239, 68, 68, 0.08)',
  },
  errorText: { color: COLORS.danger, fontSize: 13 },
  resultContainer: { marginTop: 4 },
  scorecardHeading: {
    fontSize: 13,
    fontWeight: '800',
    color: COLORS.textMuted,
    textAlign: 'center',
    letterSpacing: 1,
    marginBottom: 14,
  },
  scoreMeterContainer: {
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: 16,
  },
  scoreCircle: {
    width: 100,
    height: 100,
    borderRadius: 50,
    borderWidth: 3,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: 'rgba(5, 11, 22, 0.6)',
    marginBottom: 12,
  },
  scoreNumber: {
    fontSize: 34,
    fontWeight: '800',
    color: COLORS.text,
  },
  scoreUnit: {
    fontSize: 11,
    color: COLORS.textMuted,
    marginTop: -4,
  },
  verdictBadge: {
    paddingHorizontal: 14,
    paddingVertical: 5,
    borderRadius: 14,
    borderWidth: 1,
    marginBottom: 6,
  },
  verdictText: {
    fontWeight: '800',
    fontSize: 13,
    letterSpacing: 0.5,
  },
  riskLevelText: {
    fontSize: 13,
    fontWeight: '700',
    letterSpacing: 0.5,
  },
  factorsSection: {
    borderTopWidth: 1,
    borderTopColor: COLORS.glassBorderSubtle,
    paddingTop: 12,
  },
  subHeading: { fontSize: 13, fontWeight: '700', color: COLORS.text, marginBottom: 8 },
  factorItem: { flexDirection: 'row', alignItems: 'flex-start', marginBottom: 6 },
  factorText: { flex: 1, fontSize: 13, color: COLORS.textSecondary, lineHeight: 18 },
  sectionHeaderRow: { flexDirection: 'row', alignItems: 'center', marginBottom: 12 },
  evidenceGrid: { gap: 8 },
  evidenceRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    paddingVertical: 6,
    borderBottomWidth: 1,
    borderBottomColor: COLORS.glassBorderSubtle,
  },
  evidenceLabel: { fontSize: 13, color: COLORS.textMuted },
  evidenceValue: { fontSize: 13, color: COLORS.text, fontWeight: '600', maxWidth: '60%' },
  reportLinkBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    marginTop: 12,
    paddingVertical: 8,
    borderRadius: 10,
    backgroundColor: 'rgba(16, 185, 129, 0.12)',
    borderWidth: 1,
    borderColor: COLORS.glassBorderGreen,
  },
  reportLinkText: { fontSize: 13, fontWeight: '600', color: COLORS.brightAccent },
  aiFieldRow: { flexDirection: 'row', alignItems: 'center', marginBottom: 8 },
  aiFieldLabel: { fontSize: 13, color: COLORS.textMuted, marginRight: 6 },
  aiFieldValue: { fontSize: 13, color: COLORS.brightAccent, fontWeight: '700' },
  aiSummaryText: { fontSize: 13, color: COLORS.textSecondary, lineHeight: 20 },
  recItem: { flexDirection: 'row', alignItems: 'flex-start', marginBottom: 8 },
  recText: { flex: 1, fontSize: 13, color: COLORS.textSecondary, lineHeight: 18 },
  actionsRow: { flexDirection: 'row', gap: 10, marginTop: 8 },
  historyRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    paddingVertical: 10,
    borderBottomWidth: 1,
    borderBottomColor: COLORS.glassBorderSubtle,
  },
  historyUrl: { fontSize: 13, color: COLORS.text, fontWeight: '600' },
  historyDate: { fontSize: 11, color: COLORS.textMuted, marginTop: 2 },
});
