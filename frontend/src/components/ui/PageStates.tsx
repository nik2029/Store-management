import React from 'react';
import { AlertCircle, CheckCircle2, FolderOpen, Info, RefreshCw, X } from 'lucide-react';
import { usePlatform } from '../../services/platformStore';

export function PageHeader({
  title,
  subtitle,
  actions,
}: {
  title: string;
  subtitle: string;
  actions?: React.ReactNode;
}) {
  return (
    <div className="flex flex-wrap items-center justify-between gap-4">
      <div>
        <h1 className="text-xl sm:text-2xl font-semibold tracking-tight text-[var(--text-primary)]">
          {title}
        </h1>
        <p className="text-sm text-[var(--text-secondary)] mt-0.5">{subtitle}</p>
      </div>
      {actions && <div className="flex flex-wrap items-center gap-2.5">{actions}</div>}
    </div>
  );
}

export function LoadingSkeleton({ rows = 5 }: { rows?: number }) {
  return (
    <div className="surface-card p-5 space-y-3" aria-busy="true" aria-label="Loading content">
      {Array.from({ length: rows }).map((_, i) => (
        <div
          key={i}
          className="h-10 rounded-lg bg-[var(--bg-surface-elevated)] animate-pulse"
        />
      ))}
    </div>
  );
}

export function EmptyState({
  title,
  description,
  actionLabel,
  onAction,
}: {
  title: string;
  description: string;
  actionLabel?: string;
  onAction?: () => void;
}) {
  return (
    <div className="py-12 px-6 text-center flex flex-col items-center justify-center gap-3">
      <div className="h-12 w-12 rounded-2xl bg-[var(--bg-surface-elevated)] border border-[var(--border-subtle)] flex items-center justify-center text-[var(--accent-light)]">
        <FolderOpen className="h-6 w-6" aria-hidden="true" />
      </div>
      <div>
        <p className="text-base font-semibold text-[var(--text-primary)]">{title}</p>
        <p className="text-sm text-[var(--text-secondary)] mt-1 max-w-md">{description}</p>
      </div>
      {actionLabel && onAction && (
        <button
          type="button"
          onClick={onAction}
          className="mt-1 rounded-lg bg-[var(--accent-primary)] px-4 py-2 text-xs font-semibold text-white hover:bg-[#6d28d9]"
        >
          {actionLabel}
        </button>
      )}
    </div>
  );
}

export function ErrorBanner({
  message,
  onRetry,
}: {
  message: string;
  onRetry?: () => void;
}) {
  return (
    <div
      role="alert"
      className="rounded-xl border border-rose-500/40 bg-rose-500/10 px-4 py-3 flex flex-wrap items-center justify-between gap-3 text-sm text-rose-200"
    >
      <div className="flex items-center gap-2.5">
        <AlertCircle className="h-4 w-4 text-rose-400 shrink-0" aria-hidden="true" />
        <span>{message}</span>
      </div>
      {onRetry && (
        <button
          type="button"
          onClick={onRetry}
          className="inline-flex items-center gap-1.5 rounded-lg border border-rose-400/40 px-3 py-1 text-xs font-medium hover:bg-rose-500/20"
        >
          <RefreshCw className="h-3.5 w-3.5" aria-hidden="true" />
          <span>Retry</span>
        </button>
      )}
    </div>
  );
}

export function ToastRegion() {
  const { toasts, dismissToast } = usePlatform();

  if (toasts.length === 0) return null;

  return (
    <div
      aria-live="polite"
      className="fixed bottom-4 right-4 z-50 flex flex-col gap-2 max-w-sm w-full px-4 sm:px-0 pointer-events-none"
    >
      {toasts.map((t) => (
        <div
          key={t.id}
          role="status"
          className={`pointer-events-auto rounded-xl border px-4 py-3 shadow-xl flex items-start justify-between gap-3 text-xs font-medium backdrop-blur ${
            t.tone === 'error'
              ? 'border-rose-500/50 bg-[#1d1118]/95 text-rose-200'
              : t.tone === 'success'
              ? 'border-emerald-500/40 bg-[#0e1b18]/95 text-emerald-200'
              : 'border-violet-500/40 bg-[#151728]/95 text-violet-200'
          }`}
        >
          <div className="flex items-start gap-2">
            {t.tone === 'error' ? (
              <AlertCircle className="h-4 w-4 shrink-0 text-rose-400" aria-hidden="true" />
            ) : t.tone === 'success' ? (
              <CheckCircle2 className="h-4 w-4 shrink-0 text-emerald-400" aria-hidden="true" />
            ) : (
              <Info className="h-4 w-4 shrink-0 text-violet-400" aria-hidden="true" />
            )}
            <span>{t.text}</span>
          </div>
          <button
            type="button"
            onClick={() => dismissToast(t.id)}
            aria-label="Dismiss notification"
            className="text-[var(--text-muted)] hover:text-white"
          >
            <X className="h-3.5 w-3.5" aria-hidden="true" />
          </button>
        </div>
      ))}
    </div>
  );
}
