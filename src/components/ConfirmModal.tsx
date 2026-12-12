'use client';

import React from 'react';
import { AlertTriangle, Trash2, X } from 'lucide-react';
import { useLanguage } from '@/context/LanguageContext';
import { useEscapeKey } from '@/hooks/useEscapeKey';

interface ConfirmModalProps {
  isOpen: boolean;
  title: string;
  message: string;
  warningNote?: string;
  confirmText?: string;
  cancelText?: string;
  danger?: boolean;
  onConfirm: () => void;
  onCancel: () => void;
}

export function ConfirmModal({
  isOpen,
  title,
  message,
  warningNote,
  confirmText,
  cancelText,
  danger = true,
  onConfirm,
  onCancel,
}: ConfirmModalProps) {
  const { tr } = useLanguage();
  useEscapeKey(isOpen, onCancel);

  if (!isOpen) return null;

  const effectiveConfirmText = confirmText ?? tr('Confirmer la suppression', 'تأكيد الحذف');
  const effectiveCancelText = cancelText ?? tr('Annuler', 'إلغاء');

  return (
    <div className="fixed inset-0 z-60 bg-slate-950/75 backdrop-blur-xs flex items-center justify-center p-4">
      <div className="bg-card-bg rounded-2xl w-full max-w-md shadow-2xl border border-card-border overflow-hidden text-slate-900 dark:text-slate-100 animate-in fade-in-50 zoom-in-95 duration-150">
        
        {/* Header with warning icon */}
        <div className="p-6 pb-4 flex items-start gap-4">
          <div className={`w-12 h-12 rounded-lg flex items-center justify-center shrink-0 ${
            danger 
              ? 'bg-rose-100 dark:bg-rose-950/60 text-rose-600 dark:text-rose-400' 
              : 'bg-amber-100 dark:bg-amber-950/60 text-amber-600 dark:text-amber-400'
          }`}>
            <AlertTriangle className="w-6 h-6" />
          </div>

          <div className="flex-1">
            <h3 className="text-base font-semibold text-slate-900 dark:text-slate-200 mb-1">
              {title}
            </h3>
            <p className="text-xs text-slate-600 dark:text-slate-300 leading-relaxed">
              {message}
            </p>
          </div>

          <button
            onClick={onCancel}
            className="text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 p-1 rounded-lg hover:bg-slate-100 dark:hover:bg-slate-800 transition"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Warning Note Callout */}
        {warningNote && (
          <div className="mx-6 p-3 bg-amber-50 dark:bg-amber-950/40 border border-amber-200 dark:border-amber-800/60 rounded-lg text-xs text-amber-800 dark:text-amber-300 flex items-center gap-2">
            <AlertTriangle className="w-4 h-4 shrink-0 text-amber-600 dark:text-amber-400" />
            <span>{warningNote}</span>
          </div>
        )}

        {/* Footer Actions */}
        <div className="p-6 pt-4 flex items-center justify-end gap-3 bg-slate-50 dark:bg-card-bg border-t border-card-border mt-4">
          <button
            type="button"
            onClick={onCancel}
            className="px-4 py-2.5 rounded-lg border border-slate-300 dark:border-slate-700 bg-white dark:bg-slate-800 text-slate-700 dark:text-slate-300 text-xs font-semibold hover:bg-slate-100 dark:hover:bg-slate-750 transition cursor-pointer"
          >
            {effectiveCancelText}
          </button>

          <button
            type="button"
            onClick={onConfirm}
            className={`px-5 py-2.5 rounded-lg text-white text-xs font-semibold shadow-md transition cursor-pointer flex items-center gap-2 ${
              danger
                ? 'bg-rose-600 hover:bg-rose-700 active:scale-[0.98]'
                : 'bg-primary hover:bg-primary-hover active:scale-[0.98]'
            }`}
          >
            <Trash2 className="w-3.5 h-3.5" />
            <span>{effectiveConfirmText}</span>
          </button>
        </div>

      </div>
    </div>
  );
}
