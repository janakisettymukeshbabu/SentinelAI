import { initializeApp, getApp, getApps } from 'firebase/app';
// @ts-ignore
import { initializeAuth, getReactNativePersistence } from 'firebase/auth';
import AsyncStorage from '@react-native-async-storage/async-storage';

const firebaseConfig = {
  apiKey: "AIzaSyCdpYaalUrXVBj4wR2CIaSAGw3kguGtJkc",
  authDomain: "sentine-ai-75ad5.firebaseapp.com",
  projectId: "sentine-ai-75ad5",
  storageBucket: "sentine-ai-75ad5.firebasestorage.app",
  messagingSenderId: "511188973549",
  appId: "1:511188973549:web:56e0642028bd8ec23259e4",
  measurementId: "G-P5F3PYVCVT"
};

const app = getApps().length === 0 ? initializeApp(firebaseConfig) : getApp();

// Initialize Firebase Auth with React Native AsyncStorage persistence
const auth = initializeAuth(app, {
  persistence: getReactNativePersistence(AsyncStorage)
});

export { app, auth };
