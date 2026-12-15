import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { motion } from 'framer-motion';
import { Loader2, ArrowLeft, QrCode } from 'lucide-react';
import { useAuth } from '@/context/AuthContext';
import { extractErrorMessage } from '@/lib/apiClient';
import { auth } from '@/lib/firebase';
import { multiFactor, TotpMultiFactorGenerator, TotpSecret } from 'firebase/auth';
import { QRCodeSVG } from 'qrcode.react';

export default function MfaEnrollmentPage() {
  const navigate = useNavigate();
  const { user } = useAuth();
  const [secret, setSecret] = useState<TotpSecret | null>(null);
  const [code, setCode] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const [isEnrolling, setIsEnrolling] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    async function startEnrollment() {
      if (!auth.currentUser) {
        navigate('/login', { replace: true });
        return;
      }
      try {
        const multiFactorSession = await multiFactor(auth.currentUser).getSession();
        const totpSecret = await TotpMultiFactorGenerator.generateSecret(multiFactorSession);
        setSecret(totpSecret);
      } catch (err) {
        setError(extractErrorMessage(err, 'Failed to start MFA enrollment.'));
      } finally {
        setIsEnrolling(false);
      }
    }
    startEnrollment();
  }, [navigate]);

  const handleEnroll = async () => {
    if (!secret || !auth.currentUser) return;
    if (code.length < 6) { setError('Please enter a 6-digit code'); return; }
    setIsLoading(true);
    setError('');
    
    try {
      const assertion = TotpMultiFactorGenerator.assertionForEnrollment(secret, code);
      await multiFactor(auth.currentUser).enroll(assertion, 'Authenticator App');
      navigate('/dashboard', { replace: true });
    } catch (err) {
      setError(extractErrorMessage(err, 'Invalid verification code. Please try again.'));
    } finally {
      setIsLoading(false);
    }
  };

  const getQrCodeUrl = () => {
    if (!secret || !user) return '';
    const accountName = encodeURIComponent(user.email);
    const issuer = encodeURIComponent('SentinelAI');
    return `otpauth://totp/${issuer}:${accountName}?secret=${secret.secretKey}&issuer=${issuer}`;
  };

  return (
    <div className="min-h-screen bg-background flex items-center justify-center p-4">
      <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} className="w-full max-w-md">
        <div className="bg-surface-container border border-outline-variant/30 rounded-2xl p-8 shadow-glass">
          <div className="flex justify-center mb-6">
            <div className="w-16 h-16 rounded-2xl bg-primary-container flex items-center justify-center shadow-glow-primary">
              <QrCode size={28} className="text-white" />
            </div>
          </div>
          <h1 className="text-2xl font-bold text-center text-on-surface mb-2">Enable Authenticator</h1>
          <p className="text-on-surface-variant text-center text-sm mb-6">
            Scan the QR code with your authenticator app (Google Authenticator, Authy, etc.).
          </p>
          
          {error && (
            <div className="mb-4 p-3 bg-error/10 border border-error/30 rounded-lg text-error text-sm text-center">{error}</div>
          )}

          {isEnrolling ? (
            <div className="flex flex-col items-center justify-center py-8">
              <Loader2 className="animate-spin text-primary mb-4" size={32} />
              <p className="text-sm text-on-surface-variant">Generating secure key...</p>
            </div>
          ) : secret ? (
            <div className="flex flex-col items-center">
              <div className="bg-white p-4 rounded-xl mb-6">
                <QRCodeSVG value={getQrCodeUrl()} size={200} />
              </div>
              <p className="text-xs font-mono text-on-surface-variant mb-6 bg-surface-container-high px-4 py-2 rounded-lg">
                {secret.secretKey}
              </p>
              
              <input
                type="text"
                value={code}
                onChange={(e) => setCode(e.target.value.replace(/\D/g, '').slice(0, 6))}
                placeholder="000000"
                className="w-full bg-surface-container border border-outline-variant/50 rounded-xl px-4 py-4 text-center text-3xl font-mono tracking-[0.5em] text-on-surface focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary transition-all mb-6 placeholder:text-on-surface-variant/30"
                maxLength={6}
                onKeyDown={(e) => e.key === 'Enter' && handleEnroll()}
              />
              <button
                onClick={handleEnroll}
                disabled={isLoading || code.length < 6}
                className="w-full bg-primary hover:brightness-110 text-white font-bold py-3.5 rounded-xl flex items-center justify-center gap-2 transition-all disabled:opacity-60 mb-4"
              >
                {isLoading ? <><Loader2 size={16} className="animate-spin" /> Verifying...</> : 'Complete Setup'}
              </button>
            </div>
          ) : null}

          <button
            onClick={() => navigate('/dashboard')}
            className="w-full flex items-center justify-center gap-2 text-on-surface-variant hover:text-primary text-sm transition-colors"
          >
            <ArrowLeft size={14} /> Back to Dashboard
          </button>
        </div>
      </motion.div>
    </div>
  );
}
