import React from 'react';
import { View, Text, StyleSheet, TouchableOpacity, ActivityIndicator } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { useNetwork } from '../../context/NetworkContext';
import { COLORS } from '../../theme/colors';

export const OfflineBanner: React.FC = () => {
  const { isOffline, isChecking, checkConnection } = useNetwork();
  const insets = useSafeAreaInsets();

  if (!isOffline) {
    return null;
  }

  return (
    <View style={[styles.container, { paddingTop: insets.top > 0 ? insets.top + 4 : 8 }]}>
      <View style={styles.leftContent}>
        <Ionicons name="cloud-offline-outline" size={18} color="#D97706" style={styles.icon} />
        <View style={styles.textContainer}>
          <Text style={styles.title}>Offline Mode</Text>
          <Text style={styles.subtitle}>Working with cached data. Writes paused.</Text>
        </View>
      </View>

      <TouchableOpacity
        style={styles.retryButton}
        onPress={() => checkConnection()}
        disabled={isChecking}
        activeOpacity={0.7}
      >
        {isChecking ? (
          <ActivityIndicator size="small" color="#B45309" />
        ) : (
          <Text style={styles.retryText}>Reconnect</Text>
        )}
      </TouchableOpacity>
    </View>
  );
};

const styles = StyleSheet.create({
  container: {
    backgroundColor: '#FFFBEB',
    borderBottomWidth: 1,
    borderBottomColor: '#FDE68A',
    paddingHorizontal: 16,
    paddingVertical: 10,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    zIndex: 9999,
  },
  leftContent: {
    flexDirection: 'row',
    alignItems: 'center',
    flex: 1,
    marginRight: 8,
  },
  icon: {
    marginRight: 10,
  },
  textContainer: {
    flex: 1,
  },
  title: {
    fontSize: 13,
    fontWeight: '700',
    color: '#92400E',
  },
  subtitle: {
    fontSize: 11,
    color: '#B45309',
    marginTop: 1,
  },
  retryButton: {
    backgroundColor: '#FEF3C7',
    paddingHorizontal: 12,
    paddingVertical: 6,
    borderRadius: 8,
    borderWidth: 1,
    borderColor: '#FCD34D',
  },
  retryText: {
    fontSize: 12,
    fontWeight: '700',
    color: '#92400E',
  },
});
