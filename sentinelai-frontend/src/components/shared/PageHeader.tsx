import { ReactNode } from 'react';
import { cn } from '@/lib/utils';

interface PageHeaderProps {
  title: string;
  subtitle?: string;
  icon?: ReactNode;
  actions?: ReactNode;
  className?: string;
  badge?: ReactNode;
}

export function PageHeader({ title, subtitle, icon, actions, className, badge }: PageHeaderProps) {
  return (
    <div className={cn('flex items-start justify-between mb-6', className)}>
      <div className='flex items-center gap-4'>
        {icon && (
          <div className='w-12 h-12 rounded-xl bg-primary-container/20 border border-primary/20 flex items-center justify-center text-primary flex-shrink-0'>
            {icon}
          </div>
        )}
        <div>
          <div className='flex items-center gap-3'>
            <h1 className='text-[22px] font-bold text-on-surface leading-tight'>{title}</h1>
            {badge}
          </div>
          {subtitle && <p className='text-sm text-on-surface-variant mt-0.5'>{subtitle}</p>}
        </div>
      </div>
      {actions && <div className='flex items-center gap-2 flex-shrink-0'>{actions}</div>}
    </div>
  );
}
