import { useState } from 'react';
import { Percent, Plus, Power } from 'lucide-react';
import { usePlatform } from '../services/platformStore';
import { formatINR } from '../lib/formatters';
import { PageHeader } from '../components/ui/PageStates';
import { StatusBadge } from '../components/ui/StatusBadge';
import { ModalDialog } from '../components/ui/ModalDialog';
import type { DiscountCoupon } from '../types/domain';

export function DiscountsPage() {
  const { coupons, addCoupon, toggleCoupon } = usePlatform();
  const [modalOpen, setModalOpen] = useState(false);

  const [code, setCode] = useState('');
  const [title, setTitle] = useState('');
  const [type, setType] = useState<DiscountCoupon['type']>('PERCENTAGE');
  const [value, setValue] = useState('10');
  const [scope, setScope] = useState<DiscountCoupon['scope']>('GLOBAL');
  const [minOrderAmount, setMinOrderAmount] = useState('5000');
  const [usageLimit, setUsageLimit] = useState('100');
  const [expiresAt, setExpiresAt] = useState('2027-03-31');

  const handleCreate = (e: React.FormEvent) => {
    e.preventDefault();
    if (!code.trim() || !title.trim()) return;
    addCoupon({
      code: code.trim().toUpperCase(),
      title: title.trim(),
      type,
      value: Number(value) || 0,
      scope,
      minOrderAmount: Number(minOrderAmount) || 0,
      usageLimit: Number(usageLimit) || 50,
      startsAt: new Date().toISOString().slice(0, 10),
      expiresAt,
      active: true,
    });
    setCode('');
    setTitle('');
    setModalOpen(false);
  };

  return (
    <div className="space-y-5">
      <PageHeader
        title="Discounts, Coupons & Promotions"
        subtitle="Configure percentage, fixed, BOGO, store/category/customer promotions & atomic usage caps"
        actions={
          <button
            type="button"
            onClick={() => setModalOpen(true)}
            className="inline-flex items-center gap-2 rounded-xl bg-gradient-to-r from-[#7c3aed] to-[#6366f1] px-4 py-2 text-xs font-semibold text-white"
          >
            <Plus className="h-4 w-4" aria-hidden="true" />
            <span>Create Promotion</span>
          </button>
        }
      />

      <section aria-label="Active Promotions" className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
        {coupons.map((cpn) => {
          const pct = Math.min(100, Math.round((cpn.usageCount / cpn.usageLimit) * 100));
          return (
            <article key={cpn.id} className="surface-card p-5 flex flex-col justify-between gap-4">
              <div className="flex items-start justify-between gap-2">
                <div className="flex items-center gap-2.5">
                  <div className="h-10 w-10 rounded-xl bg-[#7c3aed]/20 flex items-center justify-center text-[#a78bfa]">
                    <Percent className="h-5 w-5" aria-hidden="true" />
                  </div>
                  <div>
                    <p className="font-mono text-sm font-bold text-white">{cpn.code}</p>
                    <p className="text-xs text-[var(--text-secondary)]">{cpn.title}</p>
                  </div>
                </div>
                <StatusBadge status={cpn.active ? 'ACTIVE' : 'CLOSED'} />
              </div>

              <div className="grid grid-cols-2 gap-2 text-xs rounded-xl bg-[var(--bg-canvas)]/70 p-3">
                <div>
                  <p className="text-[var(--text-muted)]">Benefit</p>
                  <p className="font-semibold text-emerald-400">
                    {cpn.type === 'PERCENTAGE'
                      ? `${cpn.value}% OFF`
                      : cpn.type === 'BOGO'
                      ? 'Buy 1 Get 1'
                      : `${formatINR(cpn.value)} OFF`}
                  </p>
                </div>
                <div>
                  <p className="text-[var(--text-muted)]">Min Order / Scope</p>
                  <p className="font-semibold text-white">
                    {formatINR(cpn.minOrderAmount)} • {cpn.scope}
                  </p>
                </div>
              </div>

              <div className="space-y-1.5 text-xs">
                <div className="flex justify-between text-[var(--text-secondary)]">
                  <span>Redemptions</span>
                  <span className="tabular-nums font-medium text-white">
                    {cpn.usageCount} / {cpn.usageLimit} ({pct}%)
                  </span>
                </div>
                <div className="h-1.5 rounded-full bg-[#1e2336] overflow-hidden">
                  <div className="h-full rounded-full bg-[#7c3aed]" style={{ width: `${pct}%` }} />
                </div>
              </div>

              <div className="flex items-center justify-between pt-2 border-t border-[var(--border-subtle)] text-xs">
                <span className="text-[var(--text-muted)]">Valid until {cpn.expiresAt}</span>
                <button
                  type="button"
                  onClick={() => toggleCoupon(cpn.id)}
                  className="inline-flex items-center gap-1 rounded-lg border border-[var(--border-subtle)] px-2.5 py-1 hover:border-[var(--accent-light)]"
                >
                  <Power className="h-3 w-3" aria-hidden="true" />
                  <span>{cpn.active ? 'Disable' : 'Activate'}</span>
                </button>
              </div>
            </article>
          );
        })}
      </section>

      <ModalDialog
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title="Create Coupon / Promotion"
        footer={
          <>
            <button type="button" onClick={() => setModalOpen(false)} className="rounded-lg border border-[var(--border-subtle)] px-4 py-2 text-xs">Cancel</button>
            <button type="submit" form="cpn-form" className="rounded-lg bg-[var(--accent-primary)] px-4 py-2 text-xs font-semibold text-white">Publish Coupon</button>
          </>
        }
      >
        <form id="cpn-form" onSubmit={handleCreate} className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
          <div>
            <label htmlFor="cpn-code" className="block text-xs text-[var(--text-secondary)] mb-1">Coupon Code *</label>
            <input id="cpn-code" required value={code} onChange={(e) => setCode(e.target.value)} placeholder="FESTIVE15" className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm font-mono uppercase text-white" />
          </div>
          <div>
            <label htmlFor="cpn-type" className="block text-xs text-[var(--text-secondary)] mb-1">Discount Type</label>
            <select id="cpn-type" value={type} onChange={(e) => setType(e.target.value as DiscountCoupon['type'])} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white">
              <option value="PERCENTAGE">Percentage (%)</option>
              <option value="FIXED">Fixed Amount (₹)</option>
              <option value="BOGO">Buy One Get One (BOGO)</option>
            </select>
          </div>
          <div className="sm:col-span-2">
            <label htmlFor="cpn-title" className="block text-xs text-[var(--text-secondary)] mb-1">Campaign Title *</label>
            <input id="cpn-title" required value={title} onChange={(e) => setTitle(e.target.value)} placeholder="Year-End Hardware Festival Offer" className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
          <div>
            <label htmlFor="cpn-val" className="block text-xs text-[var(--text-secondary)] mb-1">Discount Value</label>
            <input id="cpn-val" type="number" min="1" value={value} onChange={(e) => setValue(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
          <div>
            <label htmlFor="cpn-scope" className="block text-xs text-[var(--text-secondary)] mb-1">Scope</label>
            <select id="cpn-scope" value={scope} onChange={(e) => setScope(e.target.value as DiscountCoupon['scope'])} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white">
              <option value="GLOBAL">Global</option>
              <option value="STORE">Store-Specific</option>
              <option value="CATEGORY">Category-Specific</option>
              <option value="PRODUCT">Product-Specific</option>
            </select>
          </div>
          <div>
            <label htmlFor="cpn-min" className="block text-xs text-[var(--text-secondary)] mb-1">Min Order Amount (₹)</label>
            <input id="cpn-min" type="number" min="0" value={minOrderAmount} onChange={(e) => setMinOrderAmount(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
          <div>
            <label htmlFor="cpn-limit" className="block text-xs text-[var(--text-secondary)] mb-1">Max Usage Limit</label>
            <input id="cpn-limit" type="number" min="1" value={usageLimit} onChange={(e) => setUsageLimit(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
          <div className="sm:col-span-2">
            <label htmlFor="cpn-exp" className="block text-xs text-[var(--text-secondary)] mb-1">Expiry Date</label>
            <input id="cpn-exp" type="date" value={expiresAt} onChange={(e) => setExpiresAt(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
          </div>
        </form>
      </ModalDialog>
    </div>
  );
}
