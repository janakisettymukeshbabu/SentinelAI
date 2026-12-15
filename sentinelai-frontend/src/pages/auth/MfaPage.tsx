import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { motion } from 'framer-motion';
import { Shield, Loader2, ArrowLeft } from 'lucide-react';
import { useAuth } from '@/context/AuthContext';
import { extractErrorMessage } from '@/lib/apiClient';
import { TotpMultiFactorGenerator } from 'firebase/auth';

export default function MfaPage() {
  const navigate = useNavigate();

  const { mfaResolver, loginWithFirebase, setMfaResolver } = useAuth();
  const [code, setCode] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState('');

  // No mfaResolver means this page was reached directly rather than via a real
  // login that returned multi-factor-auth-required.
  useEffect(() => {
    if (!mfaResolver) {
      navigate('/login', { replace: true });
    }
  }, [mfaResolver, navigate]);

  const handleVerify = async () => {
    if (!mfaResolver) return;
    if (code.length < 6) { setError('Please enter a 6-digit code'); return; }
    setIsLoading(true);
    setError('');
    try {
      const hint = mfaResolver.hints.find(h => h.factorId === TotpMultiFactorGenerator.FACTOR_ID);
      if (!hint) throw new Error('No TOTP factor enrolled');
      
      const assertion = TotpMultiFactorGenerator.assertionForSignIn(hint.uid, code);
      const userCredential = await mfaResolver.resolveSignIn(assertion);
      
      const idToken = await userCredential.user.getIdToken();
      await loginWithFirebase(idToken);
      setMfaResolver(null);
      navigate('/dashboard');
    } catch (err) {
      setError(extractErrorMessage(err, 'Invalid verification code. Please try again.'));
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-background flex items-center justify-center p-4">
      <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} className="w-full max-w-md">
        <div className="bg-surface-container border border-outline-variant/30 rounded-2xl p-8 shadow-glass">
          <div className="flex justify-center mb-6">
            <div className="w-16 h-16 rounded-2xl bg-primary-container flex items-center justify-center shadow-glow-primary">
              <Shield size={28} className="text-white" fill="currentColor" />
            </div>
          </div>
          <h1 className="text-2xl font-bold text-center text-on-surface mb-2">Two-Factor Authentication</h1>
          <p className="text-on-surface-variant text-center text-sm mb-8">
            Enter the 6-digit verification code from your authenticator app.
          </p>
          {error && (
            <div className="mb-4 p-3 bg-error/10 border border-error/30 rounded-lg text-error text-sm text-center">{error}</div>
          )}
          <input
            type="text"
            value={code}
            onChange={(e) => setCode(e.target.value.replace(/\D/g, '').slice(0, 6))}
            placeholder="000000"
            className="w-full bg-surface-container border border-outline-variant/50 rounded-xl px-4 py-4 text-center text-3xl font-mono tracking-[0.5em] text-on-surface focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary transition-all mb-6 placeholder:text-on-surface-variant/30"
            maxLength={6}
            onKeyDown={(e) => e.key === 'Enter' && handleVerify()}
          />
          <button
            onClick={handleVerify}
            disabled={isLoading || code.length < 6}
            className="w-full bg-primary-container hover:brightness-110 text-white font-bold py-3.5 rounded-xl flex items-center justify-center gap-2 transition-all disabled:opacity-60 mb-4"
          >
            {isLoading ? <><Loader2 size={16} className="animate-spin" /> Verifying...</> : 'Verify Code'}
          </button>
          <button
            onClick={() => navigate('/login')}
            className="w-full flex items-center justify-center gap-2 text-on-surface-variant hover:text-primary text-sm transition-colors"
          >
            <ArrowLeft size={14} /> Back to Sign In
          </button>
        </div>
      </motion.div>
    </div>
  );
}
