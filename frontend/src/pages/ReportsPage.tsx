import { useState } from 'react';
import { Download, Printer } from 'lucide-react';
import { usePlatform } from '../services/platformStore';
import { downloadCsv, formatINR, formatINRCompact } from '../lib/formatters';
import { PageHeader } from '../components/ui/PageStates';
import { DonutChart, GradientAreaChart } from '../components/ui/Charts';

type ReportCategory =
  | 'sales'
  | 'products'
  | 'inventory'
  | 'purchases'
  | 'suppliers'
  | 'payments'
  | 'gst'
  | 'pnl'
  | 'stores';

const REPORT_TABS: Array<{ id: ReportCategory; label: string }> = [
  { id: 'sales', label: 'Daily / Monthly Sales' },
  { id: 'products', label: 'Product Performance' },
  { id: 'inventory', label: 'Inventory Valuation' },
  { id: 'purchases', label: 'Purchase Reports' },
  { id: 'suppliers', label: 'Supplier SLA' },
  { id: 'payments', label: 'Payments' },
  { id: 'gst', label: 'GST Tax (GSTR-1)' },
  { id: 'pnl', label: 'Profit & Loss' },
  { id: 'stores', label: 'Store Comparison' },
];

export function ReportsPage() {
  const { stores, products, orders, purchaseOrders, suppliers, payments, invoices } = usePlatform();
  const [activeTab, setActiveTab] = useState<ReportCategory>('sales');

  const totalSales = stores.reduce((s, st) => s + st.monthlyRevenue, 0);
  const totalTax = invoices.reduce((s, i) => s + i.cgst + i.sgst + i.igst, 0);
  const estimatedCogs = Math.round(totalSales * 0.72);
  const grossProfit = totalSales - estimatedCogs;

  const handleExportExcelCsv = () => {
    if (activeTab === 'stores' || activeTab === 'sales' || activeTab === 'pnl') {
      downloadCsv(
        `storesphere-${activeTab}-report.csv`,
        ['Store Code', 'Store Name', 'City', 'Monthly Revenue', 'Stock Units', 'Estimated Profit'],
        stores.map((s) => [
          s.code,
          s.name,
          s.city,
          s.monthlyRevenue,
          s.stockUnits,
          Math.round(s.monthlyRevenue * 0.28),
        ])
      );
      return;
    }
    if (activeTab === 'products' || activeTab === 'inventory') {
      downloadCsv(
        `storesphere-${activeTab}-report.csv`,
        ['SKU', 'Product', 'Category', 'Cost', 'Retail', 'Total Stock', 'Units Sold'],
        products.map((p) => [
          p.sku,
          p.name,
          p.categoryName,
          p.costPrice,
          p.retailPrice,
          p.totalStock,
          p.monthlyUnitsSold,
        ])
      );
      return;
    }
    downloadCsv(
      `storesphere-${activeTab}-report.csv`,
      ['Reference', 'Party', 'Amount', 'Status'],
      orders.map((o) => [o.orderNumber, o.customerName, o.grandTotal, o.status])
    );
  };

  return (
    <div className="space-y-5">
      <PageHeader
        title="Reporting & Executive Analytics"
        subtitle="Read-replica analytical reports across sales, inventory valuation, GST taxes, P&L & multi-store benchmarks"
        actions={
          <>
            <button
              type="button"
              onClick={handleExportExcelCsv}
              className="inline-flex items-center gap-1.5 rounded-xl border border-[var(--border-subtle)] bg-[var(--bg-surface)] px-3.5 py-2 text-xs font-medium text-white hover:border-[var(--accent-light)]"
            >
              <Download className="h-4 w-4 text-[var(--accent-light)]" aria-hidden="true" />
              <span>Export Excel / CSV</span>
            </button>
            <button
              type="button"
              onClick={() => window.print()}
              className="inline-flex items-center gap-1.5 rounded-xl bg-gradient-to-r from-[#7c3aed] to-[#6366f1] px-4 py-2 text-xs font-semibold text-white"
            >
              <Printer className="h-4 w-4" aria-hidden="true" />
              <span>Export PDF</span>
            </button>
          </>
        }
      />

      <div className="flex flex-wrap gap-1.5 rounded-xl border border-[var(--border-subtle)] bg-[var(--bg-surface)] p-1.5 text-xs">
        {REPORT_TABS.map((t) => (
          <button
            key={t.id}
            type="button"
            onClick={() => setActiveTab(t.id)}
            className={`px-3 py-1.5 rounded-lg font-medium transition-colors ${
              activeTab === t.id ? 'bg-[#7c3aed] text-white' : 'text-[var(--text-secondary)] hover:text-white'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {/* Top Financial Summary */}
      <section aria-label="Report Metrics" className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <article className="surface-card p-4">
          <p className="text-xs text-[var(--text-secondary)]">Monthly Gross Sales</p>
          <p className="text-2xl font-bold text-white tabular-nums mt-1">{formatINRCompact(totalSales)}</p>
        </article>
        <article className="surface-card p-4">
          <p className="text-xs text-[var(--text-secondary)]">Estimated COGS</p>
          <p className="text-2xl font-bold text-white tabular-nums mt-1">{formatINRCompact(estimatedCogs)}</p>
        </article>
        <article className="surface-card p-4">
          <p className="text-xs text-[var(--text-secondary)]">Gross Margin (28%)</p>
          <p className="text-2xl font-bold text-emerald-400 tabular-nums mt-1">{formatINRCompact(grossProfit)}</p>
        </article>
        <article className="surface-card p-4">
          <p className="text-xs text-[var(--text-secondary)]">Sampled Invoice GST</p>
          <p className="text-2xl font-bold text-white tabular-nums mt-1">{formatINR(totalTax)}</p>
        </article>
      </section>

      <div className="grid grid-cols-1 xl:grid-cols-12 gap-4">
        <article className="surface-card xl:col-span-8 p-5 space-y-3">
          <h2 className="text-base font-semibold text-white">
            {REPORT_TABS.find((t) => t.id === activeTab)?.label} Trend
          </h2>
          <GradientAreaChart
            points={stores.map((s) => ({
              label: s.city,
              value: activeTab === 'inventory' ? s.stockUnits : s.monthlyRevenue,
            }))}
            valueFormatter={(v) =>
              activeTab === 'inventory' ? `${v.toLocaleString('en-IN')} units` : formatINRCompact(v)
            }
          />
        </article>

        <article className="surface-card xl:col-span-4 p-5 space-y-4">
          <h2 className="text-base font-semibold text-white">Store Contribution Share</h2>
          <div className="flex flex-col items-center gap-4">
            <DonutChart
              centerValue={String(stores.length)}
              centerLabel="Stores"
              segments={[
                { label: stores[0]?.city ?? 'Mumbai', value: stores[0]?.monthlyRevenue ?? 1, pct: 34, color: '#7c3aed' },
                { label: stores[1]?.city ?? 'Delhi', value: stores[1]?.monthlyRevenue ?? 1, pct: 25, color: '#6366f1' },
                { label: stores[2]?.city ?? 'Bangalore', value: stores[2]?.monthlyRevenue ?? 1, pct: 21, color: '#10b981' },
                { label: 'Others', value: (stores[3]?.monthlyRevenue ?? 0) + (stores[4]?.monthlyRevenue ?? 0), pct: 20, color: '#f59e0b' },
              ]}
            />
            <div className="w-full space-y-1.5 text-xs">
              {stores.map((st) => (
                <div key={st.id} className="flex justify-between">
                  <span className="text-[var(--text-secondary)]">{st.name}</span>
                  <span className="font-semibold text-white tabular-nums">{formatINRCompact(st.monthlyRevenue)}</span>
                </div>
              ))}
            </div>
          </div>
        </article>
      </div>

      <article className="surface-card p-5 space-y-3 text-xs">
        <h2 className="text-sm font-semibold text-white">Detailed Report Snapshot ({activeTab.toUpperCase()})</h2>
        <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
          <div className="rounded-xl bg-[var(--bg-canvas)]/70 p-3.5">
            <p className="text-[var(--text-muted)]">Active POs Tracked</p>
            <p className="text-lg font-bold text-white mt-0.5">{purchaseOrders.length}</p>
          </div>
          <div className="rounded-xl bg-[var(--bg-canvas)]/70 p-3.5">
            <p className="text-[var(--text-muted)]">Approved Suppliers</p>
            <p className="text-lg font-bold text-white mt-0.5">{suppliers.length}</p>
          </div>
          <div className="rounded-xl bg-[var(--bg-canvas)]/70 p-3.5">
            <p className="text-[var(--text-muted)]">Verified Payments</p>
            <p className="text-lg font-bold text-white mt-0.5">{payments.length}</p>
          </div>
        </div>
      </article>
    </div>
  );
}
