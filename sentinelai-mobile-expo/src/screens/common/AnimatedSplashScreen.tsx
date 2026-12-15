import React, { useEffect, useRef } from 'react';
import {
  View,
  Text,
  Image,
  StyleSheet,
  Animated,
  Easing,
  AccessibilityInfo,
  StatusBar,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

export interface AnimatedSplashScreenProps {
  onFinish: () => void;
}

export const AnimatedSplashScreen: React.FC<AnimatedSplashScreenProps> = ({ onFinish }) => {
  // Animation values
  const logoOpacity = useRef(new Animated.Value(0)).current;
  const logoScale = useRef(new Animated.Value(0.85)).current;
  const logoTranslateY = useRef(new Animated.Value(24)).current;
  const textOpacity = useRef(new Animated.Value(0)).current;
  const textTranslateY = useRef(new Animated.Value(10)).current;
  const screenOpacity = useRef(new Animated.Value(1)).current;

  const timerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const isMounted = useRef(true);

  useEffect(() => {
    isMounted.current = true;

    // Check accessibility reduced-motion
    AccessibilityInfo.isReduceMotionEnabled().then((reducedMotion) => {
      if (!isMounted.current) return;

      if (reducedMotion) {
        // Fast-track without motion effects
        logoOpacity.setValue(1);
        logoScale.setValue(1);
        logoTranslateY.setValue(0);
        textOpacity.setValue(1);
        textTranslateY.setValue(0);

        timerRef.current = setTimeout(() => {
          if (isMounted.current) {
            onFinish();
          }
        }, 1200);
        return;
      }

      // Standard Timeline (0.0s – 2.5s)
      Animated.parallel([
        // 0.0 - 0.5s: Logo fades into view
        Animated.timing(logoOpacity, {
          toValue: 1,
          duration: 500,
          easing: Easing.out(Easing.quad),
          useNativeDriver: true,
        }),

        // 0.0 - 1.4s: Logo smoothly scales from 0.85 to 1.0
        Animated.timing(logoScale, {
          toValue: 1,
          duration: 1400,
          easing: Easing.out(Easing.cubic),
          useNativeDriver: true,
        }),

        // 0.5 - 1.4s: Logo gently floats upward (translateY 24 -> -8)
        Animated.sequence([
          Animated.delay(450),
          Animated.timing(logoTranslateY, {
            toValue: -8,
            duration: 950,
            easing: Easing.out(Easing.cubic),
            useNativeDriver: true,
          }),
        ]),

        // 1.2 - 1.8s: Brand text fades in and slides up subtly
        Animated.sequence([
          Animated.delay(1200),
          Animated.parallel([
            Animated.timing(textOpacity, {
              toValue: 1,
              duration: 600,
              easing: Easing.out(Easing.quad),
              useNativeDriver: true,
            }),
            Animated.timing(textTranslateY, {
              toValue: 0,
              duration: 600,
              easing: Easing.out(Easing.cubic),
              useNativeDriver: true,
            }),
          ]),
        ]),
      ]).start();

      // 2.3 - 2.5s: Hold until 2.25s, then smooth screen fade-out to destination
      timerRef.current = setTimeout(() => {
        if (!isMounted.current) return;

        Animated.timing(screenOpacity, {
          toValue: 0,
          duration: 250,
          easing: Easing.in(Easing.quad),
          useNativeDriver: true,
        }).start(() => {
          if (isMounted.current) {
            onFinish();
          }
        });
      }, 2250);
    });

    return () => {
      isMounted.current = false;
      if (timerRef.current) {
        clearTimeout(timerRef.current);
      }
    };
  }, [
    logoOpacity,
    logoScale,
    logoTranslateY,
    textOpacity,
    textTranslateY,
    screenOpacity,
    onFinish,
  ]);

  return (
    <Animated.View style={[styles.container, { opacity: screenOpacity }]}>
      <StatusBar barStyle="light-content" backgroundColor="#0a0f1d" translucent />
      <SafeAreaView style={styles.safeArea}>
        <View style={styles.centerContent}>
          {/* Subtle cybersecurity ambient glow ring behind logo */}
          <View style={styles.ambientGlow} />

          {/* Animated Logo Container */}
          <Animated.View
            style={[
              styles.logoWrapper,
              {
                opacity: logoOpacity,
                transform: [{ scale: logoScale }, { translateY: logoTranslateY }],
              },
            ]}
          >
            <Image
              source={require('../../../assets/images/sentinelai-logo.png')}
              style={styles.logoImage}
              resizeMode="contain"
              accessibilityLabel="SentinelAI Security Shield Logo"
            />
          </Animated.View>

          {/* Animated Typography */}
          <Animated.View
            style={[
              styles.textWrapper,
              {
                opacity: textOpacity,
                transform: [{ translateY: textTranslateY }],
              },
            ]}
          >
            <Text style={styles.brandTitle}>SENTINELAI</Text>
            <View style={styles.subtitleRow}>
              <View style={styles.accentDot} />
              <Text style={styles.brandSubtitle}>INTEGRATED DEFENSE & GRC</Text>
              <View style={styles.accentDot} />
            </View>
          </Animated.View>
        </View>

        {/* Footer Security Badge */}
        <Animated.View style={[styles.footer, { opacity: textOpacity }]}>
          <Text style={styles.footerText}>ENTERPRISE SECURITY PLATFORM</Text>
        </Animated.View>
      </SafeAreaView>
    </Animated.View>
  );
};

const styles = StyleSheet.create({
  container: {
    position: 'absolute',
    top: 0,
    left: 0,
    right: 0,
    bottom: 0,
    backgroundColor: '#0a0f1d', // Deep cybersecurity dark background
    zIndex: 99999,
  },
  safeArea: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
    paddingHorizontal: 24,
  },
  centerContent: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
    width: '100%',
  },
  ambientGlow: {
    position: 'absolute',
    width: 220,
    height: 220,
    borderRadius: 110,
    backgroundColor: 'rgba(2, 132, 199, 0.08)',
    top: '36%',
  },
  logoWrapper: {
    width: 140,
    height: 140,
    justifyContent: 'center',
    alignItems: 'center',
    shadowColor: '#0284c7',
    shadowOffset: { width: 0, height: 8 },
    shadowOpacity: 0.35,
    shadowRadius: 18,
    elevation: 8,
  },
  logoImage: {
    width: 130,
    height: 130,
  },
  textWrapper: {
    alignItems: 'center',
    marginTop: 18,
  },
  brandTitle: {
    fontSize: 28,
    fontWeight: '800',
    color: '#f8fafc',
    letterSpacing: 4,
    fontFamily: undefined, // Uses native system sans-serif font
  },
  subtitleRow: {
    flexDirection: 'row',
    alignItems: 'center',
    marginTop: 8,
  },
  accentDot: {
    width: 4,
    height: 4,
    borderRadius: 2,
    backgroundColor: '#0284c7',
    marginHorizontal: 8,
  },
  brandSubtitle: {
    fontSize: 11,
    fontWeight: '600',
    color: '#38bdf8',
    letterSpacing: 2,
    textTransform: 'uppercase',
  },
  footer: {
    paddingBottom: 24,
    alignItems: 'center',
  },
  footerText: {
    fontSize: 10,
    fontWeight: '600',
    color: '#475569',
    letterSpacing: 1.5,
    textTransform: 'uppercase',
  },
});

export default AnimatedSplashScreen;
