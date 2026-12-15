import { ReactNode } from 'react';
import { cn } from '@/lib/utils';

interface EmptyStateProps {
  icon?: ReactNode;
  title: string;
  description?: string;
  action?: ReactNode;
  className?: string;
}

export function EmptyState({ icon, title, description, action, className }: EmptyStateProps) {
  return (
    <div className={cn('flex flex-col items-center justify-center text-center py-16 px-8', className)}>
      {icon && (
        <div className='w-16 h-16 rounded-2xl bg-surface-container-highest flex items-center justify-center text-on-surface-variant mb-4'>
          {icon}
        </div>
      )}
      <h3 className='text-[16px] font-bold text-on-surface mb-2'>{title}</h3>
      {description && <p className='text-sm text-on-surface-variant max-w-sm'>{description}</p>}
      {action && <div className='mt-6'>{action}</div>}
    </div>
  );
}
