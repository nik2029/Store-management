import {
  AlertTriangle,
  CheckCircle2,
  Clock,
  Info,
  PackageCheck,
  RefreshCw,
  Truck,
  XCircle,
} from 'lucide-react';

export type BadgeTone = 'success' | 'warning' | 'danger' | 'info' | 'violet' | 'neutral';

const TONE_CLASSES: Record<BadgeTone, string> = {
  success: 'bg-emerald-500/15 text-emerald-300 border-emerald-500/30',
  warning: 'bg-amber-500/15 text-amber-300 border-amber-500/30',
  danger: 'bg-rose-500/15 text-rose-300 border-rose-500/30',
  info: 'bg-cyan-500/15 text-cyan-300 border-cyan-500/30',
  violet: 'bg-violet-500/15 text-violet-300 border-violet-500/30',
  neutral: 'bg-slate-500/15 text-slate-300 border-slate-500/30',
};

function resolveTone(status: string): BadgeTone {
  const s = status.toUpperCase();
  if (
    ['ACTIVE', 'OPEN', 'VERIFIED', 'CAPTURED', 'DELIVERED', 'RECEIVED', 'PAYMENT_CONFIRMED', 'COMPLETED', 'SUCCESS'].includes(s)
  ) {
    return 'success';
  }
  if (['PENDING', 'PENDING_PAYMENT', 'PARTIALLY_RECEIVED', 'IN_TRANSIT', 'LOW_STOCK', 'WARNING', 'PROCESSING'].includes(s)) {
    return 'warning';
  }
  if (['CANCELLED', 'FAILED', 'SUSPENDED', 'CRITICAL', 'STOCKOUT', 'CLOSED'].includes(s)) {
    return 'danger';
  }
  if (['SHIPPED', 'READY_FOR_PICKUP', 'ONLINE', 'INFO'].includes(s)) {
    return 'info';
  }
  if (['CONFIRMED', 'VIP', 'PLATINUM', 'SUPER_ADMIN', 'POS', 'RETURN_REQUESTED', 'REFUNDED'].includes(s)) {
    return 'violet';
  }
  return 'neutral';
}

function StatusIcon({ tone, status }: { tone: BadgeTone; status: string }) {
  const s = status.toUpperCase();
  if (s === 'SHIPPED' || s === 'IN_TRANSIT') return <Truck className="h-3 w-3 shrink-0" aria-hidden="true" />;
  if (s === 'REFUNDED' || s === 'RETURN_REQUESTED' || s === 'RETURNED') return <RefreshCw className="h-3 w-3 shrink-0" aria-hidden="true" />;
  if (s === 'RECEIVED' || s === 'DELIVERED') return <PackageCheck className="h-3 w-3 shrink-0" aria-hidden="true" />;
  if (tone === 'success') return <CheckCircle2 className="h-3 w-3 shrink-0" aria-hidden="true" />;
  if (tone === 'warning') return s.includes('LOW') ? <AlertTriangle className="h-3 w-3 shrink-0" aria-hidden="true" /> : <Clock className="h-3 w-3 shrink-0" aria-hidden="true" />;
  if (tone === 'danger') return <XCircle className="h-3 w-3 shrink-0" aria-hidden="true" />;
  return <Info className="h-3 w-3 shrink-0" aria-hidden="true" />;
}

export function StatusBadge({
  status,
  tone,
}: {
  status: string;
  tone?: BadgeTone;
}) {
  const resolved = tone ?? resolveTone(status);
  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-full border px-2.5 py-0.5 text-[11px] font-medium whitespace-nowrap ${TONE_CLASSES[resolved]}`}
    >
      <StatusIcon tone={resolved} status={status} />
      <span>{status.replace(/_/g, ' ')}</span>
    </span>
  );
}
