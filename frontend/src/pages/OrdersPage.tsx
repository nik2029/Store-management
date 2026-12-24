import { useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { ArrowRight, ShoppingCart } from 'lucide-react';
import { usePlatform } from '../services/platformStore';
import { formatINR } from '../lib/formatters';
import { PageHeader } from '../components/ui/PageStates';
import { StatusBadge } from '../components/ui/StatusBadge';
import { DataTable, type ColumnDef } from '../components/ui/DataTable';
import { ModalDialog } from '../components/ui/ModalDialog';
import { ORDER_TRANSITIONS, type OrderRecord, type OrderStatus } from '../types/domain';

export function OrdersPage() {
  const [searchParams] = useSearchParams();
  const { orders, transitionOrderStatus } = usePlatform();
  const [statusFilter, setStatusFilter] = useState<string>(searchParams.get('status') || 'ALL');
  const [selectedOrder, setSelectedOrder] = useState<OrderRecord | null>(null);
  const [trackingInput, setTrackingInput] = useState('');

  const filtered =
    statusFilter === 'ALL' ? orders : orders.filter((o) => o.status === statusFilter);

  const columns: Array<ColumnDef<OrderRecord>> = [
    {
      key: 'orderNumber',
      header: 'Order & Channel',
      sortable: true,
      sortValue: (r) => r.orderNumber,
      csvValue: (r) => `${r.orderNumber} (${r.channel})`,
      render: (r) => (
        <div className="flex items-center gap-3">
          <div className="h-9 w-9 rounded-lg bg-[#7c3aed]/15 flex items-center justify-center text-[#a78bfa] shrink-0">
            <ShoppingCart className="h-4 w-4" aria-hidden="true" />
          </div>
          <div>
            <p className="font-semibold text-white font-mono">{r.orderNumber}</p>
            <p className="text-xs text-[var(--text-muted)]">
              {r.channel} • {r.createdAt}
            </p>
          </div>
        </div>
      ),
    },
    {
      key: 'customer',
      header: 'Customer & Store',
      sortable: true,
      sortValue: (r) => r.customerName,
      csvValue: (r) => `${r.customerName} @ ${r.storeName}`,
      render: (r) => (
        <div className="text-xs">
          <p className="font-medium text-white">{r.customerName}</p>
          <p className="text-[var(--text-muted)]">{r.storeName}</p>
        </div>
      ),
    },
    {
      key: 'total',
      header: 'Grand Total',
      sortable: true,
      align: 'end',
      sortValue: (r) => r.grandTotal,
      csvValue: (r) => r.grandTotal,
      render: (r) => (
        <div className="tabular-nums">
          <p className="font-semibold text-white">{formatINR(r.grandTotal)}</p>
          <p className="text-[11px] text-[var(--text-muted)]">{r.paymentMethod}</p>
        </div>
      ),
    },
    {
      key: 'status',
      header: 'FSM Status',
      csvValue: (r) => r.status,
      render: (r) => <StatusBadge status={r.status} />,
    },
    {
      key: 'actions',
      header: 'State Machine',
      align: 'end',
      render: (r) => (
        <button
          type="button"
          onClick={() => {
            setSelectedOrder(r);
            setTrackingInput(r.trackingNumber ?? '');
          }}
          className="inline-flex items-center gap-1 rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-surface-elevated)] px-2.5 py-1 text-xs font-medium hover:border-[var(--accent-light)]"
        >
          <span>Manage FSM</span>
          <ArrowRight className="h-3 w-3" aria-hidden="true" />
        </button>
      ),
    },
  ];

  const liveSelected = selectedOrder
    ? orders.find((o) => o.id === selectedOrder.id) ?? selectedOrder
    : null;

  return (
    <div className="space-y-5">
      <PageHeader
        title="Orders, Fulfillment & Returns"
        subtitle="Enforces the 11-state finite state machine, shipping tracking, partial cancellations & returns"
      />

      <DataTable
        caption="Orders Lifecycle Table"
        rows={filtered}
        columns={columns}
        getRowId={(r) => r.id}
        searchPlaceholder="Search order #, customer, store, or tracking #..."
        searchFilter={(r, q) =>
          `${r.orderNumber} ${r.customerName} ${r.storeName} ${r.trackingNumber ?? ''}`
            .toLowerCase()
            .includes(q)
        }
        exportFilename="storesphere-orders.csv"
        toolbarExtra={
          <div>
            <label htmlFor="order-status-filter" className="visually-hidden">Filter by Order Status</label>
            <select
              id="order-status-filter"
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              className="rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-xs text-white"
            >
              <option value="ALL">All 11 FSM Statuses</option>
              {(Object.keys(ORDER_TRANSITIONS) as OrderStatus[]).map((st) => (
                <option key={st} value={st}>
                  {st.replace(/_/g, ' ')}
                </option>
              ))}
            </select>
          </div>
        }
      />

      <ModalDialog
        open={Boolean(liveSelected)}
        onClose={() => setSelectedOrder(null)}
        title={liveSelected ? `Order ${liveSelected.orderNumber}` : 'Order Detail'}
        subtitle={liveSelected ? `${liveSelected.customerName} • ${liveSelected.storeName}` : ''}
      >
        {liveSelected && (
          <div className="space-y-4 text-xs">
            <div className="flex flex-wrap items-center justify-between gap-2 rounded-xl bg-[var(--bg-canvas)] p-3.5 border border-[var(--border-subtle)]">
              <div>
                <p className="text-[var(--text-muted)]">Current State</p>
                <div className="mt-1">
                  <StatusBadge status={liveSelected.status} />
                </div>
              </div>
              <div className="text-end tabular-nums">
                <p className="text-[var(--text-muted)]">Grand Total</p>
                <p className="text-base font-bold text-white">{formatINR(liveSelected.grandTotal)}</p>
              </div>
            </div>

            <div className="space-y-1.5">
              <p className="font-semibold text-white">Items</p>
              {liveSelected.items.map((item) => (
                <div key={item.sku} className="flex justify-between rounded-lg bg-[var(--bg-surface-elevated)]/60 px-3 py-2">
                  <span>{item.name} ({item.sku}) × {item.qty}</span>
                  <span className="tabular-nums font-medium">{formatINR(item.qty * item.unitPrice)}</span>
                </div>
              ))}
            </div>

            <div>
              <label htmlFor="ord-awb" className="block text-xs text-[var(--text-secondary)] mb-1">
                Shipping AWB / Tracking Number
              </label>
              <input
                id="ord-awb"
                value={trackingInput}
                onChange={(e) => setTrackingInput(e.target.value)}
                placeholder="AWB-DLV-..."
                className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-xs font-mono text-white"
              />
            </div>

            <div className="space-y-2 pt-2 border-t border-[var(--border-subtle)]">
              <p className="font-semibold text-white">Permitted Next FSM Transitions</p>
              {ORDER_TRANSITIONS[liveSelected.status].length === 0 ? (
                <p className="text-[var(--text-muted)]">Terminal state reached — no further transitions allowed.</p>
              ) : (
                <div className="flex flex-wrap gap-2">
                  {ORDER_TRANSITIONS[liveSelected.status].map((next) => (
                    <button
                      key={next}
                      type="button"
                      onClick={() => transitionOrderStatus(liveSelected.id, next, trackingInput)}
                      className="rounded-lg border border-[#7c3aed]/50 bg-[#7c3aed]/20 px-3 py-1.5 font-semibold text-white hover:bg-[#7c3aed]/40"
                    >
                      Transition → {next.replace(/_/g, ' ')}
                    </button>
                  ))}
                </div>
              )}
            </div>
          </div>
        )}
      </ModalDialog>
    </div>
  );
}
