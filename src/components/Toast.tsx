import React from 'react';
import { CheckCircle2, Info, X, AlertCircle } from 'lucide-react';
import { useStore } from '../context/StoreContext';

export const ToastStack: React.FC = () => {
  const { toasts, dismissToast } = useStore();
  if (toasts.length === 0) return null;

  return (
    <div className="fixed top-4 left-1/2 -translate-x-1/2 z-[120] w-[calc(100%-24px)] max-w-md flex flex-col gap-2 pointer-events-none">
      {toasts.map((toast) => {
        const toneStyles =
          toast.tone === 'success'
            ? 'bg-[#0F766E] text-white border-[#115E59]'
            : toast.tone === 'error'
              ? 'bg-[#DC2626] text-white border-red-800'
              : 'bg-slate-900 text-white border-slate-700';

        const Icon =
          toast.tone === 'success'
            ? CheckCircle2
            : toast.tone === 'error'
              ? AlertCircle
              : Info;

        return (
          <div
            key={toast.id}
            role="status"
            className={`pointer-events-auto animate-fade-up flex items-center gap-2.5 px-4 py-3 rounded-2xl border shadow-lg text-sm font-medium ${toneStyles}`}
          >
            <Icon className="w-4 h-4 shrink-0" />
            <span className="flex-1 leading-snug">{toast.message}</span>
            <button
              type="button"
              onClick={() => dismissToast(toast.id)}
              aria-label="Fermer"
              className="p-0.5 rounded-full hover:bg-white/20 transition-colors cursor-pointer"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        );
      })}
    </div>
  );
};
