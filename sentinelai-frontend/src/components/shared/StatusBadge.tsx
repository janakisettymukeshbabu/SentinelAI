import { cn } from '@/lib/utils';

type BadgeVariant = 'critical' | 'high' | 'medium' | 'low' | 'info' | 'success' | 'warning' | 'default';

interface StatusBadgeProps {
  variant?: BadgeVariant;
  label: string;
  dot?: boolean;
  className?: string;
  size?: 'sm' | 'md';
}

const variantStyles: Record<BadgeVariant, string> = {
  critical: 'bg-error/15 text-error border border-error/25',
  high: 'bg-amber-400/15 text-amber-400 border border-amber-400/25',
  medium: 'bg-yellow-400/15 text-yellow-400 border border-yellow-400/25',
  low: 'bg-primary/15 text-primary border border-primary/25',
  info: 'bg-tertiary/15 text-tertiary border border-tertiary/25',
  success: 'bg-emerald-400/15 text-emerald-400 border border-emerald-400/25',
  warning: 'bg-amber-500/15 text-amber-500 border border-amber-500/25',
  default: 'bg-surface-container-highest text-on-surface-variant border border-outline-variant/30',
};

const dotStyles: Record<BadgeVariant, string> = {
  critical: 'bg-error',
  high: 'bg-amber-400',
  medium: 'bg-yellow-400',
  low: 'bg-primary',
  info: 'bg-tertiary',
  success: 'bg-emerald-400',
  warning: 'bg-amber-500',
  default: 'bg-on-surface-variant',
};

export function StatusBadge({ variant = 'default', label, dot = false, className, size = 'md' }: StatusBadgeProps) {
  return (
    <span
      className={cn(
        'inline-flex items-center gap-1.5 font-bold rounded-full tracking-wide',
        size === 'sm' ? 'text-[10px] px-2 py-0.5' : 'text-[11px] px-2.5 py-0.5',
        variantStyles[variant],
        className
      )}
    >
      {dot && <span className={cn('w-1.5 h-1.5 rounded-full flex-shrink-0', dotStyles[variant])} />}
      {label.toUpperCase()}
    </span>
  );
}
