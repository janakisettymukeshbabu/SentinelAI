import React from 'react';
import { View, Text, StyleSheet, TouchableOpacity, StyleProp, ViewStyle } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { GlassCard } from './GlassCard';
import { COLORS } from '../../theme/colors';

export interface GlassStatCardProps {
  count: number | string;
  label: string;
  icon: keyof typeof Ionicons.glyphMap;
  iconColor?: string;
  iconBgColor?: string;
  onPress?: () => void;
  style?: StyleProp<ViewStyle>;
  highlight?: boolean;
}

export const GlassStatCard: React.FC<GlassStatCardProps> = ({
  count,
  label,
  icon,
  iconColor = COLORS.primary,
  iconBgColor = 'rgba(16, 185, 129, 0.15)',
  onPress,
  style,
  highlight = false,
}) => {
  const content = (
    <GlassCard
      highlightGreen={highlight}
      padding={14}
      borderRadius={18}
      style={[styles.card, style]}
    >
      <View style={[styles.iconCircle, { backgroundColor: iconBgColor }]}>
        <Ionicons name={icon} size={20} color={iconColor} />
      </View>
      <Text style={styles.countText}>{count}</Text>
      <Text style={styles.labelText} numberOfLines={1}>{label}</Text>
    </GlassCard>
  );

  if (onPress) {
    return (
      <TouchableOpacity activeOpacity={0.8} onPress={onPress} style={styles.touchable}>
        {content}
      </TouchableOpacity>
    );
  }

  return <View style={styles.touchable}>{content}</View>;
};

const styles = StyleSheet.create({
  touchable: {
    flex: 1,
  },
  card: {
    alignItems: 'center',
    justifyContent: 'center',
  },
  iconCircle: {
    width: 38,
    height: 38,
    borderRadius: 19,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: 8,
    borderWidth: 1,
    borderColor: 'rgba(16, 185, 129, 0.20)',
  },
  countText: {
    fontSize: 22,
    fontWeight: '800',
    color: COLORS.text,
    letterSpacing: -0.5,
  },
  labelText: {
    fontSize: 12,
    fontWeight: '600',
    color: COLORS.textSecondary,
    marginTop: 2,
    textAlign: 'center',
  },
});
