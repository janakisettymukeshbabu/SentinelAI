import React from 'react';
import { View, StyleSheet, StyleProp, ViewStyle } from 'react-native';
import { COLORS } from '../theme/colors';

interface AmbientGlowProps {
  top?: number;
  left?: number;
  right?: number;
  bottom?: number;
  size?: number;
  color?: string;
  opacity?: number;
  style?: StyleProp<ViewStyle>;
}

/**
 * AmbientGlow
 *
 * Provides soft, subtle cybersecurity ambient lighting in the background.
 * Uses pure soft radial blur appearance without excessive neon or gaming RGB.
 */
export const AmbientGlow: React.FC<AmbientGlowProps> = ({
  top,
  left,
  right,
  bottom,
  size = 280,
  color = COLORS.primary,
  opacity = 0.12,
  style,
}) => {
  return (
    <View
      pointerEvents="none"
      style={[
        styles.glow,
        {
          width: size,
          height: size,
          borderRadius: size / 2,
          backgroundColor: color,
          opacity,
          top,
          left,
          right,
          bottom,
        },
        style,
      ]}
    />
  );
};

const styles = StyleSheet.create({
  glow: {
    position: 'absolute',
    // Soft shadow projection simulates radial dispersion
    shadowColor: COLORS.primary,
    shadowOffset: { width: 0, height: 0 },
    shadowOpacity: 0.8,
    shadowRadius: 100,
    elevation: 0,
  },
});
