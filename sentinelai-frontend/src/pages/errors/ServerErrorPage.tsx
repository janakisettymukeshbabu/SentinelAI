import { Link } from 'react-router-dom';
import { motion } from 'framer-motion';
import { AlertTriangle, Home, RefreshCw } from 'lucide-react';

export default function ServerErrorPage() {
  return (
    <div className="min-h-screen bg-background flex items-center justify-center p-8">
      <div className="absolute inset-0 bg-grid-pattern opacity-20" />
      <motion.div initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} className="text-center relative z-10">
        <div className="mb-8">
          <span className="text-[120px] font-bold text-amber-400/20 leading-none font-mono">500</span>
        </div>
        <div className="w-20 h-20 rounded-2xl bg-amber-400/10 border border-amber-400/20 flex items-center justify-center mx-auto mb-6">
          <AlertTriangle size={36} className="text-amber-400" />
        </div>
        <h1 className="text-3xl font-bold text-on-surface mb-3">Internal Server Error</h1>
        <p className="text-on-surface-variant mb-8 max-w-md mx-auto">
          Something went wrong on our end. Our team has been notified and is working on a fix.
        </p>
        <div className="flex items-center justify-center gap-3">
          <button onClick={() => window.location.reload()} className="flex items-center gap-2 px-4 py-2.5 border border-outline-variant/40 hover:bg-surface-container-high text-on-surface-variant rounded-lg transition-all text-sm">
            <RefreshCw size={15} /> Retry
          </button>
          <Link to="/dashboard" className="flex items-center gap-2 px-4 py-2.5 bg-primary-container hover:brightness-110 text-white rounded-lg transition-all text-sm font-bold">
            <Home size={15} /> Dashboard
          </Link>
        </div>
      </motion.div>
    </div>
  );
}
