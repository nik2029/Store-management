import { useState } from 'react';
import { Award, Plus, Users, Wallet } from 'lucide-react';
import { usePlatform } from '../services/platformStore';
import { formatINR } from '../lib/formatters';
import { PageHeader } from '../components/ui/PageStates';
import { StatusBadge } from '../components/ui/StatusBadge';
import { DataTable, type ColumnDef } from '../components/ui/DataTable';
import { ModalDialog } from '../components/ui/ModalDialog';
import type { CustomerProfile } from '../types/domain';

export function CustomersPage() {
  const { customers, orders, addCustomer, adjustStoreCredit } = usePlatform();
  const [segmentFilter, setSegmentFilter] = useState('ALL');
  const [addOpen, setAddOpen] = useState(false);
  const [selectedCustomer, setSelectedCustomer] = useState<CustomerProfile | null>(null);
  const [creditDelta, setCreditDelta] = useState('1000');

  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [phone, setPhone] = useState('');
  const [stateCode, setStateCode] = useState('27');
  const [address, setAddress] = useState('');
  const [segment, setSegment] = useState<CustomerProfile['segment']>('NEW');

  const filtered =
    segmentFilter === 'ALL' ? customers : customers.filter((c) => c.segment === segmentFilter);

  const columns: Array<ColumnDef<CustomerProfile>> = [
    {
      key: 'name',
      header: 'Customer & Contact',
      sortable: true,
      sortValue: (r) => r.fullName,
      csvValue: (r) => `${r.fullName} (${r.email})`,
      render: (r) => (
        <div className="flex items-center gap-3">
          <div className="h-9 w-9 rounded-lg bg-[#7c3aed]/15 flex items-center justify-center text-[#a78bfa] shrink-0">
            <Users className="h-4 w-4" aria-hidden="true" />
          </div>
          <div>
            <p className="font-semibold text-white">{r.fullName}</p>
            <p className="text-xs text-[var(--text-muted)]">
              {r.email} • {r.phone}
            </p>
          </div>
        </div>
      ),
    },
    {
      key: 'tier',
      header: 'Segment & Tier',
      csvValue: (r) => `${r.segment} / ${r.membershipTier}`,
      render: (r) => (
        <div className="flex items-center gap-1.5">
          <StatusBadge status={r.segment} />
          <StatusBadge status={r.membershipTier} tone="info" />
        </div>
      ),
    },
    {
      key: 'loyalty',
      header: 'Loyalty & Store Credit',
      sortable: true,
      align: 'end',
      sortValue: (r) => r.loyaltyPoints,
      csvValue: (r) => `${r.loyaltyPoints} pts / ₹${r.storeCredit}`,
      render: (r) => (
        <div className="text-xs tabular-nums">
          <p className="font-semibold text-amber-300 inline-flex items-center gap-1">
            <Award className="h-3.5 w-3.5" aria-hidden="true" />
            {r.loyaltyPoints.toLocaleString('en-IN')} pts
          </p>
          <p className="text-[var(--text-muted)]">Credit: {formatINR(r.storeCredit)}</p>
        </div>
      ),
    },
    {
      key: 'spent',
      header: 'Lifetime Spend',
      sortable: true,
      align: 'end',
      sortValue: (r) => r.totalSpent,
      csvValue: (r) => r.totalSpent,
      render: (r) => (
        <div className="tabular-nums">
          <p className="font-semibold text-white">{formatINR(r.totalSpent)}</p>
          <p className="text-[11px] text-[var(--text-muted)]">{r.ordersCount} orders</p>
        </div>
      ),
    },
    {
      key: 'actions',
      header: 'Profile',
      align: 'end',
      render: (r) => (
        <button
          type="button"
          onClick={() => setSelectedCustomer(r)}
          className="rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-surface-elevated)] px-2.5 py-1 text-xs font-medium hover:border-[var(--accent-light)]"
        >
          Customer 360°
        </button>
      ),
    },
  ];

  const liveSelected = selectedCustomer
    ? customers.find((c) => c.id === selectedCustomer.id) ?? selectedCustomer
    : null;

  const handleAdd = (e: React.FormEvent) => {
    e.preventDefault();
    if (!fullName.trim()) return;
    addCustomer({
      fullName: fullName.trim(),
      email: email.trim(),
      phone: phone.trim(),
      segment,
      membershipTier: segment === 'VIP' ? 'PLATINUM' : 'SILVER',
      loyaltyPoints: 0,
      storeCredit: 0,
      stateCode,
      address: address.trim(),
    });
    setFullName('');
    setEmail('');
    setAddOpen(false);
  };

  return (
    <div className="space-y-5">
      <PageHeader
        title="Customer Management & Segmentation"
        subtitle="Manage customer profiles, multi-address books, loyalty points, membership tiers & store credit wallets"
        actions={
          <button
            type="button"
            onClick={() => setAddOpen(true)}
            className="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-[#7c3aed] to-[#6366f1] px-4 py-2 text-xs font-semibold text-white"
          >
            <Plus className="h-4 w-4" aria-hidden="true" />
            <span>Add Customer</span>
          </button>
        }
      />

      <div className="inline-flex flex-wrap rounded-xl border border-[var(--border-subtle)] bg-[var(--bg-surface)] p-1 text-xs gap-1">
        {['ALL', 'VIP', 'WHOLESALE', 'LOYAL', 'NEW'].map((seg) => (
          <button
            key={seg}
            type="button"
            onClick={() => setSegmentFilter(seg)}
            className={`px-3.5 py-1.5 rounded-lg font-medium transition-colors ${
              segmentFilter === seg ? 'bg-[#7c3aed] text-white' : 'text-[var(--text-secondary)] hover:text-white'
            }`}
          >
            {seg === 'ALL' ? 'All Segments' : seg}
          </button>
        ))}
      </div>

      <DataTable
        caption="Customer Profiles & Loyalty Directory"
        rows={filtered}
        columns={columns}
        getRowId={(r) => r.id}
        searchPlaceholder="Search customer name, email, or phone..."
        searchFilter={(r, q) =>
          `${r.fullName} ${r.email} ${r.phone} ${r.address}`.toLowerCase().includes(q)
        }
        exportFilename="storesphere-customers.csv"
      />

      {/* Add Customer Modal */}
      <ModalDialog
        open={addOpen}
        onClose={() => setAddOpen(false)}
        title="Register Customer"
        footer={
          <>
            <button type="button" onClick={() => setAddOpen(false)} className="rounded-lg border border-[var(--border-subtle)] px-4 py-2 text-xs">Cancel</button>
            <button type="submit" form="cus-form" className="rounded-lg bg-[var(--accent-primary)] px-4 py-2 text-xs font-semibold text-white">Save Customer</button>
          </>
        }
      >
        <form id="cus-form" onSubmit={handleAdd} className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
          <div className="sm:col-span-2">
            <label htmlFor="c-name" className="block text-xs text-[var(--text-secondary)] mb-1">Full / Company Name *</label>
            <input id="c-name" required value={fullName} onChange={(e) => setFullName(e.target.value)} autoComplete="name" className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
          <div>
            <label htmlFor="c-email" className="block text-xs text-[var(--text-secondary)] mb-1">Email *</label>
            <input id="c-email" type="email" required value={email} onChange={(e) => setEmail(e.target.value)} autoComplete="email" className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
          <div>
            <label htmlFor="c-phone" className="block text-xs text-[var(--text-secondary)] mb-1">Phone</label>
            <input id="c-phone" value={phone} onChange={(e) => setPhone(e.target.value)} autoComplete="tel" className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
          <div>
            <label htmlFor="c-seg" className="block text-xs text-[var(--text-secondary)] mb-1">Segment</label>
            <select id="c-seg" value={segment} onChange={(e) => setSegment(e.target.value as CustomerProfile['segment'])} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white">
              <option value="NEW">New</option>
              <option value="LOYAL">Loyal</option>
              <option value="WHOLESALE">Wholesale</option>
              <option value="VIP">VIP</option>
            </select>
          </div>
          <div>
            <label htmlFor="c-state" className="block text-xs text-[var(--text-secondary)] mb-1">GST State Code</label>
            <input id="c-state" maxLength={2} value={stateCode} onChange={(e) => setStateCode(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm font-mono text-white" />
          </div>
          <div className="sm:col-span-2">
            <label htmlFor="c-addr" className="block text-xs text-[var(--text-secondary)] mb-1">Primary Address</label>
            <textarea id="c-addr" value={address} onChange={(e) => setAddress(e.target.value)} autoComplete="street-address" className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
        </form>
      </ModalDialog>

      {/* Customer 360 Modal */}
      <ModalDialog
        open={Boolean(liveSelected)}
        onClose={() => setSelectedCustomer(null)}
        title={liveSelected ? liveSelected.fullName : 'Customer 360°'}
        subtitle={liveSelected ? `${liveSelected.email} • ${liveSelected.phone}` : ''}
      >
        {liveSelected && (
          <div className="space-y-4 text-xs">
            <div className="rounded-xl bg-[var(--bg-canvas)] p-3.5 border border-[var(--border-subtle)] space-y-1">
              <p className="text-[var(--text-muted)]">Registered Address (State {liveSelected.stateCode})</p>
              <p className="text-white">{liveSelected.address}</p>
            </div>

            <div className="rounded-xl bg-[var(--bg-canvas)] p-3.5 border border-[var(--border-subtle)] flex flex-wrap items-center justify-between gap-3">
              <div className="flex items-center gap-2">
                <Wallet className="h-4 w-4 text-emerald-400" aria-hidden="true" />
                <div>
                  <p className="text-[var(--text-muted)]">Store Credit Balance</p>
                  <p className="text-base font-bold text-white tabular-nums">{formatINR(liveSelected.storeCredit)}</p>
                </div>
              </div>
              <div className="flex items-center gap-2">
                <input
                  type="number"
                  aria-label="Store credit delta"
                  value={creditDelta}
                  onChange={(e) => setCreditDelta(e.target.value)}
                  className="w-24 rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-surface)] px-2.5 py-1.5 text-white"
                />
                <button
                  type="button"
                  onClick={() => adjustStoreCredit(liveSelected.id, Number(creditDelta) || 0)}
                  className="rounded-lg bg-[var(--accent-primary)] px-3 py-1.5 font-semibold text-white"
                >
                  Credit Wallet
                </button>
              </div>
            </div>

            <div className="space-y-2">
              <p className="font-semibold text-white">Recent Purchase History</p>
              {orders.filter((o) => o.customerId === liveSelected.id).length === 0 ? (
                <p className="text-[var(--text-muted)]">No orders recorded yet.</p>
              ) : (
                orders
                  .filter((o) => o.customerId === liveSelected.id)
                  .map((o) => (
                    <div key={o.id} className="flex items-center justify-between rounded-lg bg-[var(--bg-surface-elevated)]/60 px-3 py-2">
                      <span className="font-mono text-white">{o.orderNumber}</span>
                      <StatusBadge status={o.status} />
                      <span className="font-semibold tabular-nums">{formatINR(o.grandTotal)}</span>
                    </div>
                  ))
              )}
            </div>
          </div>
        )}
      </ModalDialog>
    </div>
  );
}
