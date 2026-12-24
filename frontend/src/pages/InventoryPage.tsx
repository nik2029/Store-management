import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { ArrowLeftRight, Boxes, SlidersHorizontal, TrendingUp } from 'lucide-react';
import { usePlatform } from '../services/platformStore';
import { formatINR, formatINRCompact } from '../lib/formatters';
import { PageHeader } from '../components/ui/PageStates';
import { StatusBadge } from '../components/ui/StatusBadge';
import { DataTable, type ColumnDef } from '../components/ui/DataTable';
import { ModalDialog } from '../components/ui/ModalDialog';
import type { InventoryRecord } from '../types/domain';

type InvTab = 'stock' | 'transfers' | 'movements' | 'forecasting';

export function InventoryPage() {
  const [searchParams] = useSearchParams();
  const { inventory, transfers, movements, stores, products, adjustStock, createTransfer } = usePlatform();

  const initialTab = (searchParams.get('tab') as InvTab) || 'stock';
  const [tab, setTab] = useState<InvTab>(
    ['stock', 'transfers', 'movements', 'forecasting'].includes(initialTab) ? initialTab : 'stock'
  );

  useEffect(() => {
    const paramTab = searchParams.get('tab') as InvTab | null;
    if (paramTab && ['stock', 'transfers', 'movements', 'forecasting'].includes(paramTab)) {
      setTab(paramTab);
    }
  }, [searchParams]);

  const [adjustItem, setAdjustItem] = useState<InventoryRecord | null>(null);
  const [adjustDelta, setAdjustDelta] = useState('50');
  const [adjustType, setAdjustType] = useState<'STOCK_IN' | 'STOCK_OUT' | 'ADJUSTMENT'>('STOCK_IN');
  const [adjustRef, setAdjustRef] = useState('MANUAL-RECON-2026');

  const [transferModalOpen, setTransferModalOpen] = useState(false);
  const [fromLoc, setFromLoc] = useState(stores[0]?.name ?? 'Mumbai Warehouse');
  const [toLoc, setToLoc] = useState(stores[1]?.name ?? 'Delhi NCR Hub');
  const [trSku, setTrSku] = useState(products[0]?.sku ?? 'CEM-BAG-50');
  const [trQty, setTrQty] = useState('100');

  const totalValuation = inventory.reduce((sum, i) => sum + i.onHand * i.avgCost, 0);

  const stockColumns: Array<ColumnDef<InventoryRecord>> = [
    {
      key: 'sku',
      header: 'Product & SKU',
      sortable: true,
      sortValue: (r) => r.productName,
      csvValue: (r) => `${r.sku} - ${r.productName}`,
      render: (r) => (
        <div>
          <p className="font-semibold text-white">{r.productName}</p>
          <p className="text-xs text-[var(--text-muted)] font-mono">
            {r.sku} • Batch {r.batchNumber}
          </p>
        </div>
      ),
    },
    {
      key: 'location',
      header: 'Store / Warehouse',
      sortable: true,
      sortValue: (r) => r.locationName,
      csvValue: (r) => r.locationName,
      render: (r) => (
        <span className="text-xs text-[var(--text-secondary)]">{r.locationName}</span>
      ),
    },
    {
      key: 'onHand',
      header: 'On Hand / Available',
      sortable: true,
      align: 'end',
      sortValue: (r) => r.onHand,
      csvValue: (r) => r.onHand,
      render: (r) => (
        <div className="tabular-nums">
          <p className="font-semibold text-white">{r.onHand.toLocaleString('en-IN')}</p>
          <p className="text-[11px] text-[var(--text-muted)]">
            Avail: {Math.max(0, r.onHand - r.reserved)} • Res: {r.reserved}
          </p>
        </div>
      ),
    },
    {
      key: 'valuation',
      header: 'Valuation (WAC)',
      sortable: true,
      align: 'end',
      sortValue: (r) => r.onHand * r.avgCost,
      csvValue: (r) => r.onHand * r.avgCost,
      render: (r) => (
        <span className="tabular-nums text-xs font-medium text-white">
          {formatINR(r.onHand * r.avgCost)}
        </span>
      ),
    },
    {
      key: 'expiry',
      header: 'Expiry Date',
      csvValue: (r) => r.expiryDate ?? 'Non-perishable',
      render: (r) => (
        <span className="text-xs text-[var(--text-secondary)] font-mono">
          {r.expiryDate ?? 'N/A'}
        </span>
      ),
    },
    {
      key: 'status',
      header: 'Alert Status',
      csvValue: (r) => (r.onHand === 0 ? 'STOCKOUT' : r.onHand <= r.minThreshold ? 'LOW_STOCK' : 'ACTIVE'),
      render: (r) => (
        <StatusBadge
          status={r.onHand === 0 ? 'STOCKOUT' : r.onHand <= r.minThreshold ? 'LOW_STOCK' : 'ACTIVE'}
        />
      ),
    },
    {
      key: 'actions',
      header: 'Actions',
      align: 'end',
      render: (r) => (
        <button
          type="button"
          onClick={() => {
            setAdjustItem(r);
            setAdjustDelta('50');
            setAdjustType('STOCK_IN');
          }}
          className="inline-flex items-center gap-1 rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-surface-elevated)] px-2.5 py-1 text-xs font-medium hover:border-[var(--accent-light)]"
        >
          <SlidersHorizontal className="h-3 w-3" aria-hidden="true" />
          <span>Adjust</span>
        </button>
      ),
    },
  ];

  const handleAdjust = (e: React.FormEvent) => {
    e.preventDefault();
    if (!adjustItem) return;
    const raw = Number(adjustDelta);
    if (!Number.isFinite(raw) || raw === 0) return;
    const signedDelta = adjustType === 'STOCK_OUT' ? -Math.abs(raw) : raw;
    const ok = adjustStock(adjustItem.id, signedDelta, adjustType, adjustRef);
    if (ok) {
      setAdjustItem(null);
    }
  };

  const handleTransfer = (e: React.FormEvent) => {
    e.preventDefault();
    createTransfer(fromLoc, toLoc, trSku, Number(trQty) || 1);
    setTransferModalOpen(false);
  };

  return (
    <div className="space-y-5">
      <PageHeader
        title="Inventory & Stock Control"
        subtitle={`Concurrency-safe stock ledger, batch/expiry tracking, transfers & forecasting • Tracked Valuation: ${formatINRCompact(totalValuation)}`}
        actions={
          <button
            type="button"
            onClick={() => setTransferModalOpen(true)}
            className="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-[#7c3aed] to-[#6366f1] px-4 py-2 text-xs font-semibold text-white"
          >
            <ArrowLeftRight className="h-4 w-4" aria-hidden="true" />
            <span>New Stock Transfer</span>
          </button>
        }
      />

      {/* Tabs */}
      <div className="inline-flex flex-wrap rounded-xl border border-[var(--border-subtle)] bg-[var(--bg-surface)] p-1 text-xs gap-1">
        {[
          { id: 'stock', label: 'Real-Time Stock & Batches' },
          { id: 'transfers', label: 'Store Transfers' },
          { id: 'movements', label: 'Transaction Ledger' },
          { id: 'forecasting', label: 'Demand Forecasting' },
        ].map((item) => (
          <button
            key={item.id}
            type="button"
            onClick={() => setTab(item.id as InvTab)}
            className={`px-3.5 py-1.5 rounded-lg font-medium transition-colors ${
              tab === item.id
                ? 'bg-[#7c3aed] text-white'
                : 'text-[var(--text-secondary)] hover:text-white'
            }`}
          >
            {item.label}
          </button>
        ))}
      </div>

      {tab === 'stock' && (
        <DataTable
          caption="Inventory Stock Levels by Store and Warehouse"
          rows={inventory}
          columns={stockColumns}
          getRowId={(r) => r.id}
          searchPlaceholder="Search SKU, product, batch number, or location..."
          searchFilter={(r, q) =>
            `${r.sku} ${r.productName} ${r.batchNumber} ${r.locationName}`.toLowerCase().includes(q)
          }
          exportFilename="storesphere-inventory.csv"
        />
      )}

      {tab === 'transfers' && (
        <section aria-label="Stock Transfers" className="surface-card overflow-hidden">
          <div className="p-4 border-b border-[var(--border-subtle)] flex items-center justify-between">
            <h2 className="text-sm font-semibold text-white">Inter-Store &amp; Warehouse Transfers</h2>
          </div>
          <div className="divide-y divide-[var(--border-subtle)]">
            {transfers.map((tr) => (
              <div key={tr.id} className="p-4 flex flex-wrap items-center justify-between gap-3 text-xs">
                <div className="flex items-center gap-3">
                  <div className="h-9 w-9 rounded-lg bg-[#7c3aed]/15 flex items-center justify-center text-[#a78bfa]">
                    <Boxes className="h-4 w-4" aria-hidden="true" />
                  </div>
                  <div>
                    <p className="font-semibold text-white">
                      {tr.transferNumber} — {tr.productName} ({tr.quantity} units)
                    </p>
                    <p className="text-[var(--text-secondary)]">
                      {tr.fromLocation} → {tr.toLocation} • {tr.createdAt}
                    </p>
                  </div>
                </div>
                <StatusBadge status={tr.status} />
              </div>
            ))}
          </div>
        </section>
      )}

      {tab === 'movements' && (
        <section aria-label="Inventory Ledger" className="surface-card overflow-hidden">
          <div className="p-4 border-b border-[var(--border-subtle)]">
            <h2 className="text-sm font-semibold text-white">Immutable Stock Movement Ledger</h2>
          </div>
          <div className="divide-y divide-[var(--border-subtle)]">
            {movements.map((mv) => (
              <div key={mv.id} className="p-4 flex flex-wrap items-center justify-between gap-3 text-xs">
                <div>
                  <p className="font-semibold text-white">
                    {mv.productName} ({mv.sku}) — {mv.locationName}
                  </p>
                  <p className="text-[var(--text-muted)]">
                    Ref: {mv.reference} • Actor: {mv.actor} • {mv.timestamp}
                  </p>
                </div>
                <div className="flex items-center gap-3 tabular-nums">
                  <StatusBadge status={mv.type} />
                  <span className={`font-bold ${mv.delta >= 0 ? 'text-emerald-400' : 'text-rose-400'}`}>
                    {mv.delta >= 0 ? `+${mv.delta}` : mv.delta}
                  </span>
                  <span className="text-[var(--text-secondary)]">Bal: {mv.balanceAfter}</span>
                </div>
              </div>
            ))}
          </div>
        </section>
      )}

      {tab === 'forecasting' && (
        <section aria-label="Inventory Forecasting" className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {inventory
            .filter((i) => i.onHand <= i.minThreshold * 2)
            .map((item) => {
              const dailyBurn = Math.max(4, Math.round(item.minThreshold / 4));
              const daysLeft = Math.max(1, Math.floor(item.onHand / dailyBurn));
              const recommendedOrder = item.minThreshold * 5 - item.onHand;
              return (
                <article key={item.id} className="surface-card p-5 space-y-3">
                  <div className="flex items-start justify-between">
                    <div>
                      <h2 className="text-sm font-semibold text-white">{item.productName}</h2>
                      <p className="text-xs text-[var(--text-muted)]">{item.locationName}</p>
                    </div>
                    <TrendingUp className="h-4 w-4 text-[var(--accent-light)]" aria-hidden="true" />
                  </div>
                  <div className="grid grid-cols-3 gap-2 text-xs pt-1">
                    <div className="rounded-lg bg-[var(--bg-canvas)] p-2.5">
                      <p className="text-[var(--text-muted)]">Runway</p>
                      <p className="font-bold text-rose-400 tabular-nums">{daysLeft} days</p>
                    </div>
                    <div className="rounded-lg bg-[var(--bg-canvas)] p-2.5">
                      <p className="text-[var(--text-muted)]">Daily Burn</p>
                      <p className="font-bold text-white tabular-nums">{dailyBurn} / day</p>
                    </div>
                    <div className="rounded-lg bg-[var(--bg-canvas)] p-2.5">
                      <p className="text-[var(--text-muted)]">Suggested PO</p>
                      <p className="font-bold text-emerald-400 tabular-nums">{recommendedOrder} units</p>
                    </div>
                  </div>
                </article>
              );
            })}
        </section>
      )}

      {/* Stock Adjustment Modal */}
      <ModalDialog
        open={Boolean(adjustItem)}
        onClose={() => setAdjustItem(null)}
        title="Adjust Stock Level"
        subtitle={adjustItem ? `${adjustItem.productName} (${adjustItem.locationName})` : ''}
        footer={
          <>
            <button type="button" onClick={() => setAdjustItem(null)} className="rounded-lg border border-[var(--border-subtle)] px-4 py-2 text-xs">
              Cancel
            </button>
            <button type="submit" form="adjust-stock-form" className="rounded-lg bg-[var(--accent-primary)] px-4 py-2 text-xs font-semibold text-white">
              Commit Ledger Update
            </button>
          </>
        }
      >
        <form id="adjust-stock-form" onSubmit={handleAdjust} className="space-y-3.5">
          <div>
            <label htmlFor="adj-type" className="block text-xs text-[var(--text-secondary)] mb-1">Operation Type</label>
            <select
              id="adj-type"
              value={adjustType}
              onChange={(e) => setAdjustType(e.target.value as 'STOCK_IN' | 'STOCK_OUT' | 'ADJUSTMENT')}
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white"
            >
              <option value="STOCK_IN">Stock In (+)</option>
              <option value="STOCK_OUT">Stock Out (-)</option>
              <option value="ADJUSTMENT">Audit Reconciliation (+/-)</option>
            </select>
          </div>
          <div>
            <label htmlFor="adj-qty" className="block text-xs text-[var(--text-secondary)] mb-1">Quantity</label>
            <input
              id="adj-qty"
              type="number"
              required
              value={adjustDelta}
              onChange={(e) => setAdjustDelta(e.target.value)}
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white"
            />
          </div>
          <div>
            <label htmlFor="adj-ref" className="block text-xs text-[var(--text-secondary)] mb-1">Reference / Reason</label>
            <input
              id="adj-ref"
              required
              value={adjustRef}
              onChange={(e) => setAdjustRef(e.target.value)}
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm font-mono text-white"
            />
          </div>
        </form>
      </ModalDialog>

      {/* Create Transfer Modal */}
      <ModalDialog
        open={transferModalOpen}
        onClose={() => setTransferModalOpen(false)}
        title="Initiate Store / Warehouse Stock Transfer"
        footer={
          <>
            <button type="button" onClick={() => setTransferModalOpen(false)} className="rounded-lg border border-[var(--border-subtle)] px-4 py-2 text-xs">Cancel</button>
            <button type="submit" form="transfer-form" className="rounded-lg bg-[var(--accent-primary)] px-4 py-2 text-xs font-semibold text-white">Dispatch Transfer</button>
          </>
        }
      >
        <form id="transfer-form" onSubmit={handleTransfer} className="space-y-3.5">
          <div>
            <label htmlFor="tr-from" className="block text-xs text-[var(--text-secondary)] mb-1">Source Location</label>
            <select id="tr-from" value={fromLoc} onChange={(e) => setFromLoc(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white">
              {stores.map((s) => <option key={s.id} value={s.name}>{s.name}</option>)}
            </select>
          </div>
          <div>
            <label htmlFor="tr-to" className="block text-xs text-[var(--text-secondary)] mb-1">Destination Location</label>
            <select id="tr-to" value={toLoc} onChange={(e) => setToLoc(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white">
              {stores.map((s) => <option key={s.id} value={s.name}>{s.name}</option>)}
            </select>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label htmlFor="tr-sku" className="block text-xs text-[var(--text-secondary)] mb-1">Product SKU</label>
              <select id="tr-sku" value={trSku} onChange={(e) => setTrSku(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white">
                {products.map((p) => <option key={p.id} value={p.sku}>{p.sku} — {p.name}</option>)}
              </select>
            </div>
            <div>
              <label htmlFor="tr-qty" className="block text-xs text-[var(--text-secondary)] mb-1">Quantity</label>
              <input id="tr-qty" type="number" min="1" required value={trQty} onChange={(e) => setTrQty(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
            </div>
          </div>
        </form>
      </ModalDialog>
    </div>
  );
}
