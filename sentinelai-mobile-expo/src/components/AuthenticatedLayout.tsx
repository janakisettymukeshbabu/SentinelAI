import React from 'react';
import { View, StyleSheet } from 'react-native';
import { SentinelWatermark } from './SentinelWatermark';
import { AmbientGlow } from './AmbientGlow';
import { OfflineBanner } from './common/OfflineBanner';
import { COLORS } from '../theme/colors';

export interface AuthenticatedLayoutProps {
  children: React.ReactNode;
}

/**
 * AuthenticatedLayout
 *
 * Root layout container for authenticated screens across the SentinelAI mobile application.
 *
 * Layering Structure (Z-Order):
 * 1. Screen background: Crisp white slate (#F8FAFC)
 * 2. Ambient green glows: Soft mint dispersion in top-right and mid-left
 * 3. SentinelAI watermark: Official logo watermark (opacity ~0.08, pointerEvents="none")
 * 4. Offline awareness banner (conditionally displayed when network is lost)
 * 5. Cards / content surfaces: Frosted white glass cards
 * 6. Text and data visualizations: High-contrast slate typography
 * 7. Interactive buttons and inputs
 * 8. Navigation headers and floating glass bottom tabs
 */
export const AuthenticatedLayout: React.FC<AuthenticatedLayoutProps> = ({ children }) => {
  return (
    <View style={styles.container}>
      {/* Subtle cybersecurity ambient mint glow */}
      <AmbientGlow
        top={-50}
        right={-50}
        size={320}
        color={COLORS.primary}
        opacity={0.07}
      />
      <AmbientGlow
        top={360}
        left={-80}
        size={260}
        color={COLORS.secondaryGreen}
        opacity={0.06}
      />

      {/* Subtle brand logo watermark */}
      <SentinelWatermark opacity={0.08} />

      {/* Global Offline Mode Banner */}
      <OfflineBanner />

      {/* Screen content */}
      <View style={styles.content}>
        {children}
      </View>
    </View>
  );
};

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: COLORS.background,
    position: 'relative',
  },
  content: {
    flex: 1,
    backgroundColor: 'transparent',
  },
});
