import React from 'react';
import { View, StyleSheet, StyleProp, ViewStyle, Platform } from 'react-native';
import { BlurView } from 'expo-blur';
import { COLORS } from '../../theme/colors';

export interface GlassCardProps {
  children: React.ReactNode;
  style?: StyleProp<ViewStyle>;
  highlightGreen?: boolean;
  intensity?: number;
  borderRadius?: number;
  padding?: number;
}

/**
 * GlassCard
 *
 * Frosted translucent glassmorphism container for White & Green theme.
 * Features:
 * - Real backdrop blur on iOS via BlurView
 * - Translucent frosted white glass surface on Android
 * - Crisp subtle border (rgba(226, 232, 240, 0.95))
 * - Optional Sentinel Green highlighted border (rgba(16, 185, 129, 0.35))
 * - Soft layered elevation
 */
export const GlassCard: React.FC<GlassCardProps> = ({
  children,
  style,
  highlightGreen = false,
  intensity = 25,
  borderRadius = 20,
  padding = 16,
}) => {
  if (Platform.OS === 'ios') {
    return (
      <View
        style={[
          styles.outerContainer,
          { borderRadius },
          highlightGreen && styles.greenHighlighted,
          style,
        ]}
      >
        <BlurView
          intensity={intensity}
          tint="light"
          style={[styles.blurView, { borderRadius, padding }]}
        >
          {children}
        </BlurView>
      </View>
    );
  }

  // Android: use clean, high-performance frosted translucent glass container
  return (
    <View
      style={[
        styles.outerContainer,
        styles.androidContainer,
        { borderRadius, padding },
        highlightGreen && styles.greenHighlighted,
        style,
      ]}
    >
      {children}
    </View>
  );
};

const styles = StyleSheet.create({
  outerContainer: {
    backgroundColor: COLORS.glassPrimary,
    borderWidth: 1,
    borderColor: COLORS.glassBorder,
    overflow: 'hidden',
    shadowColor: '#0F172A',
    shadowOffset: { width: 0, height: 4 },
    shadowOpacity: 0.05,
    shadowRadius: 10,
    elevation: 2,
  },
  androidContainer: {
    backgroundColor: 'rgba(255, 255, 255, 0.92)',
  },
  greenHighlighted: {
    backgroundColor: 'rgba(240, 253, 244, 0.92)',
    borderColor: COLORS.glassBorderGreen,
    shadowColor: COLORS.primary,
    shadowOffset: { width: 0, height: 4 },
    shadowOpacity: 0.12,
    shadowRadius: 10,
    elevation: 3,
  },
  blurView: {
    width: '100%',
  },
});
