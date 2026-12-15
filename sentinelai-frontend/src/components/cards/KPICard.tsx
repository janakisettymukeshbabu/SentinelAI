import { ReactNode } from 'react';
import { motion } from 'framer-motion';
import { TrendingUp, TrendingDown, Minus } from 'lucide-react';
import { cn } from '@/lib/utils';
import { KPIMetric } from '@/types/common.types';

interface KPICardProps extends Omit<KPIMetric, 'icon'> {
  icon?: ReactNode;
  className?: string;
  index?: number;
}


const iconBg = {
  primary: 'bg-primary/10 text-primary',
  secondary: 'bg-secondary/10 text-secondary',
  tertiary: 'bg-tertiary/10 text-tertiary',
  error: 'bg-error/10 text-error',
  success: 'bg-emerald-400/10 text-emerald-400',
  warning: 'bg-amber-400/10 text-amber-400',
  info: 'bg-tertiary/10 text-tertiary',
  default: 'bg-surface-container-highest text-on-surface-variant',
};

export function KPICard({ label, value, trend, trendValue, description, icon, color = 'primary', className, index = 0 }: KPICardProps) {
  return (
    <motion.div
      initial={{ opacity: 0, y: 20 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ delay: index * 0.08, duration: 0.4 }}
      className={cn(
        'h-full flex flex-col justify-between bg-surface-container border border-outline-variant/20 rounded-xl p-5 hover:border-primary/30 transition-all cursor-default card-hover',
        className
      )}
    >
      <div className='flex items-start justify-between mb-4 gap-2'>
        <div className="flex-1 min-w-0">
          <p className='text-xs font-bold uppercase tracking-wide text-on-surface-variant leading-snug break-words'>{label}</p>
          {description && <p className='text-xs text-on-surface-variant/75 mt-1 leading-snug break-words'>{description}</p>}
        </div>
        {icon && (
          <div className={cn('flex-shrink-0 w-9 h-9 rounded-lg flex items-center justify-center', iconBg[color || 'primary'])}>
            {icon}
          </div>
        )}
      </div>
      <div className='flex items-end justify-between gap-2 min-w-0 overflow-hidden'>
        <span className='text-xl sm:text-2xl xl:text-3xl font-bold text-on-surface tracking-tight truncate min-w-0 flex-1 block' title={String(value)}>{value}</span>
        {trend && trendValue && (
          <div className={cn(
            'flex items-center gap-1 text-[12px] font-bold px-2 py-1 rounded-lg',
            trend === 'up' && color === 'error' ? 'bg-error/10 text-error' :
            trend === 'down' && color === 'error' ? 'bg-emerald-400/10 text-emerald-400' :
            trend === 'up' ? 'bg-emerald-400/10 text-emerald-400' :
            trend === 'down' ? 'bg-error/10 text-error' :
            'bg-surface-container-highest text-on-surface-variant'
          )}>
            {trend === 'up' ? <TrendingUp size={12} /> : trend === 'down' ? <TrendingDown size={12} /> : <Minus size={12} />}
            <span>{trendValue}</span>
          </div>
        )}
      </div>
    </motion.div>
  );
}
