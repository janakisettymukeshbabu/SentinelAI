import React, { createContext, useContext, useEffect, useState, useCallback, useRef } from 'react';
import axios from 'axios';
import { setOnNetworkStateCallback, API_URL } from '../lib/api';

interface NetworkContextType {
  isOffline: boolean;
  isChecking: boolean;
  checkConnection: () => Promise<boolean>;
}

const NetworkContext = createContext<NetworkContextType>({
  isOffline: false,
  isChecking: false,
  checkConnection: async () => true,
});

export const NetworkProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [isOffline, setIsOffline] = useState(false);
  const [isChecking, setIsChecking] = useState(false);
  const recoveryTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  const checkConnection = useCallback(async (): Promise<boolean> => {
    setIsChecking(true);
    try {
      // Lightweight probe to backend or connectivity check with short 4s timeout
      const probeUrl = `${API_URL}/actuator/health`;
      await axios.get(probeUrl, { timeout: 4000 });
      setIsOffline(false);
      setIsChecking(false);
      return true;
    } catch (err: any) {
      // If server responded with ANY HTTP status code (even 401/403/404/500), network is connected!
      if (err.response) {
        setIsOffline(false);
        setIsChecking(false);
        return true;
      }
      // Only true network errors / timeouts mean offline
      setIsOffline(true);
      setIsChecking(false);
      return false;
    }
  }, []);

  useEffect(() => {
    // Listen to network state events directly from Axios interceptor
    setOnNetworkStateCallback((isOnline) => {
      setIsOffline(!isOnline);

      // If we went offline, schedule a single lightweight ping after 10s to detect recovery
      if (!isOnline && !recoveryTimerRef.current) {
        recoveryTimerRef.current = setTimeout(() => {
          recoveryTimerRef.current = null;
          checkConnection().catch(() => {});
        }, 10000);
      }
    });

    return () => {
      setOnNetworkStateCallback(null);
      if (recoveryTimerRef.current) {
        clearTimeout(recoveryTimerRef.current);
      }
    };
  }, [checkConnection]);

  return (
    <NetworkContext.Provider value={{ isOffline, isChecking, checkConnection }}>
      {children}
    </NetworkContext.Provider>
  );
};

export const useNetwork = () => useContext(NetworkContext);
