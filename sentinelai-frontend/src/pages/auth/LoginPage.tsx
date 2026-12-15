import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { motion } from 'framer-motion';
import { useNavigate, Link } from 'react-router-dom';
import { Shield, Eye, EyeOff, ArrowRight, Loader2, Users } from 'lucide-react';
import { useAuth } from '@/context/AuthContext';
import { extractErrorMessage } from '@/lib/apiClient';
import { cn } from '@/lib/utils';
import { auth, googleProvider } from '@/lib/firebase';
import { signInWithPopup, signInWithEmailAndPassword, getMultiFactorResolver } from 'firebase/auth';

const loginSchema = z.object({
  email: z.string().email('Please enter a valid email address'),
  password: z.string().min(1, 'Password is required'),
  rememberMe: z.boolean().optional(),
});

type LoginFormValues = z.infer<typeof loginSchema>;

export default function LoginPage() {
  const navigate = useNavigate();
  const { loginWithFirebase, loginNative, setMfaResolver } = useAuth();
  const [showPassword, setShowPassword] = useState(false);
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState('');

  const { register, handleSubmit, formState: { errors } } = useForm<LoginFormValues>({
    resolver: zodResolver(loginSchema),
    defaultValues: { email: '', password: '', rememberMe: false },
  });

  const onSubmit = async (data: LoginFormValues) => {
    setIsLoading(true);
    setError('');
    
    // First try Native Login (for Super Admin / Issue Solvers)
    try {
      await loginNative({ email: data.email, password: data.password, rememberMe: data.rememberMe });
      navigate('/dashboard');
      return;
    } catch (nativeErr: any) {
      // If it's a 401 Unauthorized, it means they might be a Firebase user
      if (nativeErr.response && nativeErr.response.status === 401) {
        // Fallback to Firebase
        try {
          const userCredential = await signInWithEmailAndPassword(auth, data.email, data.password);
          const idToken = await userCredential.user.getIdToken();
          await loginWithFirebase(idToken);
          navigate('/dashboard');
        } catch (err) {
          const error = err as Error & { code?: string };
          if (error.code === 'auth/multi-factor-auth-required') {
            const resolver = getMultiFactorResolver(auth, error as unknown as import('firebase/auth').MultiFactorError);
            setMfaResolver(resolver);
            navigate('/auth/mfa');
          } else if (error.code === 'auth/invalid-credential') {
            setError('Invalid email or password.');
          } else {
            setError(extractErrorMessage(err, 'Unable to sign in. Please try again.'));
          }
        } finally {
          setIsLoading(false);
        }
      } else {
        // Other native login errors (e.g., 500, MFA required)
        setError(extractErrorMessage(nativeErr, 'Unable to sign in natively.'));
        setIsLoading(false);
      }
    }
  };

  const handleGoogleLogin = async () => {
    setError('');
    try {
      const result = await signInWithPopup(auth, googleProvider);
      const idToken = await result.user.getIdToken();
      setIsLoading(true);
      await loginWithFirebase(idToken);
      // Wait, Google SSO could also require MFA if enrolled!
      navigate('/dashboard');
    } catch (err) {
      const error = err as Error & { code?: string };
      if (error.code === 'auth/multi-factor-auth-required') {
        const resolver = getMultiFactorResolver(auth, error as unknown as import('firebase/auth').MultiFactorError);
        setMfaResolver(resolver);
        navigate('/auth/mfa');
      } else {
        setError(extractErrorMessage(err, 'Google sign-in failed. Please try again.'));
      }
      setIsLoading(false);
    }
  };

  return (
    <div className="h-screen w-full flex overflow-hidden bg-background">
      {/* Left: Login Form */}
      <motion.section
        initial={{ opacity: 0, x: -20 }}
        animate={{ opacity: 1, x: 0 }}
        transition={{ duration: 0.4 }}
        className="w-full h-full overflow-y-auto lg:w-[42%] lg:min-w-[380px] lg:max-w-[500px] flex flex-col justify-between p-6 sm:p-8 bg-surface-container-low border-r border-outline-variant/20 relative z-10"
      >
        {/* Logo */}
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-xl bg-primary-container flex items-center justify-center shadow-glow-primary overflow-hidden">
            <img src="/logo.png" alt="SentinelAI Logo" className="w-full h-full object-cover" />
          </div>
          <div>
            <h1 className="text-[18px] font-bold text-primary tracking-tight">SentinelAI</h1>
            <p className="text-[9px] uppercase tracking-widest text-on-surface-variant/60">Enterprise Security Platform</p>
          </div>
        </div>

        {/* Form */}
        <div className="flex-1 flex flex-col justify-center max-w-sm mx-auto w-full py-6 lg:py-12">
          <div className="mb-8">
            <h2 className="text-[32px] font-bold text-on-surface leading-tight mb-2">
              Cybersecurity<br />Command Center
            </h2>
            <p className="text-on-surface-variant">Sign in to your enterprise dashboard.</p>
          </div>

          {error && (
            <motion.div
              initial={{ opacity: 0, y: -8 }}
              animate={{ opacity: 1, y: 0 }}
              className="mb-4 p-3 bg-error/10 border border-error/30 rounded-lg text-error text-sm"
            >
              {error}
            </motion.div>
          )}

          {/* Email */}
            <form onSubmit={handleSubmit(onSubmit)} className="space-y-5">
            <div className="space-y-1.5">
              <label className="text-[11px] font-bold uppercase tracking-wider text-on-surface-variant" htmlFor="email">
                Email Address
              </label>
              <input
                id="email"
                type="email"
                placeholder="name@company.com"
                {...register('email')}
                className={cn(
                  'w-full bg-surface-container border rounded-lg px-4 py-3 text-on-surface text-sm focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary transition-all placeholder:text-on-surface-variant/50',
                  errors.email ? 'border-error/50' : 'border-outline-variant/50'
                )}
              />
              {errors.email && <p className="text-[11px] text-error">{errors.email.message}</p>}
            </div>

            {/* Password */}
            <div className="space-y-1.5">
              <div className="flex justify-between items-center">
                <label className="text-[11px] font-bold uppercase tracking-wider text-on-surface-variant" htmlFor="password">
                  Password
                </label>
                <Link to="/auth/forgot-password" className="text-[11px] text-primary hover:underline font-semibold">
                  Forgot password?
                </Link>
              </div>
              <div className="relative">
                <input
                  id="password"
                  type={showPassword ? 'text' : 'password'}
                  placeholder="••••••••"
                  {...register('password')}
                  className={cn(
                    'w-full bg-surface-container border rounded-lg px-4 py-3 pr-10 text-on-surface text-sm focus:outline-none focus:ring-2 focus:ring-primary/30 focus:border-primary transition-all placeholder:text-on-surface-variant/50',
                    errors.password ? 'border-error/50' : 'border-outline-variant/50'
                  )}
                />
                <button
                  type="button"
                  onClick={() => setShowPassword(!showPassword)}
                  className="absolute right-3 top-1/2 -translate-y-1/2 text-on-surface-variant hover:text-primary transition-colors"
                >
                  {showPassword ? <EyeOff size={16} /> : <Eye size={16} />}
                </button>
              </div>
              {errors.password && <p className="text-[11px] text-error">{errors.password.message}</p>}
            </div>

            {/* Remember Me */}
            <div className="flex items-center gap-2">
              <input
                id="rememberMe"
                type="checkbox"
                {...register('rememberMe')}
                className="w-4 h-4 rounded border-outline-variant bg-surface-container text-primary-container focus:ring-primary"
              />
              <label htmlFor="rememberMe" className="text-sm text-on-surface-variant cursor-pointer">
                Remember this device for 30 days
              </label>
            </div>

            {/* Submit */}
            <button
              type="submit"
              disabled={isLoading}
              className="w-full bg-primary hover:brightness-110 text-white font-bold py-3.5 rounded-xl flex items-center justify-center gap-2 transition-all active:scale-[0.98] shadow-lg disabled:opacity-70"
            >
              {isLoading ? (
                <><Loader2 size={16} className="animate-spin" /> Signing in...</>
              ) : (
                <>Sign In <ArrowRight size={16} /></>
              )}
            </button>

            {/* Divider */}
            <div className="relative py-2">
              <div className="absolute inset-0 flex items-center">
                <div className="w-full border-t border-outline-variant/30" />
              </div>
              <div className="relative flex justify-center">
                <span className="bg-surface-container-low px-4 text-[11px] text-on-surface-variant/60 uppercase tracking-widest">
                  Or continue with
                </span>
              </div>
            </div>

            {/* SSO */}
            <div className="grid grid-cols-1 gap-3">
              <button
                type="button"
                onClick={handleGoogleLogin}
                disabled={isLoading}
                className="flex items-center justify-center gap-2 bg-surface-container border border-outline-variant/40 hover:bg-surface-container-high hover:border-primary/30 rounded-lg py-3 text-[13px] text-on-surface transition-all disabled:opacity-70"
              >
                <Users size={15} /> Google SSO
              </button>
            </div>
          </form>
        </div>

        {/* Footer */}
        <footer className="border-t border-outline-variant/20 pt-4 flex flex-col sm:flex-row justify-between items-center gap-2 text-[11px] font-mono text-on-surface-variant/60">
          <span>© 2024 SentinelAI Systems. Confidential.</span>
          <div className="flex gap-4">
            <a href="#" className="hover:text-primary transition-colors">Privacy Policy</a>
            <a href="#" className="hover:text-primary transition-colors">Terms</a>
          </div>
        </footer>
      </motion.section>

      {/* Right: Visual Backdrop */}
      <section className="hidden lg:flex flex-1 h-full relative bg-surface-container-lowest overflow-hidden items-center justify-center px-6 xl:px-12">
        {/* Grid Background */}
        <div className="absolute inset-0 bg-grid-pattern opacity-40" />
        <div className="absolute inset-0 bg-gradient-to-br from-primary-container/10 via-transparent to-tertiary/5" />

        {/* Floating Orbs */}
        <div className="absolute top-1/4 right-1/4 w-64 h-64 bg-primary-container/20 rounded-full blur-[80px] animate-pulse-glow" />
        <div className="absolute bottom-1/3 left-1/4 w-48 h-48 bg-tertiary/15 rounded-full blur-[60px] animate-pulse-glow" style={{ animationDelay: '1s' }} />

        {/* Content Card */}
        <motion.div
          initial={{ opacity: 0, y: 20, scale: 0.98 }}
          animate={{ opacity: 1, y: 0, scale: 1 }}
          transition={{ duration: 0.5, delay: 0.2 }}
          className="relative z-10 w-full max-w-xl xl:max-w-2xl 2xl:max-w-3xl px-4"
        >
          <div className="glass-panel p-8 rounded-2xl shadow-glass relative overflow-hidden">
            {/* Shield icon watermark */}
            <div className="absolute -top-4 -right-4 opacity-5">
              <Shield size={200} fill="currentColor" className="text-primary" />
            </div>

            <div className="relative z-10">
              {/* Status Badge */}
              <div className="inline-flex items-center gap-2 bg-primary/10 border border-primary/20 text-primary px-3 py-1.5 rounded-full mb-6">
                <span className="relative flex h-2 w-2">
                  <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-primary opacity-75" />
                  <span className="relative inline-flex rounded-full h-2 w-2 bg-primary" />
                </span>
                <span className="text-[11px] font-bold uppercase tracking-widest">System Status: Optimal</span>
              </div>

              <h3 className="text-[36px] font-bold text-white leading-tight mb-4">
                The Intelligence<br />Behind Your Defense
              </h3>
              <p className="text-on-surface-variant mb-8 leading-relaxed">
                Experience real-time threat detection and autonomous remediation. SentinelAI uses neural networks to predict vulnerabilities before they manifest.
              </p>

              {/* Stats Grid */}
              <div className="grid grid-cols-2 gap-4">
                {[
                  { label: 'Threats Blocked', value: '4.2M+', color: 'text-primary' },
                  { label: 'Avg Response', value: '12ms', color: 'text-tertiary' },
                  { label: 'Uptime SLA', value: '99.99%', color: 'text-emerald-400' },
                  { label: 'AI Accuracy', value: '99.2%', color: 'text-secondary' },
                ].map((stat) => (
                  <div key={stat.label} className="bg-white/5 border border-white/10 p-4 rounded-xl">
                    <p className="text-[10px] uppercase tracking-widest text-on-surface-variant mb-1">{stat.label}</p>
                    <p className={cn('text-2xl font-bold font-mono', stat.color)}>{stat.value}</p>
                  </div>
                ))}
              </div>
            </div>
          </div>

          {/* Framework badges */}
          <div className="mt-4 flex items-center justify-center gap-3 flex-wrap">
            {['ISO 27001', 'SOC 2', 'NIST CSF', 'GDPR', 'PCI DSS'].map((fw) => (
              <span key={fw} className="text-[10px] font-mono text-on-surface-variant/60 bg-surface-container-highest/50 border border-outline-variant/20 px-2 py-1 rounded-full">
                {fw}
              </span>
            ))}
          </div>
        </motion.div>
      </section>
    </div>
  );
}
