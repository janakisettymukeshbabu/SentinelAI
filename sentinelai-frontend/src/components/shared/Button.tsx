import * as React from 'react';
import { cva, type VariantProps } from 'class-variance-authority';
import { cn } from '@/lib/utils';

const buttonVariants = cva(
  'inline-flex items-center justify-center font-semibold transition-all duration-150 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-primary focus-visible:ring-offset-2 focus-visible:ring-offset-background disabled:pointer-events-none disabled:opacity-50 active:scale-[0.98] cursor-pointer select-none',
  {
    variants: {
      variant: {
        primary: 'bg-primary text-on-primary hover:bg-primary/90 shadow-sm shadow-primary/20',
        secondary: 'bg-surface-container-highest text-on-surface hover:bg-surface-container-high border border-outline-variant/40',
        outline: 'border border-outline-variant/60 bg-transparent text-on-surface hover:bg-surface-container-high hover:border-primary/40',
        ghost: 'bg-transparent text-on-surface-variant hover:bg-surface-container-highest hover:text-on-surface',
        danger: 'bg-error text-on-error hover:bg-error/90 shadow-sm shadow-error/20',
      },
      size: {
        sm: 'h-8 px-3 text-xs rounded-lg gap-1.5',
        md: 'h-9 px-4 text-sm rounded-lg gap-2',
        lg: 'h-11 px-5 text-sm rounded-xl gap-2',
        icon: 'h-9 w-9 p-0 rounded-lg',
      },
    },
    defaultVariants: {
      variant: 'primary',
      size: 'md',
    },
  }
);

export interface ButtonProps
  extends React.ButtonHTMLAttributes<HTMLButtonElement>,
    VariantProps<typeof buttonVariants> {}

export const Button = React.forwardRef<HTMLButtonElement, ButtonProps>(
  ({ className, variant, size, type = 'button', ...props }, ref) => {
    return (
      <button
        ref={ref}
        type={type}
        className={cn(buttonVariants({ variant, size }), className)}
        {...props}
      />
    );
  }
);

Button.displayName = 'Button';
