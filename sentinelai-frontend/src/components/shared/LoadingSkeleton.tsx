import { cn } from '@/lib/utils';

interface SkeletonProps {
  className?: string;
  style?: React.CSSProperties;
}

export function Skeleton({ className, style }: SkeletonProps) {
  return (
    <div
      style={style}
      className={cn(
        'rounded-md bg-surface-container-highest/60 relative overflow-hidden',
        className
      )}
    >
      <div className='absolute inset-0 shimmer' />
    </div>
  );
}

export function KPICardSkeleton() {
  return (
    <div className='bg-surface-container border border-outline-variant/20 rounded-xl p-5'>
      <div className='flex items-start justify-between mb-4'>
        <div className='space-y-2'>
          <Skeleton className='h-3 w-24' />
          <Skeleton className='h-2 w-16' />
        </div>
        <Skeleton className='w-9 h-9 rounded-lg' />
      </div>
      <div className='flex items-end justify-between'>
        <Skeleton className='h-9 w-20' />
        <Skeleton className='h-7 w-16 rounded-lg' />
      </div>
    </div>
  );
}

export function TableSkeleton({ rows = 5 }: { rows?: number }) {
  return (
    <div className='space-y-2'>
      {Array.from({ length: rows }).map((_, i) => (
        <div key={i} className='flex items-center gap-4 p-4 border-b border-outline-variant/10'>
          <Skeleton className='w-5 h-5 rounded' />
          <Skeleton className='h-4 w-48' />
          <Skeleton className='h-4 w-20 ml-auto' />
          <Skeleton className='h-6 w-16 rounded-full' />
          <Skeleton className='h-4 w-24' />
        </div>
      ))}
    </div>
  );
}

export function ChartSkeleton({ height = 200 }: { height?: number }) {
  return (
    <Skeleton className={`w-full rounded-xl`} style={{ height }} />
  );
}
