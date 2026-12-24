import { CreditCard, RotateCcw, ShieldCheck } from 'lucide-react';
import { usePlatform } from '../services/platformStore';
import { formatINR } from '../lib/formatters';
import { PageHeader } from '../components/ui/PageStates';
import { StatusBadge } from '../components/ui/StatusBadge';
import { DataTable, type ColumnDef } from '../components/ui/DataTable';
import type { PaymentTransaction } from '../types/domain';

export function PaymentsPage() {
  const { payments, refundPayment } = usePlatform();

  const capturedTotal = payments
    .filter((p) => p.status === 'CAPTURED')
    .reduce((sum, p) => sum + p.amount, 0);

  const columns: Array<ColumnDef<PaymentTransaction>> = [
    {
      key: 'ref',
      header: 'Transaction & Order',
      sortable: true,
      sortValue: (r) => r.transactionRef,
      csvValue: (r) => `${r.transactionRef} (${r.orderNumber})`,
      render: (r) => (
        <div className="flex items-center gap-3">
          <div className="h-9 w-9 rounded-lg bg-[#7c3aed]/15 flex items-center justify-center text-[#a78bfa] shrink-0">
            <CreditCard className="h-4 w-4" aria-hidden="true" />
          </div>
          <div>
            <p className="font-semibold text-white font-mono text-xs">{r.transactionRef}</p>
            <p className="text-xs text-[var(--text-muted)]">Order: {r.orderNumber}</p>
          </div>
        </div>
      ),
    },
    {
      key: 'gateway',
      header: 'Gateway / Method',
      csvValue: (r) => `${r.gateway} / ${r.method}`,
      render: (r) => (
        <span className="text-xs font-medium text-[var(--text-primary)]">
          {r.gateway} • {r.method}
        </span>
      ),
    },
    {
      key: 'idempotency',
      header: 'Idempotency & Signature',
      csvValue: (r) => `${r.idempotencyKey} | verified=${r.webhookVerified}`,
      render: (r) => (
        <div className="text-xs">
          <p className="font-mono text-[var(--text-muted)]">{r.idempotencyKey}</p>
          <p className="inline-flex items-center gap-1 text-[11px] text-emerald-400">
            <ShieldCheck className="h-3 w-3" aria-hidden="true" />
            {r.webhookVerified ? 'HMAC Verified Server-Side' : 'Awaiting Webhook'}
          </p>
        </div>
      ),
    },
    {
      key: 'amount',
      header: 'Amount',
      sortable: true,
      align: 'end',
      sortValue: (r) => r.amount,
      csvValue: (r) => r.amount,
      render: (r) => (
        <span className="font-semibold text-white tabular-nums">{formatINR(r.amount)}</span>
      ),
    },
    {
      key: 'status',
      header: 'Status',
      csvValue: (r) => r.status,
      render: (r) => <StatusBadge status={r.status} />,
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'end',
      render: (r) =>
        r.status === 'CAPTURED' ? (
          <button
            type="button"
            onClick={() => refundPayment(r.id)}
            className="inline-flex items-center gap-1 rounded-lg border border-rose-500/30 bg-rose-500/10 px-2.5 py-1 text-xs font-medium text-rose-300 hover:bg-rose-500/20"
          >
            <RotateCcw className="h-3 w-3" aria-hidden="true" />
            <span>Issue Refund</span>
          </button>
        ) : (
          <span className="text-xs text-[var(--text-muted)]">—</span>
        ),
    },
  ];

  return (
    <div className="space-y-5">
      <PageHeader
        title="Payments & Reconciliation"
        subtitle={`Razorpay India, Stripe, UPI & Cash ledger • PCI-safe tokenization & HMAC signature verification • Captured: ${formatINR(capturedTotal)}`}
      />

      <DataTable
        caption="Payment Transactions Ledger"
        rows={payments}
        columns={columns}
        getRowId={(r) => r.id}
        searchPlaceholder="Search transaction ref, order #, gateway, or idempotency key..."
        searchFilter={(r, q) =>
          `${r.transactionRef} ${r.orderNumber} ${r.gateway} ${r.idempotencyKey}`
            .toLowerCase()
            .includes(q)
        }
        exportFilename="storesphere-payments.csv"
      />
    </div>
  );
}
