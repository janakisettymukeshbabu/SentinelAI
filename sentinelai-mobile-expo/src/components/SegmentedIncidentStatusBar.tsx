import React, { useEffect, useRef } from 'react';
import {
  View,
  Text,
  StyleSheet,
  Animated,
  TouchableOpacity,
  StyleProp,
  ViewStyle,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { IncidentStatus } from '../types';

export interface StageConfig {
  key: string;
  label: string;
  shortLabel: string;
  statusValue: string;
}

const STAGES: StageConfig[] = [
  { key: 'open', label: 'Open', shortLabel: 'OPEN', statusValue: 'open' },
  { key: 'assigned', label: 'Assigned', shortLabel: 'ASSIGNED', statusValue: 'assigned' },
  { key: 'in_progress', label: 'In Progress', shortLabel: 'IN PROGRESS', statusValue: 'in_progress' },
  { key: 'resolved', label: 'Resolved', shortLabel: 'RESOLVED', statusValue: 'resolved' },
  { key: 'closed', label: 'Closed', shortLabel: 'CLOSED', statusValue: 'closed' },
];

export interface SegmentedIncidentStatusBarProps {
  status: IncidentStatus;
  containerStyle?: StyleProp<ViewStyle>;
  onStatusPress?: (status: string) => void;
  interactive?: boolean;
  disabled?: boolean;
}

/**
 * Normalizes an incident status string to its 0-indexed lifecycle position.
 * Returns -1 if unknown or 'pending' (administrative hold).
 */
export const getStageIndex = (status?: string | null): number => {
  if (!status) return 0;
  const normalized = status.trim().toLowerCase();
  switch (normalized) {
    case 'open':
      return 0;
    case 'assigned':
      return 1;
    case 'in_progress':
    case 'inprogress':
      return 2;
    case 'resolved':
      return 3;
    case 'closed':
      return 4;
    default:
      return 0;
  }
};

export const SegmentedIncidentStatusBar: React.FC<SegmentedIncidentStatusBarProps> = ({
  status,
  containerStyle,
  onStatusPress,
  interactive = false,
  disabled = false,
}) => {
  const normalizedStatus = (status || 'open').trim().toLowerCase();
  const isHoldPending = normalizedStatus === 'pending';
  const currentIndex = getStageIndex(normalizedStatus);

  // Animated progress ratio (0.0 to 1.0)
  const progressAnim = useRef(new Animated.Value(Math.max(0, currentIndex) / (STAGES.length - 1))).current;
  const pulseAnim = useRef(new Animated.Value(1)).current;

  useEffect(() => {
    const targetRatio = Math.max(0, currentIndex) / (STAGES.length - 1);
    Animated.timing(progressAnim, {
      toValue: targetRatio,
      duration: 450,
      useNativeDriver: false,
    }).start();

    // Pulse animation on the active node
    const pulseLoop = Animated.loop(
      Animated.sequence([
        Animated.timing(pulseAnim, {
          toValue: 1.15,
          duration: 900,
          useNativeDriver: true,
        }),
        Animated.timing(pulseAnim, {
          toValue: 1.0,
          duration: 900,
          useNativeDriver: true,
        }),
      ])
    );

    pulseLoop.start();

    return () => {
      pulseLoop.stop();
    };
  }, [currentIndex, progressAnim, pulseAnim]);

  const currentStage = STAGES[currentIndex] || STAGES[0];

  const handlePressStage = (stage: StageConfig) => {
    if (!interactive || disabled || !onStatusPress) return;
    onStatusPress(stage.statusValue);
  };

  const progressInterpolate = progressAnim.interpolate({
    inputRange: [0, 1],
    outputRange: ['0%', '100%'],
  });

  return (
    <View
      style={[styles.wrapper, containerStyle]}
      accessible={true}
      accessibilityRole="progressbar"
      accessibilityValue={{ min: 0, max: STAGES.length - 1, now: currentIndex }}
      accessibilityLabel={`Incident Lifecycle: Stage ${currentIndex + 1} of ${STAGES.length}, currently ${currentStage.label}.${
        isHoldPending ? ' Incident is currently on administrative hold.' : ''
      }`}
    >
      {/* Header bar: Title & Current Stage Badge */}
      <View style={styles.headerRow}>
        <View style={styles.titleWithIcon}>
          <Ionicons name="git-commit-outline" size={16} color="#0284c7" style={{ marginRight: 6 }} />
          <Text style={styles.cardTitle}>Incident Progress</Text>
        </View>

        <View style={styles.badgeRow}>
          {isHoldPending && (
            <View style={[styles.statusBadge, styles.holdBadge]}>
              <Ionicons name="pause-circle-outline" size={12} color="#b45309" style={{ marginRight: 4 }} />
              <Text style={styles.holdBadgeText}>ON HOLD</Text>
            </View>
          )}

          <View
            style={[
              styles.statusBadge,
              currentIndex === 4
                ? styles.closedBadge
                : currentIndex === 3
                ? styles.resolvedBadge
                : styles.activeBadge,
            ]}
          >
            <Text
              style={[
                styles.statusBadgeText,
                currentIndex === 4
                  ? styles.closedBadgeText
                  : currentIndex === 3
                  ? styles.resolvedBadgeText
                  : styles.activeBadgeText,
              ]}
            >
              {currentStage.label}
            </Text>
          </View>
        </View>
      </View>

      {/* Progress Track & Nodes Container */}
      <View style={styles.trackContainer}>
        {/* Background Grey Line */}
        <View style={styles.trackBackground} />

        {/* Animated Active Line */}
        <Animated.View style={[styles.trackFill, { width: progressInterpolate }]} />

        {/* Segments / Nodes */}
        <View style={styles.nodesContainer}>
          {STAGES.map((stage, idx) => {
            const isCompleted = idx < currentIndex || (idx === currentIndex && currentIndex === 4);
            const isActive = idx === currentIndex && currentIndex !== 4;
            const isPending = idx > currentIndex;

            return (
              <TouchableOpacity
                key={stage.key}
                activeOpacity={interactive && !disabled ? 0.7 : 1}
                onPress={() => handlePressStage(stage)}
                style={styles.nodeColumn}
                accessibilityRole={interactive ? 'button' : 'none'}
                accessibilityLabel={`${stage.label}: ${
                  isCompleted ? 'Completed' : isActive ? 'Current Active Stage' : 'Pending'
                }`}
              >
                {/* Node Circle */}
                <View style={styles.nodeWrapper}>
                  {isActive && (
                    <Animated.View
                      style={[
                        styles.activePulseRing,
                        { transform: [{ scale: pulseAnim }] },
                      ]}
                    />
                  )}

                  <View
                    style={[
                      styles.nodeBase,
                      isCompleted && styles.nodeCompleted,
                      isActive && styles.nodeActive,
                      isPending && styles.nodePending,
                    ]}
                  >
                    {isCompleted ? (
                      <Ionicons name="checkmark" size={13} color="#ffffff" />
                    ) : isActive ? (
                      <View style={styles.innerActiveDot} />
                    ) : (
                      <View style={styles.innerPendingDot} />
                    )}
                  </View>
                </View>

                {/* Text Label */}
                <Text
                  style={[
                    styles.nodeLabel,
                    isCompleted && styles.nodeLabelCompleted,
                    isActive && styles.nodeLabelActive,
                    isPending && styles.nodeLabelPending,
                  ]}
                  numberOfLines={2}
                >
                  {stage.shortLabel}
                </Text>
              </TouchableOpacity>
            );
          })}
        </View>
      </View>
    </View>
  );
};

const styles = StyleSheet.create({
  wrapper: {
    backgroundColor: 'rgba(255, 255, 255, 0.08)',
    borderRadius: 20,
    paddingVertical: 18,
    paddingHorizontal: 16,
    borderWidth: 1,
    borderColor: 'rgba(255, 255, 255, 0.14)',
    marginBottom: 16,
    shadowColor: '#000000',
    shadowOpacity: 0.35,
    shadowRadius: 14,
    shadowOffset: { width: 0, height: 6 },
    elevation: 3,
  },
  headerRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: 16,
  },
  titleWithIcon: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  cardTitle: {
    fontSize: 13,
    fontWeight: '700',
    color: '#0F172A',
    letterSpacing: 0.5,
    textTransform: 'uppercase',
  },
  badgeRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
  },
  statusBadge: {
    paddingHorizontal: 9,
    paddingVertical: 3,
    borderRadius: 12,
    flexDirection: 'row',
    alignItems: 'center',
  },
  activeBadge: {
    backgroundColor: '#ECFDF5',
    borderWidth: 1,
    borderColor: 'rgba(16, 185, 129, 0.40)',
  },
  activeBadgeText: {
    color: '#047857',
    fontSize: 11,
    fontWeight: '700',
  },
  resolvedBadge: {
    backgroundColor: '#ECFDF5',
    borderWidth: 1,
    borderColor: 'rgba(16, 185, 129, 0.40)',
  },
  resolvedBadgeText: {
    color: '#047857',
    fontSize: 11,
    fontWeight: '700',
  },
  closedBadge: {
    backgroundColor: '#F1F5F9',
    borderWidth: 1,
    borderColor: '#E2E8F0',
  },
  closedBadgeText: {
    color: '#475569',
    fontSize: 11,
    fontWeight: '700',
  },
  holdBadge: {
    backgroundColor: '#FFFBEB',
    borderWidth: 1,
    borderColor: 'rgba(245, 158, 11, 0.35)',
  },
  holdBadgeText: {
    color: '#B45309',
    fontSize: 10,
    fontWeight: '700',
  },
  statusBadgeText: {
    fontSize: 11,
    fontWeight: '700',
  },
  trackContainer: {
    position: 'relative',
    paddingTop: 8,
    paddingBottom: 4,
  },
  trackBackground: {
    position: 'absolute',
    top: 20,
    left: '8%',
    right: '8%',
    height: 3,
    backgroundColor: '#E2E8F0',
    borderRadius: 2,
    zIndex: 1,
  },
  trackFill: {
    position: 'absolute',
    top: 20,
    left: '8%',
    maxWidth: '84%',
    height: 3,
    backgroundColor: '#10B981',
    borderRadius: 2,
    zIndex: 2,
  },
  nodesContainer: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'flex-start',
    zIndex: 3,
  },
  nodeColumn: {
    alignItems: 'center',
    width: '20%',
  },
  nodeWrapper: {
    width: 32,
    height: 32,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: 6,
  },
  activePulseRing: {
    position: 'absolute',
    width: 32,
    height: 32,
    borderRadius: 16,
    backgroundColor: 'rgba(16, 185, 129, 0.20)',
  },
  nodeBase: {
    width: 24,
    height: 24,
    borderRadius: 12,
    alignItems: 'center',
    justifyContent: 'center',
    borderWidth: 2,
  },
  nodeCompleted: {
    backgroundColor: '#047857',
    borderColor: '#10B981',
  },
  nodeActive: {
    backgroundColor: '#10B981',
    borderColor: '#059669',
    width: 26,
    height: 26,
    borderRadius: 13,
  },
  nodePending: {
    backgroundColor: '#F8FAFC',
    borderColor: '#CBD5E1',
  },
  innerActiveDot: {
    width: 8,
    height: 8,
    borderRadius: 4,
    backgroundColor: '#FFFFFF',
  },
  innerPendingDot: {
    width: 6,
    height: 6,
    borderRadius: 3,
    backgroundColor: '#94A3B8',
  },
  nodeLabel: {
    fontSize: 9.5,
    textAlign: 'center',
    lineHeight: 12,
  },
  nodeLabelCompleted: {
    color: '#047857',
    fontWeight: '700',
  },
  nodeLabelActive: {
    color: '#047857',
    fontWeight: '800',
  },
  nodeLabelPending: {
    color: '#64748B',
    fontWeight: '500',
  },
});

export default SegmentedIncidentStatusBar;
