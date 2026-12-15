import { useState } from 'react';
import { Link } from 'react-router-dom';
import { motion } from 'framer-motion';
import { Shield, ArrowLeft, Loader2, Mail } from 'lucide-react';
import { authService } from '@/services/auth.service';

export default function ForgotPasswordPage() {
  const [email, setEmail] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const [sent, setSent] = useState(false);

  const handleSubmit = async () => {
    if (!email) return;
    setIsLoading(true);
    await authService.forgotPassword(email);
    setIsLoading(false);
    setSent(true);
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
          {sent ? (
            <div className="text-center">
              <div className="w-16 h-16 rounded-2xl bg-emerald-400/10 border border-emerald-400/20 flex items-center justify-center mx-auto mb-4">
                <Mail size={28} className="text-emerald-400" />
              </div>
              <h1 className="text-2xl font-bold text-on-surface mb-2">Check Your Email</h1>
              <p className="text-on-surface-variant text-sm mb-6">We sent a password reset link to <strong className="text-on-surface">{email}</strong></p>
              <Link to="/login" className="text-primary hover:underline text-sm font-semibold">Back to Sign In</Link>
            </div>
          ) : (
            <>
              <h1 className="text-2xl font-bold text-center text-on-surface mb-2">Password Recovery</h1>
              <p className="text-on-surface-variant text-center text-sm mb-8">Enter your email and we'll send you a reset link.</p>
              <div className="space-y-1.5 mb-6">
                <label className="text-[11px] font-bold uppercase tracking-wider text-on-surface-variant">Email Address</label>
                <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="name@company.com"
                  className="w-full bg-surface-container border border-outline-variant/50 rounded-xl px-4 py-3 text-on-surface text-sm focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary transition-all placeholder:text-on-surface-variant/50"
                  onKeyDown={(e) => e.key === 'Enter' && handleSubmit()}
                />
              </div>
              <button onClick={handleSubmit} disabled={!email || isLoading}
                className="w-full bg-primary-container hover:brightness-110 text-white font-bold py-3.5 rounded-xl flex items-center justify-center gap-2 transition-all disabled:opacity-60 mb-4">
                {isLoading ? <><Loader2 size={16} className="animate-spin" /> Sending...</> : 'Send Reset Link'}
              </button>
              <Link to="/login" className="w-full flex items-center justify-center gap-2 text-on-surface-variant hover:text-primary text-sm transition-colors">
                <ArrowLeft size={14} /> Back to Sign In
              </Link>
            </>
          )}
        </div>
      </motion.div>
    </div>
  );
}
