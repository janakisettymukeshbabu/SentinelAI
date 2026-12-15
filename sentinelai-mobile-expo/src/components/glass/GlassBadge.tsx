import React from 'react';
import { View, Text, StyleSheet, StyleProp, ViewStyle, TextStyle } from 'react-native';
import { COLORS } from '../../theme/colors';

export interface GlassBadgeProps {
  label: string;
  variant?: 'success' | 'warning' | 'danger' | 'info' | 'neutral' | 'primary';
  size?: 'sm' | 'md';
  showDot?: boolean;
  style?: StyleProp<ViewStyle>;
  textStyle?: StyleProp<TextStyle>;
}

export const GlassBadge: React.FC<GlassBadgeProps> = ({
  label,
  variant = 'neutral',
  size = 'md',
  showDot = true,
  style,
  textStyle,
}) => {
  const getColors = () => {
    switch (variant) {
      case 'success':
        return {
          bg: '#ECFDF5',
          border: 'rgba(16, 185, 129, 0.35)',
          text: '#047857',
          dot: COLORS.primary,
        };
      case 'warning':
        return {
          bg: '#FFFBEB',
          border: 'rgba(245, 158, 11, 0.35)',
          text: '#B45309',
          dot: COLORS.warning,
        };
      case 'danger':
        return {
          bg: '#FEF2F2',
          border: 'rgba(239, 68, 68, 0.35)',
          text: '#B91C1C',
          dot: COLORS.danger,
        };
      case 'info':
        return {
          bg: '#F0F9FF',
          border: 'rgba(14, 165, 233, 0.35)',
          text: '#0369A1',
          dot: COLORS.info,
        };
      case 'primary':
        return {
          bg: '#ECFDF5',
          border: 'rgba(16, 185, 129, 0.40)',
          text: '#047857',
          dot: COLORS.primary,
        };
      case 'neutral':
      default:
        return {
          bg: '#F1F5F9',
          border: '#E2E8F0',
          text: COLORS.textSecondary,
          dot: COLORS.textMuted,
        };
    }
  };

  const c = getColors();

  return (
    <View
      style={[
        styles.badge,
        styles[size],
        { backgroundColor: c.bg, borderColor: c.border },
        style,
      ]}
    >
      {showDot && <View style={[styles.dot, { backgroundColor: c.dot }]} />}
      <Text style={[styles.text, styles[`${size}Text`], { color: c.text }, textStyle]}>
        {label}
      </Text>
    </View>
  );
};

const styles = StyleSheet.create({
  badge: {
    flexDirection: 'row',
    alignItems: 'center',
    alignSelf: 'flex-start',
    borderWidth: 1,
    borderRadius: 20,
  },
  sm: {
    paddingVertical: 3,
    paddingHorizontal: 8,
  },
  md: {
    paddingVertical: 4,
    paddingHorizontal: 10,
  },
  dot: {
    width: 6,
    height: 6,
    borderRadius: 3,
    marginRight: 6,
  },
  text: {
    fontWeight: '700',
    letterSpacing: 0.3,
  },
  smText: {
    fontSize: 10,
  },
  mdText: {
    fontSize: 11,
  },
});
