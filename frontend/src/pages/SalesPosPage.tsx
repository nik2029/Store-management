import { useMemo, useState } from 'react';
import { Calculator, CreditCard, Minus, Plus, Search, ShoppingBag, Trash2 } from 'lucide-react';
import { usePlatform } from '../services/platformStore';
import { formatINR } from '../lib/formatters';
import { PageHeader } from '../components/ui/PageStates';
import { StatusBadge } from '../components/ui/StatusBadge';
import { ModalDialog } from '../components/ui/ModalDialog';
import type { OrderRecord, PosShift } from '../types/domain';

export function SalesPosPage() {
  const {
    products,
    stores,
    customers,
    coupons,
    posShifts,
    createOrder,
    openPosShift,
    closePosShift,
  } = usePlatform();

  const [storeId, setStoreId] = useState(stores[0]?.id ?? 'st-mum');
  const [customerId, setCustomerId] = useState(customers[0]?.id ?? 'cus-1');
  const [skuSearch, setSkuSearch] = useState('');
  const [cart, setCart] = useState<Array<{ sku: string; qty: number }>>([
    { sku: 'CEM-BAG-50', qty: 10 },
  ]);
  const [couponCode, setCouponCode] = useState('');
  const [paymentMethod, setPaymentMethod] = useState<OrderRecord['paymentMethod']>('UPI');
  const [closeShiftTarget, setCloseShiftTarget] = useState<PosShift | null>(null);
  const [countedCash, setCountedCash] = useState('');
  const [openShiftModal, setOpenShiftModal] = useState(false);
  const [openingCash, setOpeningCash] = useState('15000');

  const activeStore = stores.find((s) => s.id === storeId) ?? stores[0];
  const activeCustomer = customers.find((c) => c.id === customerId) ?? customers[0];

  const matchingProducts = useMemo(() => {
    const q = skuSearch.trim().toLowerCase();
    return products.filter(
      (p) =>
        p.status === 'ACTIVE' &&
        (!q || `${p.name} ${p.sku} ${p.barcode}`.toLowerCase().includes(q))
    );
  }, [products, skuSearch]);

  const addToCart = (sku: string) => {
    setCart((prev) => {
      const idx = prev.findIndex((i) => i.sku === sku);
      if (idx >= 0) {
        return prev.map((item, i) => (i === idx ? { ...item, qty: item.qty + 1 } : item));
      }
      return [...prev, { sku, qty: 1 }];
    });
  };

  const updateQty = (sku: string, delta: number) => {
    setCart((prev) =>
      prev
        .map((i) => (i.sku === sku ? { ...i, qty: i.qty + delta } : i))
        .filter((i) => i.qty > 0)
    );
  };

  const billing = useMemo(() => {
    const lines = cart
      .map((line) => {
        const prod = products.find((p) => p.sku === line.sku);
        return prod ? { ...line, prod } : null;
      })
      .filter(Boolean) as Array<{ sku: string; qty: number; prod: (typeof products)[number] }>;

    const subtotal = lines.reduce((sum, l) => sum + l.qty * l.prod.retailPrice, 0);
    const matchedCoupon = coupons.find(
      (c) => c.code.toUpperCase() === couponCode.trim().toUpperCase() && c.active
    );
    let discount = 0;
    if (matchedCoupon && subtotal >= matchedCoupon.minOrderAmount) {
      discount =
        matchedCoupon.type === 'PERCENTAGE'
          ? Math.round((subtotal * matchedCoupon.value) / 100)
          : Math.min(subtotal, matchedCoupon.value);
    }
    const taxable = Math.max(0, subtotal - discount);
    const taxTotal = lines.reduce((sum, l) => {
      const share = subtotal > 0 ? (l.qty * l.prod.retailPrice) / subtotal : 0;
      return sum + taxable * share * (l.prod.gstRate / 100);
    }, 0);
    const intraState = activeStore?.stateCode === activeCustomer?.stateCode;
    return {
      lines,
      subtotal,
      discount,
      intraState,
      cgst: intraState ? taxTotal / 2 : 0,
      sgst: intraState ? taxTotal / 2 : 0,
      igst: intraState ? 0 : taxTotal,
      grandTotal: taxable + taxTotal,
    };
  }, [activeCustomer?.stateCode, activeStore?.stateCode, cart, couponCode, coupons, products]);

  const handleCheckout = () => {
    const created = createOrder({
      storeId,
      customerId,
      channel: 'POS',
      paymentMethod,
      couponCode: couponCode.trim() || undefined,
      items: cart,
    });
    if (created) {
      setCart([]);
      setCouponCode('');
    }
  };

  return (
    <div className="space-y-5">
      <PageHeader
        title="POS Billing & Cash Register"
        subtitle="Fast retail/B2B billing with live CGST/SGST vs IGST calculation, coupon validation & cash shift reconciliation"
        actions={
          <button
            type="button"
            onClick={() => setOpenShiftModal(true)}
            className="inline-flex items-center gap-2 rounded-xl border border-[var(--border-subtle)] bg-[var(--bg-surface)] px-3.5 py-2 text-xs font-medium text-white hover:border-[var(--accent-light)]"
          >
            <Calculator className="h-4 w-4 text-[var(--accent-light)]" aria-hidden="true" />
            <span>Open Register Shift</span>
          </button>
        }
      />

      <div className="grid grid-cols-1 xl:grid-cols-12 gap-5">
        {/* Left: Product Picker */}
        <section aria-label="POS Product Catalog" className="xl:col-span-7 space-y-4">
          <div className="surface-card p-4 flex flex-wrap gap-3">
            <div className="flex-1 min-w-[200px]">
              <label htmlFor="pos-sku-search" className="visually-hidden">Scan barcode or search SKU</label>
              <div className="relative">
                <Search className="h-4 w-4 text-[var(--text-muted)] absolute left-3 top-1/2 -translate-y-1/2" aria-hidden="true" />
                <input
                  id="pos-sku-search"
                  type="search"
                  value={skuSearch}
                  onChange={(e) => setSkuSearch(e.target.value)}
                  placeholder="Scan barcode or search product name / SKU..."
                  className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] pl-9 pr-3 py-2 text-sm text-white"
                />
              </div>
            </div>
            <div>
              <label htmlFor="pos-store-sel" className="visually-hidden">POS Store</label>
              <select
                id="pos-store-sel"
                value={storeId}
                onChange={(e) => setStoreId(e.target.value)}
                className="rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-xs text-white"
              >
                {stores.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.city} ({s.stateCode})
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3">
            {matchingProducts.map((p) => (
              <button
                key={p.id}
                type="button"
                onClick={() => addToCart(p.sku)}
                className="surface-card p-3.5 text-start hover:border-[#7c3aed] transition-colors flex flex-col justify-between gap-2"
              >
                <div>
                  <p className="text-[11px] font-mono text-[var(--accent-light)]">{p.sku}</p>
                  <p className="text-sm font-semibold text-white mt-0.5">{p.name}</p>
                </div>
                <div className="flex items-center justify-between text-xs pt-2 border-t border-[var(--border-subtle)] tabular-nums">
                  <span className="font-bold text-emerald-400">{formatINR(p.retailPrice)}</span>
                  <span className="text-[var(--text-muted)]">GST {p.gstRate}%</span>
                </div>
              </button>
            ))}
          </div>

          {/* Cash Register Shifts */}
          <div className="surface-card p-4 space-y-3">
            <h2 className="text-sm font-semibold text-white">Cash Register Shifts &amp; Reconciliation</h2>
            <div className="space-y-2">
              {posShifts.map((sh) => {
                const expectedCash = sh.openingCash + sh.cashSales;
                const discrepancy = sh.countedCash !== null ? sh.countedCash - expectedCash : null;
                return (
                  <div
                    key={sh.id}
                    className="rounded-xl bg-[var(--bg-canvas)]/70 border border-[var(--border-subtle)] p-3 flex flex-wrap items-center justify-between gap-3 text-xs"
                  >
                    <div>
                      <p className="font-semibold text-white">
                        {sh.registerCode} — {sh.cashierName}
                      </p>
                      <p className="text-[var(--text-muted)] tabular-nums">
                        Open: {formatINR(sh.openingCash)} • Cash Sales: {formatINR(sh.cashSales)} • UPI/Card: {formatINR(sh.upiCardSales)}
                      </p>
                      {discrepancy !== null && (
                        <p className="text-[11px] text-emerald-400 tabular-nums">
                          Reconciled Cash: {formatINR(sh.countedCash!)} (Variance: {formatINR(discrepancy)})
                        </p>
                      )}
                    </div>
                    <div className="flex items-center gap-2">
                      <StatusBadge status={sh.status} />
                      {sh.status === 'OPEN' && (
                        <button
                          type="button"
                          onClick={() => {
                            setCloseShiftTarget(sh);
                            setCountedCash(String(expectedCash));
                          }}
                          className="rounded-lg border border-[var(--border-strong)] px-2.5 py-1 text-xs font-medium hover:border-[#7c3aed]"
                        >
                          Close &amp; Reconcile
                        </button>
                      )}
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        </section>

        {/* Right: POS Cart & GST Checkout */}
        <section aria-label="POS Checkout Bill" className="xl:col-span-5">
          <div className="surface-card p-5 space-y-4 sticky top-20">
            <div className="flex items-center justify-between border-b border-[var(--border-subtle)] pb-3">
              <div className="flex items-center gap-2">
                <ShoppingBag className="h-4 w-4 text-[var(--accent-light)]" aria-hidden="true" />
                <h2 className="text-base font-semibold text-white">Current POS Bill</h2>
              </div>
              <span className="text-xs text-[var(--text-muted)]">
                {billing.intraState ? 'Intra-State (CGST+SGST)' : 'Inter-State (IGST)'}
              </span>
            </div>

            <div>
              <label htmlFor="pos-customer" className="block text-xs text-[var(--text-secondary)] mb-1">
                Customer
              </label>
              <select
                id="pos-customer"
                value={customerId}
                onChange={(e) => setCustomerId(e.target.value)}
                className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-xs text-white"
              >
                {customers.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.fullName} (State {c.stateCode} • {c.membershipTier})
                  </option>
                ))}
              </select>
            </div>

            <div className="space-y-2 max-h-60 overflow-y-auto">
              {billing.lines.length === 0 ? (
                <p className="text-xs text-[var(--text-muted)] py-6 text-center">
                  Tap any product card to add items to the bill.
                </p>
              ) : (
                billing.lines.map((line) => (
                  <div
                    key={line.sku}
                    className="flex items-center justify-between gap-2 rounded-xl bg-[var(--bg-canvas)]/70 border border-[var(--border-subtle)] px-3 py-2 text-xs"
                  >
                    <div className="min-w-0">
                      <p className="font-semibold text-white truncate">{line.prod.name}</p>
                      <p className="text-[var(--text-muted)] tabular-nums">
                        {formatINR(line.prod.retailPrice)} × {line.qty}
                      </p>
                    </div>
                    <div className="flex items-center gap-1.5 shrink-0">
                      <button
                        type="button"
                        aria-label={`Decrease ${line.prod.name}`}
                        onClick={() => updateQty(line.sku, -1)}
                        className="h-6 w-6 rounded border border-[var(--border-subtle)] flex items-center justify-center"
                      >
                        <Minus className="h-3 w-3" aria-hidden="true" />
                      </button>
                      <span className="w-7 text-center font-semibold tabular-nums">{line.qty}</span>
                      <button
                        type="button"
                        aria-label={`Increase ${line.prod.name}`}
                        onClick={() => updateQty(line.sku, 1)}
                        className="h-6 w-6 rounded border border-[var(--border-subtle)] flex items-center justify-center"
                      >
                        <Plus className="h-3 w-3" aria-hidden="true" />
                      </button>
                      <button
                        type="button"
                        aria-label={`Remove ${line.prod.name}`}
                        onClick={() => updateQty(line.sku, -line.qty)}
                        className="h-6 w-6 rounded text-rose-400 flex items-center justify-center"
                      >
                        <Trash2 className="h-3.5 w-3.5" aria-hidden="true" />
                      </button>
                    </div>
                  </div>
                ))
              )}
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label htmlFor="pos-coupon" className="block text-xs text-[var(--text-secondary)] mb-1">
                  Coupon Code
                </label>
                <input
                  id="pos-coupon"
                  value={couponCode}
                  onChange={(e) => setCouponCode(e.target.value)}
                  placeholder="BULK5 / WELCOME1000"
                  className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-xs font-mono text-white"
                />
              </div>
              <div>
                <label htmlFor="pos-method" className="block text-xs text-[var(--text-secondary)] mb-1">
                  Payment Method
                </label>
                <select
                  id="pos-method"
                  value={paymentMethod}
                  onChange={(e) => setPaymentMethod(e.target.value as OrderRecord['paymentMethod'])}
                  className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-xs text-white"
                >
                  <option value="UPI">UPI (Razorpay)</option>
                  <option value="CARD">Card (POS / Stripe)</option>
                  <option value="CASH">Cash Register</option>
                  <option value="NETBANKING">NetBanking</option>
                </select>
              </div>
            </div>

            <div className="space-y-1.5 pt-3 border-t border-[var(--border-subtle)] text-xs tabular-nums">
              <div className="flex justify-between text-[var(--text-secondary)]">
                <span>Subtotal</span>
                <span>{formatINR(billing.subtotal)}</span>
              </div>
              {billing.discount > 0 && (
                <div className="flex justify-between text-emerald-400">
                  <span>Discount Applied</span>
                  <span>-{formatINR(billing.discount)}</span>
                </div>
              )}
              {billing.intraState ? (
                <>
                  <div className="flex justify-between text-[var(--text-secondary)]">
                    <span>CGST</span>
                    <span>{formatINR(billing.cgst)}</span>
                  </div>
                  <div className="flex justify-between text-[var(--text-secondary)]">
                    <span>SGST</span>
                    <span>{formatINR(billing.sgst)}</span>
                  </div>
                </>
              ) : (
                <div className="flex justify-between text-[var(--text-secondary)]">
                  <span>IGST</span>
                  <span>{formatINR(billing.igst)}</span>
                </div>
              )}
              <div className="flex justify-between text-base font-bold text-white pt-2 border-t border-[var(--border-subtle)]">
                <span>Grand Total</span>
                <span>{formatINR(billing.grandTotal)}</span>
              </div>
            </div>

            <button
              type="button"
              disabled={billing.lines.length === 0}
              onClick={handleCheckout}
              className="w-full inline-flex items-center justify-center gap-2 rounded-xl bg-gradient-to-r from-[#7c3aed] to-[#6366f1] py-3 text-sm font-semibold text-white disabled:opacity-40 shadow-[0_4px_20px_var(--accent-glow)]"
            >
              <CreditCard className="h-4 w-4" aria-hidden="true" />
              <span>Settle {formatINR(billing.grandTotal)} &amp; Issue GST Invoice</span>
            </button>
          </div>
        </section>
      </div>

      {/* Open Shift Modal */}
      <ModalDialog
        open={openShiftModal}
        onClose={() => setOpenShiftModal(false)}
        title="Open POS Cash Register Shift"
        footer={
          <>
            <button type="button" onClick={() => setOpenShiftModal(false)} className="rounded-lg border border-[var(--border-subtle)] px-4 py-2 text-xs">Cancel</button>
            <button
              type="button"
              onClick={() => {
                openPosShift(storeId, 'POS-REG-02', 'Admin User', Number(openingCash) || 0);
                setOpenShiftModal(false);
              }}
              className="rounded-lg bg-[var(--accent-primary)] px-4 py-2 text-xs font-semibold text-white"
            >
              Open Shift
            </button>
          </>
        }
      >
        <div>
          <label htmlFor="open-cash-amt" className="block text-xs text-[var(--text-secondary)] mb-1">Opening Drawer Cash Float (₹)</label>
          <input id="open-cash-amt" type="number" min="0" value={openingCash} onChange={(e) => setOpeningCash(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
        </div>
      </ModalDialog>

      {/* Close Shift Modal */}
      <ModalDialog
        open={Boolean(closeShiftTarget)}
        onClose={() => setCloseShiftTarget(null)}
        title="Close & Reconcile Register Shift"
        subtitle={closeShiftTarget ? `${closeShiftTarget.registerCode} • Expected Cash: ${formatINR(closeShiftTarget.openingCash + closeShiftTarget.cashSales)}` : ''}
        footer={
          <>
            <button type="button" onClick={() => setCloseShiftTarget(null)} className="rounded-lg border border-[var(--border-subtle)] px-4 py-2 text-xs">Cancel</button>
            <button
              type="button"
              onClick={() => {
                if (closeShiftTarget) {
                  closePosShift(closeShiftTarget.id, Number(countedCash) || 0);
                  setCloseShiftTarget(null);
                }
              }}
              className="rounded-lg bg-emerald-600 px-4 py-2 text-xs font-semibold text-white"
            >
              Confirm Reconciliation
            </button>
          </>
        }
      >
        <div>
          <label htmlFor="counted-cash" className="block text-xs text-[var(--text-secondary)] mb-1">Physical Counted Cash in Drawer (₹)</label>
          <input id="counted-cash" type="number" min="0" value={countedCash} onChange={(e) => setCountedCash(e.target.value)} className="w-full rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-3 py-2 text-sm text-white" />
        </div>
      </ModalDialog>
    </div>
  );
}
