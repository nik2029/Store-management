import { useState } from 'react';
import { Building2, Clock, MapPin, Plus, Power, Store } from 'lucide-react';
import { usePlatform } from '../services/platformStore';
import { formatINRCompact } from '../lib/formatters';
import { PageHeader } from '../components/ui/PageStates';
import { StatusBadge } from '../components/ui/StatusBadge';
import { DataTable, type ColumnDef } from '../components/ui/DataTable';
import { ModalDialog } from '../components/ui/ModalDialog';
import type { StoreLocation } from '../types/domain';

export function StoresPage() {
  const { stores, addStore, toggleStoreOpen } = usePlatform();
  const [modalOpen, setModalOpen] = useState(false);

  const [code, setCode] = useState('STR-PUN-06');
  const [name, setName] = useState('');
  const [city, setCity] = useState('');
  const [state, setState] = useState('Maharashtra');
  const [stateCode, setStateCode] = useState('27');
  const [gstin, setGstin] = useState('27AABCS1429B1Z8');
  const [phone, setPhone] = useState('+91 20 4012 9000');
  const [operatingHours, setOperatingHours] = useState('09:00 – 21:30 IST');
  const [allowNegativeStock, setAllowNegativeStock] = useState(false);

  const columns: Array<ColumnDef<StoreLocation>> = [
    {
      key: 'name',
      header: 'Store / Hub',
      sortable: true,
      sortValue: (r) => r.name,
      csvValue: (r) => `${r.code} - ${r.name}`,
      render: (r) => (
        <div>
          <p className="font-semibold text-white">{r.name}</p>
          <p className="text-xs text-[var(--text-muted)] font-mono">
            {r.code} • GSTIN: {r.gstin}
          </p>
        </div>
      ),
    },
    {
      key: 'city',
      header: 'Location',
      sortable: true,
      sortValue: (r) => r.city,
      csvValue: (r) => `${r.city}, ${r.state}`,
      render: (r) => (
        <span className="inline-flex items-center gap-1.5 text-xs text-[var(--text-secondary)]">
          <MapPin className="h-3.5 w-3.5 text-[var(--accent-light)]" aria-hidden="true" />
          {r.city}, {r.state} ({r.stateCode})
        </span>
      ),
    },
    {
      key: 'hours',
      header: 'Operating Hours',
      csvValue: (r) => r.operatingHours,
      render: (r) => (
        <span className="inline-flex items-center gap-1.5 text-xs text-[var(--text-secondary)]">
          <Clock className="h-3.5 w-3.5 text-[var(--text-muted)]" aria-hidden="true" />
          {r.operatingHours}
        </span>
      ),
    },
    {
      key: 'stockUnits',
      header: 'Stock Units',
      sortable: true,
      align: 'end',
      sortValue: (r) => r.stockUnits,
      csvValue: (r) => r.stockUnits,
      render: (r) => (
        <span className="font-semibold text-white tabular-nums">
          {r.stockUnits.toLocaleString('en-IN')}
        </span>
      ),
    },
    {
      key: 'revenue',
      header: 'Monthly Revenue',
      sortable: true,
      align: 'end',
      sortValue: (r) => r.monthlyRevenue,
      csvValue: (r) => r.monthlyRevenue,
      render: (r) => (
        <span className="font-semibold text-emerald-400 tabular-nums">
          {formatINRCompact(r.monthlyRevenue)}
        </span>
      ),
    },
    {
      key: 'status',
      header: 'Status',
      csvValue: (r) => (r.isOpen ? 'OPEN' : 'CLOSED'),
      render: (r) => <StatusBadge status={r.isOpen ? 'OPEN' : 'CLOSED'} />,
    },
    {
      key: 'actions',
      header: 'Lifecycle',
      align: 'end',
      render: (r) => (
        <button
          type="button"
          onClick={() => toggleStoreOpen(r.id)}
          className="inline-flex items-center gap-1.5 rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-surface-elevated)] px-2.5 py-1 text-xs font-medium hover:border-[var(--accent-light)]"
        >
          <Power className="h-3 w-3" aria-hidden="true" />
          <span>{r.isOpen ? 'Close Store' : 'Open Store'}</span>
        </button>
      ),
    },
  ];

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim() || !city.trim()) return;
    addStore({
      code: code.trim(),
      name: name.trim(),
      city: city.trim(),
      state: state.trim(),
      stateCode: stateCode.trim(),
      gstin: gstin.trim().toUpperCase(),
      phone: phone.trim(),
      isOpen: true,
      allowNegativeStock,
      operatingHours,
    });
    setName('');
    setCity('');
    setModalOpen(false);
  };

  return (
    <div className="space-y-5">
      <PageHeader
        title="Store Management"
        subtitle="Manage multi-store profiles, GST state codes, operating hours, negative-stock policies & open/close lifecycle"
        actions={
          <button
            type="button"
            onClick={() => setModalOpen(true)}
            className="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-[#7c3aed] to-[#6366f1] px-4 py-2.5 text-xs font-semibold text-white shadow-[0_4px_16px_var(--accent-glow)] hover:opacity-95"
          >
            <Plus className="h-4 w-4" aria-hidden="true" />
            <span>Register Store</span>
          </button>
        }
      />

      {/* Summary KPIs */}
      <section aria-label="Store Network KPIs" className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <article className="surface-card p-4 flex items-center gap-3.5">
          <div className="h-10 w-10 rounded-xl bg-[#7c3aed]/20 flex items-center justify-center text-[#a78bfa]">
            <Store className="h-5 w-5" aria-hidden="true" />
          </div>
          <div>
            <p className="text-xs text-[var(--text-secondary)]">Active Store Locations</p>
            <p className="text-2xl font-bold text-white tabular-nums">
              {stores.filter((s) => s.isOpen).length} / {stores.length}
            </p>
          </div>
        </article>
        <article className="surface-card p-4 flex items-center gap-3.5">
          <div className="h-10 w-10 rounded-xl bg-emerald-500/15 flex items-center justify-center text-emerald-400">
            <Building2 className="h-5 w-5" aria-hidden="true" />
          </div>
          <div>
            <p className="text-xs text-[var(--text-secondary)]">Combined Store Revenue</p>
            <p className="text-2xl font-bold text-white tabular-nums">
              {formatINRCompact(stores.reduce((sum, s) => sum + s.monthlyRevenue, 0))}
            </p>
          </div>
        </article>
        <article className="surface-card p-4 flex items-center gap-3.5">
          <div className="h-10 w-10 rounded-xl bg-cyan-500/15 flex items-center justify-center text-cyan-400">
            <MapPin className="h-5 w-5" aria-hidden="true" />
          </div>
          <div>
            <p className="text-xs text-[var(--text-secondary)]">Assigned Store Staff</p>
            <p className="text-2xl font-bold text-white tabular-nums">
              {stores.reduce((sum, s) => sum + s.staffCount, 0)}
            </p>
          </div>
        </article>
      </section>

      <DataTable
        caption="Store Locations Directory"
        rows={stores}
        columns={columns}
        getRowId={(r) => r.id}
        searchPlaceholder="Search stores by name, code, city, or GSTIN..."
        searchFilter={(r, q) =>
          `${r.name} ${r.code} ${r.city} ${r.gstin}`.toLowerCase().includes(q)
        }
        exportFilename="storesphere-stores.csv"
      />

      <ModalDialog
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title="Register New Store"
        subtitle="Configure Indian GSTIN, state code for CGST/SGST/IGST routing & inventory guardrails"
        footer={
          <>
            <button
              type="button"
              onClick={() => setModalOpen(false)}
              className="rounded-lg border border-[var(--border-subtle)] px-4 py-2 text-xs font-medium text-[var(--text-secondary)] hover:text-white"
            >
              Cancel
            </button>
            <button
              type="submit"
              form="register-store-form"
              className="rounded-lg bg-[var(--accent-primary)] px-4 py-2 text-xs font-semibold text-white hover:bg-[#6d28d9]"
            >
              Save Store
            </button>
          </>
        }
      >
        <form id="register-store-form" onSubmit={handleSubmit} className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          <div className="sm:col-span-2">
            <label htmlFor="store-name" className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
              Store Name *
            </label>
            <input
              id="store-name"
              required
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="e.g. Pune West Flagship Store"
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white"
            />
          </div>

          <div>
            <label htmlFor="store-code" className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
              Store Code *
            </label>
            <input
              id="store-code"
              required
              value={code}
              onChange={(e) => setCode(e.target.value)}
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm font-mono text-white"
            />
          </div>

          <div>
            <label htmlFor="store-city" className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
              City *
            </label>
            <input
              id="store-city"
              required
              value={city}
              onChange={(e) => setCity(e.target.value)}
              placeholder="Pune"
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white"
            />
          </div>

          <div>
            <label htmlFor="store-state" className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
              State
            </label>
            <input
              id="store-state"
              value={state}
              onChange={(e) => setState(e.target.value)}
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white"
            />
          </div>

          <div>
            <label htmlFor="store-state-code" className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
              GST State Code (2 digits)
            </label>
            <input
              id="store-state-code"
              maxLength={2}
              value={stateCode}
              onChange={(e) => setStateCode(e.target.value)}
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm font-mono text-white"
            />
          </div>

          <div>
            <label htmlFor="store-gstin" className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
              Store GSTIN *
            </label>
            <input
              id="store-gstin"
              required
              maxLength={15}
              value={gstin}
              onChange={(e) => setGstin(e.target.value)}
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm font-mono text-white"
            />
          </div>

          <div>
            <label htmlFor="store-hours" className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
              Operating Hours
            </label>
            <input
              id="store-hours"
              value={operatingHours}
              onChange={(e) => setOperatingHours(e.target.value)}
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white"
            />
          </div>

          <div className="sm:col-span-2">
            <label htmlFor="store-phone" className="block text-xs font-medium text-[var(--text-secondary)] mb-1">
              Store Contact Phone
            </label>
            <input
              id="store-phone"
              value={phone}
              onChange={(e) => setPhone(e.target.value)}
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white"
            />
          </div>

          <div className="sm:col-span-2 flex items-center gap-2.5 pt-1">
            <input
              id="neg-stock-flag"
              type="checkbox"
              checked={allowNegativeStock}
              onChange={(e) => setAllowNegativeStock(e.target.checked)}
              className="h-4 w-4"
            />
            <label htmlFor="neg-stock-flag" className="text-xs text-[var(--text-secondary)]">
              Allow negative stock at this store (disabled by default to prevent overselling)
            </label>
          </div>
        </form>
      </ModalDialog>
    </div>
  );
}
