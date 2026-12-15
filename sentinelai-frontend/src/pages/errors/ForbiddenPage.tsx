import { Link } from 'react-router-dom';
import { motion } from 'framer-motion';
import { Lock, Home } from 'lucide-react';

export default function ForbiddenPage() {
  return (
    <div className="min-h-screen bg-background flex items-center justify-center p-8">
      <div className="absolute inset-0 bg-grid-pattern opacity-20" />
      <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} className="text-center relative z-10">
        <div className="mb-8">
          <span className="text-[120px] font-bold text-error/20 leading-none font-mono">403</span>
        </div>
        <div className="w-20 h-20 rounded-2xl bg-error/10 border border-error/20 flex items-center justify-center mx-auto mb-6">
          <Lock size={36} className="text-error" />
        </div>
        <h1 className="text-3xl font-bold text-on-surface mb-3">Access Denied</h1>
        <p className="text-on-surface-variant mb-8 max-w-md mx-auto">
          You don't have permission to access this resource. Contact your system administrator if you believe this is an error.
        </p>
        <div className="flex items-center justify-center gap-3">
          <Link to="/dashboard" className="flex items-center gap-2 px-4 py-2.5 bg-primary-container hover:brightness-110 text-white rounded-lg transition-all text-sm font-bold">
            <Home size={15} /> Return to Dashboard
          </Link>
        </div>
      </motion.div>
    </div>
  );
}
