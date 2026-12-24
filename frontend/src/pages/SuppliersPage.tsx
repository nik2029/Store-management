import { useState } from 'react';
import { Banknote, Plus, Star, Truck } from 'lucide-react';
import { usePlatform } from '../services/platformStore';
import { formatINR } from '../lib/formatters';
import { PageHeader } from '../components/ui/PageStates';
import { StatusBadge } from '../components/ui/StatusBadge';
import { DataTable, type ColumnDef } from '../components/ui/DataTable';
import { ModalDialog } from '../components/ui/ModalDialog';
import type { SupplierProfile } from '../types/domain';

export function SuppliersPage() {
  const { suppliers, addSupplier, recordSupplierPayment } = usePlatform();
  const [addOpen, setAddOpen] = useState(false);
  const [paySupplier, setPaySupplier] = useState<SupplierProfile | null>(null);
  const [payAmount, setPayAmount] = useState('50000');

  const [legalName, setLegalName] = useState('');
  const [code, setCode] = useState('SUP-NEW-05');
  const [gstin, setGstin] = useState('27AAACN1234K1Z5');
  const [contactName, setContactName] = useState('');
  const [email, setEmail] = useState('');
  const [phone, setPhone] = useState('+91 98200 11223');
  const [city, setCity] = useState('Pune');

  const columns: Array<ColumnDef<SupplierProfile>> = [
    {
      key: 'name',
      header: 'Supplier & GSTIN',
      sortable: true,
      sortValue: (r) => r.legalName,
      csvValue: (r) => `${r.legalName} (${r.gstin})`,
      render: (r) => (
        <div className="flex items-center gap-3">
          <div className="h-9 w-9 rounded-lg bg-[#7c3aed]/15 flex items-center justify-center text-[#a78bfa] shrink-0">
            <Truck className="h-4 w-4" aria-hidden="true" />
          </div>
          <div>
            <p className="font-semibold text-white">{r.legalName}</p>
            <p className="text-xs text-[var(--text-muted)] font-mono">
              {r.code} • GSTIN: {r.gstin}
            </p>
          </div>
        </div>
      ),
    },
    {
      key: 'contact',
      header: 'Contact',
      csvValue: (r) => `${r.contactName} (${r.email})`,
      render: (r) => (
        <div className="text-xs">
          <p className="font-medium text-white">{r.contactName}</p>
          <p className="text-[var(--text-muted)]">{r.email} • {r.city}</p>
        </div>
      ),
    },
    {
      key: 'performance',
      header: 'Performance',
      sortable: true,
      sortValue: (r) => r.onTimePct,
      csvValue: (r) => `${r.rating} / ${r.onTimePct}%`,
      render: (r) => (
        <div className="text-xs tabular-nums">
          <p className="inline-flex items-center gap-1 font-semibold text-amber-300">
            <Star className="h-3.5 w-3.5 fill-amber-400 text-amber-400" aria-hidden="true" />
            {r.rating.toFixed(1)}
          </p>
          <p className="text-[var(--text-muted)]">{r.onTimePct}% on-time</p>
        </div>
      ),
    },
    {
      key: 'balance',
      header: 'Outstanding Payable',
      sortable: true,
      align: 'end',
      sortValue: (r) => r.outstandingBalance,
      csvValue: (r) => r.outstandingBalance,
      render: (r) => (
        <span className="font-semibold text-white tabular-nums">
          {formatINR(r.outstandingBalance)}
        </span>
      ),
    },
    {
      key: 'kyc',
      header: 'KYC',
      csvValue: (r) => r.kycStatus,
      render: (r) => <StatusBadge status={r.kycStatus} />,
    },
    {
      key: 'actions',
      header: 'Settlement',
      align: 'end',
      render: (r) => (
        <button
          type="button"
          disabled={r.outstandingBalance <= 0}
          onClick={() => {
            setPaySupplier(r);
            setPayAmount(String(Math.min(100000, r.outstandingBalance)));
          }}
          className="inline-flex items-center gap-1.5 rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-surface-elevated)] px-2.5 py-1 text-xs font-medium disabled:opacity-40 hover:border-[var(--accent-light)]"
        >
          <Banknote className="h-3.5 w-3.5" aria-hidden="true" />
          <span>Pay Balance</span>
        </button>
      ),
    },
  ];

  const handleAdd = (e: React.FormEvent) => {
    e.preventDefault();
    if (!legalName.trim()) return;
    addSupplier({
      code: code.trim(),
      legalName: legalName.trim(),
      gstin: gstin.trim().toUpperCase(),
      contactName: contactName.trim() || 'Account Desk',
      email: email.trim() || 'billing@supplier.in',
      phone: phone.trim(),
      city: city.trim(),
      kycStatus: 'VERIFIED',
      outstandingBalance: 0,
      suppliedSkus: [],
    });
    setLegalName('');
    setAddOpen(false);
  };

  const handlePayment = (e: React.FormEvent) => {
    e.preventDefault();
    if (!paySupplier) return;
    const amt = Number(payAmount);
    if (amt > 0) {
      recordSupplierPayment(paySupplier.id, amt);
      setPaySupplier(null);
    }
  };

  return (
    <div className="space-y-5">
      <PageHeader
        title="Supplier Management"
        subtitle="Manage vendor KYC & GSTIN verification, supplier catalogs, SLA performance & accounts payable settlements"
        actions={
          <button
            type="button"
            onClick={() => setAddOpen(true)}
            className="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-[#7c3aed] to-[#6366f1] px-4 py-2 text-xs font-semibold text-white"
          >
            <Plus className="h-4 w-4" aria-hidden="true" />
            <span>Onboard Supplier</span>
          </button>
        }
      />

      <DataTable
        caption="Approved Suppliers Directory"
        rows={suppliers}
        columns={columns}
        getRowId={(r) => r.id}
        searchPlaceholder="Search supplier legal name, code, GSTIN, or city..."
        searchFilter={(r, q) =>
          `${r.legalName} ${r.code} ${r.gstin} ${r.city}`.toLowerCase().includes(q)
        }
        exportFilename="storesphere-suppliers.csv"
      />

      <ModalDialog
        open={addOpen}
        onClose={() => setAddOpen(false)}
        title="Onboard New Supplier"
        footer={
          <>
            <button type="button" onClick={() => setAddOpen(false)} className="rounded-lg border border-[var(--border-subtle)] px-4 py-2 text-xs">Cancel</button>
            <button type="submit" form="sup-form" className="rounded-lg bg-[var(--accent-primary)] px-4 py-2 text-xs font-semibold text-white">Register Supplier</button>
          </>
        }
      >
        <form id="sup-form" onSubmit={handleAdd} className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
          <div className="sm:col-span-2">
            <label htmlFor="s-legal" className="block text-xs text-[var(--text-secondary)] mb-1">Legal Name *</label>
            <input id="s-legal" required value={legalName} onChange={(e) => setLegalName(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
          <div>
            <label htmlFor="s-code" className="block text-xs text-[var(--text-secondary)] mb-1">Vendor Code</label>
            <input id="s-code" required value={code} onChange={(e) => setCode(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm font-mono text-white" />
          </div>
          <div>
            <label htmlFor="s-gstin" className="block text-xs text-[var(--text-secondary)] mb-1">GSTIN *</label>
            <input id="s-gstin" required value={gstin} onChange={(e) => setGstin(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm font-mono text-white" />
          </div>
          <div>
            <label htmlFor="s-contact" className="block text-xs text-[var(--text-secondary)] mb-1">Contact Name</label>
            <input id="s-contact" value={contactName} onChange={(e) => setContactName(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
          <div>
            <label htmlFor="s-email" className="block text-xs text-[var(--text-secondary)] mb-1">Email</label>
            <input id="s-email" type="email" value={email} onChange={(e) => setEmail(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
          <div>
            <label htmlFor="s-phone" className="block text-xs text-[var(--text-secondary)] mb-1">Phone</label>
            <input id="s-phone" value={phone} onChange={(e) => setPhone(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
          <div>
            <label htmlFor="s-city" className="block text-xs text-[var(--text-secondary)] mb-1">City</label>
            <input id="s-city" value={city} onChange={(e) => setCity(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
        </form>
      </ModalDialog>

      <ModalDialog
        open={Boolean(paySupplier)}
        onClose={() => setPaySupplier(null)}
        title="Record Supplier Payment"
        subtitle={paySupplier ? `${paySupplier.legalName} • Due: ${formatINR(paySupplier.outstandingBalance)}` : ''}
        footer={
          <>
            <button type="button" onClick={() => setPaySupplier(null)} className="rounded-lg border border-[var(--border-subtle)] px-4 py-2 text-xs">Cancel</button>
            <button type="submit" form="sup-pay-form" className="rounded-lg bg-emerald-600 px-4 py-2 text-xs font-semibold text-white">Confirm Payment</button>
          </>
        }
      >
        <form id="sup-pay-form" onSubmit={handlePayment} className="space-y-3">
          <div>
            <label htmlFor="sup-pay-amt" className="block text-xs text-[var(--text-secondary)] mb-1">Payment Amount (₹)</label>
            <input
              id="sup-pay-amt"
              type="number"
              min="1"
              max={paySupplier?.outstandingBalance}
              required
              value={payAmount}
              onChange={(e) => setPayAmount(e.target.value)}
              className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white"
            />
          </div>
        </form>
      </ModalDialog>
    </div>
  );
}
