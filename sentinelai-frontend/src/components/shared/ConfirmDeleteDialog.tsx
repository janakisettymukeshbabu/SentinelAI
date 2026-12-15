import React from 'react';
import { AlertTriangle, Loader2 } from 'lucide-react';
import { Button } from '@/components/shared/Button';

interface ConfirmDeleteDialogProps {
  isOpen: boolean;
  title: string;
  itemName?: string;
  description?: string;
  isDeleting: boolean;
  onCancel: () => void;
  onConfirm: () => void;
}

export function ConfirmDeleteDialog({
  isOpen,
  title,
  itemName,
  description = "This action cannot be undone.",
  isDeleting,
  onCancel,
  onConfirm
}: ConfirmDeleteDialogProps) {
  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4">
      <div 
        className="bg-surface border border-outline-variant/30 rounded-xl shadow-2xl max-w-md w-full overflow-hidden animate-in fade-in zoom-in-95 duration-200"
        role="dialog"
        aria-modal="true"
      >
        <div className="p-6">
          <div className="flex items-center gap-4 mb-4">
            <div className="w-12 h-12 rounded-full bg-error/10 flex items-center justify-center text-error flex-shrink-0">
              <AlertTriangle size={24} />
            </div>
            <div>
              <h2 className="text-xl font-bold text-on-surface">{title}</h2>
              <p className="text-sm text-on-surface-variant mt-1">{description}</p>
            </div>
          </div>
          
          {itemName && (
            <div className="bg-surface-container-highest p-3 rounded-lg border border-outline-variant/30 mt-4 mb-2">
              <p className="text-sm text-on-surface font-mono break-all">{itemName}</p>
            </div>
          )}
        </div>
        
        <div className="bg-surface-container p-4 border-t border-outline-variant/20 flex justify-end gap-3">
          <Button
            type="button"
            variant="secondary"
            onClick={onCancel}
            disabled={isDeleting}
          >
            Cancel
          </Button>
          <Button
            type="button"
            variant="danger"
            onClick={onConfirm}
            disabled={isDeleting}
          >
            {isDeleting ? <Loader2 size={16} className="animate-spin" aria-hidden="true" /> : null}
            {isDeleting ? 'Deleting...' : 'Delete'}
          </Button>
        </div>
      </div>
    </div>
  );
}
