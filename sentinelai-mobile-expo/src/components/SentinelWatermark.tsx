import React from 'react';
import {
  View,
  Image,
  StyleSheet,
  useWindowDimensions,
  StyleProp,
  ViewStyle,
} from 'react-native';

export interface SentinelWatermarkProps {
  /**
   * Custom opacity override (suggested range: 0.06 to 0.12).
   * Default is 0.08 for a refined, professional logo watermark on white background.
   */
  opacity?: number;
  /**
   * Optional custom container style override.
   */
  style?: StyleProp<ViewStyle>;
  /**
   * Explicit size in pixels (approx 240–300).
   */
  size?: number;
}

/**
 * SentinelWatermark
 *
 * Renders the official SentinelAI logo asset as a subtle, elegant watermark
 * behind the application content.
 *
 * Characteristics:
 * - Uses the official SentinelAI logo asset (sentinelai-logo.png).
 * - Subtle low opacity (~0.08) so text and cards remain 100% legible.
 * - Absolute positioning centered behind screen content.
 * - Non-interactive (`pointerEvents="none"`).
 */
export const SentinelWatermark: React.FC<SentinelWatermarkProps> = ({
  opacity = 0.08,
  style,
  size,
}) => {
  const { width } = useWindowDimensions();

  // Responsive size between 240 and 300dp (defaults to ~270)
  const watermarkSize = size ?? Math.min(Math.max(Math.round(width * 0.65), 240), 300);

  return (
    <View
      pointerEvents="none"
      accessible={false}
      importantForAccessibility="no-hide-descendants"
      aria-hidden={true}
      style={[styles.container, style]}
    >
      <Image
        source={require('../../assets/images/sentinelai-logo.png')}
        style={[
          styles.logo,
          {
            width: watermarkSize,
            height: watermarkSize,
            opacity,
          },
        ]}
        resizeMode="contain"
        fadeDuration={0}
        accessible={false}
      />
    </View>
  );
};

const styles = StyleSheet.create({
  container: {
    position: 'absolute',
    left: 0,
    right: 0,
    top: 0,
    bottom: 0,
    justifyContent: 'center',
    alignItems: 'center',
  },
  logo: {
    // Pure logo watermark
  },
});
