import { useState } from 'react';
import { Check, ClipboardList, PackageCheck, Plus } from 'lucide-react';
import { usePlatform } from '../services/platformStore';
import { formatINR } from '../lib/formatters';
import { PageHeader } from '../components/ui/PageStates';
import { StatusBadge } from '../components/ui/StatusBadge';
import { DataTable, type ColumnDef } from '../components/ui/DataTable';
import { ModalDialog } from '../components/ui/ModalDialog';
import type { PurchaseOrder } from '../types/domain';

export function PurchasesPage() {
  const {
    purchaseOrders,
    suppliers,
    stores,
    products,
    createPurchaseOrder,
    approvePurchaseOrder,
    receivePurchaseOrder,
  } = usePlatform();

  const [createOpen, setCreateOpen] = useState(false);
  const [grnPo, setGrnPo] = useState<PurchaseOrder | null>(null);
  const [grnQty, setGrnQty] = useState('100');

  const [supplierId, setSupplierId] = useState(suppliers[0]?.id ?? 'sup-1');
  const [destination, setDestination] = useState(stores[0]?.name ?? 'Mumbai Warehouse');
  const [sku, setSku] = useState(products[0]?.sku ?? 'CEM-BAG-50');
  const [qty, setQty] = useState('500');
  const [unitCost, setUnitCost] = useState('335');

  const columns: Array<ColumnDef<PurchaseOrder>> = [
    {
      key: 'poNumber',
      header: 'PO Number & Supplier',
      sortable: true,
      sortValue: (r) => r.poNumber,
      csvValue: (r) => `${r.poNumber} - ${r.supplierName}`,
      render: (r) => (
        <div className="flex items-center gap-3">
          <div className="h-9 w-9 rounded-lg bg-[#7c3aed]/15 flex items-center justify-center text-[#a78bfa] shrink-0">
            <ClipboardList className="h-4 w-4" aria-hidden="true" />
          </div>
          <div>
            <p className="font-semibold text-white font-mono">{r.poNumber}</p>
            <p className="text-xs text-[var(--text-secondary)]">{r.supplierName}</p>
          </div>
        </div>
      ),
    },
    {
      key: 'destination',
      header: 'Destination',
      csvValue: (r) => r.destinationName,
      render: (r) => <span className="text-xs text-[var(--text-secondary)]">{r.destinationName}</span>,
    },
    {
      key: 'items',
      header: 'Line Summary & GRN',
      csvValue: (r) =>
        r.items.map((i) => `${i.sku} (${i.receivedQty}/${i.orderedQty})`).join('; '),
      render: (r) => {
        const first = r.items[0];
        return (
          <div className="text-xs tabular-nums">
            <p className="text-white font-medium">{first.name}</p>
            <p className="text-[var(--text-muted)]">
              Received {first.receivedQty} / {first.orderedQty} units
            </p>
          </div>
        );
      },
    },
    {
      key: 'total',
      header: 'PO Value',
      sortable: true,
      align: 'end',
      sortValue: (r) => r.totalAmount,
      csvValue: (r) => r.totalAmount,
      render: (r) => (
        <span className="font-semibold text-white tabular-nums">{formatINR(r.totalAmount)}</span>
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
      header: 'Workflow',
      align: 'end',
      render: (r) => (
        <div className="inline-flex items-center gap-1.5">
          {r.status === 'PENDING' && (
            <button
              type="button"
              onClick={() => approvePurchaseOrder(r.id)}
              className="inline-flex items-center gap-1 rounded-lg bg-[#7c3aed]/25 border border-[#7c3aed]/40 px-2.5 py-1 text-xs font-medium text-white hover:bg-[#7c3aed]/40"
            >
              <Check className="h-3 w-3" aria-hidden="true" />
              <span>Approve</span>
            </button>
          )}
          {(r.status === 'CONFIRMED' || r.status === 'PARTIALLY_RECEIVED') && (
            <button
              type="button"
              onClick={() => {
                const rem = r.items[0].orderedQty - r.items[0].receivedQty;
                setGrnPo(r);
                setGrnQty(String(rem));
              }}
              className="inline-flex items-center gap-1 rounded-lg bg-emerald-600/20 border border-emerald-500/40 px-2.5 py-1 text-xs font-medium text-emerald-300 hover:bg-emerald-600/35"
            >
              <PackageCheck className="h-3 w-3" aria-hidden="true" />
              <span>Record GRN</span>
            </button>
          )}
        </div>
      ),
    },
  ];

  const handleCreatePo = (e: React.FormEvent) => {
    e.preventDefault();
    createPurchaseOrder(supplierId, destination, sku, Number(qty) || 100, Number(unitCost) || 100);
    setCreateOpen(false);
  };

  const handleGrn = (e: React.FormEvent) => {
    e.preventDefault();
    if (!grnPo) return;
    receivePurchaseOrder(grnPo.id, Number(grnQty) || 0);
    setGrnPo(null);
  };

  return (
    <div className="space-y-5">
      <PageHeader
        title="Purchase Orders & Goods Receipt (GRN)"
        subtitle="Manage procurement approvals, partial deliveries, supplier returns & automated stock-in updates"
        actions={
          <button
            type="button"
            onClick={() => setCreateOpen(true)}
            className="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-[#7c3aed] to-[#6366f1] px-4 py-2 text-xs font-semibold text-white"
          >
            <Plus className="h-4 w-4" aria-hidden="true" />
            <span>Create Purchase Order</span>
          </button>
        }
      />

      <DataTable
        caption="Purchase Orders & GRN Status"
        rows={purchaseOrders}
        columns={columns}
        getRowId={(r) => r.id}
        searchPlaceholder="Search PO number, supplier, SKU, or destination..."
        searchFilter={(r, q) =>
          `${r.poNumber} ${r.supplierName} ${r.destinationName} ${r.items[0]?.sku ?? ''}`
            .toLowerCase()
            .includes(q)
        }
        exportFilename="storesphere-purchase-orders.csv"
      />

      <ModalDialog
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        title="Create Purchase Order"
        footer={
          <>
            <button type="button" onClick={() => setCreateOpen(false)} className="rounded-lg border border-[var(--border-subtle)] px-4 py-2 text-xs">Cancel</button>
            <button type="submit" form="po-form" className="rounded-lg bg-[var(--accent-primary)] px-4 py-2 text-xs font-semibold text-white">Submit for Approval</button>
          </>
        }
      >
        <form id="po-form" onSubmit={handleCreatePo} className="space-y-3.5">
          <div>
            <label htmlFor="po-sup" className="block text-xs text-[var(--text-secondary)] mb-1">Supplier</label>
            <select id="po-sup" value={supplierId} onChange={(e) => setSupplierId(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white">
              {suppliers.map((s) => <option key={s.id} value={s.id}>{s.legalName}</option>)}
            </select>
          </div>
          <div>
            <label htmlFor="po-dest" className="block text-xs text-[var(--text-secondary)] mb-1">Receiving Store / Warehouse</label>
            <select id="po-dest" value={destination} onChange={(e) => setDestination(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white">
              {stores.map((st) => <option key={st.id} value={st.name}>{st.name}</option>)}
            </select>
          </div>
          <div>
            <label htmlFor="po-sku" className="block text-xs text-[var(--text-secondary)] mb-1">Product SKU</label>
            <select
              id="po-sku"
              value={sku}
              onChange={(e) => {
                setSku(e.target.value);
                const found = products.find((p) => p.sku === e.target.value);
                if (found) setUnitCost(String(found.costPrice));
              }}
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white"
            >
              {products.map((p) => <option key={p.id} value={p.sku}>{p.sku} — {p.name}</option>)}
            </select>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label htmlFor="po-qty" className="block text-xs text-[var(--text-secondary)] mb-1">Order Quantity</label>
              <input id="po-qty" type="number" min="1" required value={qty} onChange={(e) => setQty(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
            </div>
            <div>
              <label htmlFor="po-cost" className="block text-xs text-[var(--text-secondary)] mb-1">Unit Cost (₹)</label>
              <input id="po-cost" type="number" min="1" required value={unitCost} onChange={(e) => setUnitCost(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
            </div>
          </div>
        </form>
      </ModalDialog>

      <ModalDialog
        open={Boolean(grnPo)}
        onClose={() => setGrnPo(null)}
        title="Record Goods Received Note (GRN)"
        subtitle={grnPo ? `${grnPo.poNumber} • Supports partial & full deliveries` : ''}
        footer={
          <>
            <button type="button" onClick={() => setGrnPo(null)} className="rounded-lg border border-[var(--border-subtle)] px-4 py-2 text-xs">Cancel</button>
            <button type="submit" form="grn-form" className="rounded-lg bg-emerald-600 px-4 py-2 text-xs font-semibold text-white">Confirm Receipt</button>
          </>
        }
      >
        {grnPo && (
          <form id="grn-form" onSubmit={handleGrn} className="space-y-3">
            <p className="text-xs text-[var(--text-secondary)]">
              Item: <strong className="text-white">{grnPo.items[0].name}</strong> (Ordered: {grnPo.items[0].orderedQty}, Already Received: {grnPo.items[0].receivedQty})
            </p>
            <div>
              <label htmlFor="grn-qty" className="block text-xs text-[var(--text-secondary)] mb-1">Quantity Received Now</label>
              <input
                id="grn-qty"
                type="number"
                min="1"
                max={grnPo.items[0].orderedQty - grnPo.items[0].receivedQty}
                required
                value={grnQty}
                onChange={(e) => setGrnQty(e.target.value)}
                className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white"
              />
            </div>
          </form>
        )}
      </ModalDialog>
    </div>
  );
}
