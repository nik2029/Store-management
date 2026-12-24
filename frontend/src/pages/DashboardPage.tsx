import { useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  AlertTriangle,
  ArrowLeftRight,
  ArrowRight,
  Bot,
  Boxes,
  ChevronRight,
  ClipboardList,
  CreditCard,
  FileBarChart,
  Layers,
  Package,
  Plus,
  ShoppingCart,
  TrendingDown,
  TrendingUp,
  Warehouse,
  XOctagon,
} from 'lucide-react';
import { useAppSelector } from '../app/hooks';
import { usePlatform } from '../services/platformStore';
import { formatINRCompact } from '../lib/formatters';
import {
  DonutChart,
  GradientAreaChart,
  LocationWorldMap,
  SparklineChart,
} from '../components/ui/Charts';

const WEEKLY_INVENTORY_SERIES = [
  { label: 'May 24', value: 36000 },
  { label: 'May 25', value: 34200 },
  { label: 'May 26', value: 58400 },
  { label: 'May 27', value: 68100 },
  { label: 'May 28', value: 59800 },
  { label: 'May 29', value: 93200 },
  { label: 'May 30', value: 85388 },
];

const MONTHLY_SALES_SERIES = [
  { label: 'W1', value: 4850000 },
  { label: 'W2', value: 5620000 },
  { label: 'W3', value: 6410000 },
  { label: 'W4', value: 7920000 },
];

export function DashboardPage() {
  const navigate = useNavigate();
  const activeStoreId = useAppSelector((s) => s.auth.activeStoreId);
  const {
    stores,
    products,
    inventory,
    purchaseOrders,
    orders,
    payments,
    categories,
    auditLogs,
  } = usePlatform();

  const [overviewMode, setOverviewMode] = useState<'inventory' | 'sales'>('inventory');
  const [poWindow, setPoWindow] = useState('This Month');
  const [summaryWindow, setSummaryWindow] = useState('This Month');

  // Scale dynamically when user filters by a specific store location
  const storeMultiplier = useMemo(() => {
    if (!activeStoreId) return 1;
    const found = stores.find((s) => s.id === activeStoreId);
    if (!found) return 1;
    const totalStock = stores.reduce((acc, s) => acc + s.stockUnits, 0) || 1;
    return Math.max(0.12, found.stockUnits / totalStock);
  }, [activeStoreId, stores]);

  const totalStockUnits = Math.round(98542 * storeMultiplier);
  const totalValueInr = Math.round(24800000 * storeMultiplier);
  const totalProductsCount = products.length > 8 ? 1246 + (products.length - 8) : 1246;
  const lowStockItems = useMemo(
    () => inventory.filter((item) => item.onHand <= item.minThreshold),
    [inventory]
  );
  const lowStockDisplayCount = Math.max(lowStockItems.length, Math.round(48 * storeMultiplier));
  const pendingPoCount = Math.max(
    purchaseOrders.filter((p) => p.status === 'PENDING' || p.status === 'CONFIRMED').length,
    Math.round(28 * storeMultiplier)
  );
  const stockoutCount = Math.round(12 * storeMultiplier);

  const pendingPaymentsTotal = useMemo(
    () =>
      payments
        .filter((p) => p.status === 'PENDING')
        .reduce((sum, p) => sum + p.amount, 0),
    [payments]
  );

  const topMovingProducts = useMemo(
    () => [...products].sort((a, b) => b.monthlyUnitsSold - a.monthlyUnitsSold).slice(0, 5),
    [products]
  );

  const totalLocationStock = useMemo(
    () => stores.reduce((sum, st) => sum + st.stockUnits, 0) || 1,
    [stores]
  );

  const poSegments = useMemo(() => {
    // Baseline distribution matching the 28 POs summary while responding to live PO state
    const pending = 12 + Math.max(0, purchaseOrders.filter((p) => p.status === 'PENDING').length - 1);
    const confirmed = 9 + Math.max(0, purchaseOrders.filter((p) => p.status === 'CONFIRMED').length - 1);
    const partial = 5 + Math.max(0, purchaseOrders.filter((p) => p.status === 'PARTIALLY_RECEIVED').length - 1);
    const received = 2 + Math.max(0, purchaseOrders.filter((p) => p.status === 'RECEIVED').length - 1);
    const sum = pending + confirmed + partial + received;
    return [
      { label: 'Pending', value: pending, pct: Number(((pending / sum) * 100).toFixed(1)), color: '#6366f1' },
      { label: 'Confirmed', value: confirmed, pct: Number(((confirmed / sum) * 100).toFixed(1)), color: '#8b5cf6' },
      { label: 'Partially Received', value: partial, pct: Number(((partial / sum) * 100).toFixed(1)), color: '#f43f5e' },
      { label: 'Received', value: received, pct: Number(((received / sum) * 100).toFixed(1)), color: '#10b981' },
    ];
  }, [purchaseOrders]);

  const categorySegments = useMemo(
    () =>
      categories
        .filter((c) => c.stockSharePct > 0)
        .map((c) => ({
          label: c.name,
          value: c.stockSharePct,
          pct: c.stockSharePct,
          color: c.color,
        })),
    [categories]
  );

  const kpiCards = [
    {
      title: 'Total Inventory Value',
      value: formatINRCompact(totalValueInr),
      delta: '12.6% vs last month',
      positive: true,
      icon: Layers,
      spark: [18, 22, 20, 26, 25, 31, 36],
      subNote: `Sales Rev: ${formatINRCompact(24800000 * 0.91 * storeMultiplier)}`,
    },
    {
      title: 'Total Products',
      value: totalProductsCount.toLocaleString('en-IN'),
      delta: '8.4% vs last month',
      positive: true,
      icon: Package,
      spark: [12, 15, 14, 18, 20, 22, 25],
      subNote: `Orders: ${(1420 + orders.length).toLocaleString('en-IN')}`,
    },
    {
      title: 'Total Stock (Units)',
      value: totalStockUnits.toLocaleString('en-IN'),
      delta: '6.2% vs last month',
      positive: true,
      icon: Boxes,
      spark: [40, 42, 39, 44, 46, 48, 52],
      subNote: 'Across 5 regional hubs',
    },
    {
      title: 'Low Stock Items',
      value: String(lowStockDisplayCount),
      delta: '15.3% vs last month',
      positive: false,
      icon: AlertTriangle,
      spark: [34, 30, 32, 27, 25, 22, 20],
      subNote: 'Reorder alerts active',
    },
    {
      title: 'Pending POs',
      value: String(pendingPoCount),
      delta: '16.7% vs last month',
      positive: true,
      icon: ShoppingCart,
      spark: [14, 18, 16, 21, 23, 24, 28],
      subNote: `Pending Pay: ${formatINRCompact(pendingPaymentsTotal)}`,
    },
    {
      title: 'Stockout Items',
      value: String(stockoutCount),
      delta: '9.1% vs last month',
      positive: false,
      icon: XOctagon,
      spark: [20, 18, 19, 16, 15, 13, 12],
      subNote: 'Auto-replenish queued',
    },
  ];

  const recentFeed = useMemo(() => {
    const base = [
      { id: 'rf-1', title: 'PO #PO-1025 created for Mumbai Warehouse', time: '10 min ago', icon: ShoppingCart },
      { id: 'rf-2', title: 'Stock transfer from Delhi to Bangalore', time: '25 min ago', icon: ArrowLeftRight },
      { id: 'rf-3', title: 'Stainless Steel Bolt M8 stock updated', time: '1 hour ago', icon: Boxes },
      { id: 'rf-4', title: 'New product "Safety Gloves" added', time: '2 hours ago', icon: Plus },
    ];
    if (auditLogs.length > 3) {
      return [
        { id: auditLogs[0].id, title: `${auditLogs[0].action.replace(/_/g, ' ')}: ${auditLogs[0].entityId}`, time: 'Just now', icon: CreditCard },
        ...base.slice(0, 3),
      ];
    }
    return base;
  }, [auditLogs]);

  return (
    <div className="space-y-5">
      <h1 className="visually-hidden">StoreSphere Admin Dashboard Overview</h1>

      {/* Row 1: 6 KPI Sparkline Cards */}
      <section aria-label="Key Performance Indicators" className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-6 gap-4">
        {kpiCards.map((card) => {
          const Icon = card.icon;
          return (
            <article
              key={card.title}
              className="surface-card p-4 flex flex-col justify-between gap-2 hover:border-[var(--border-strong)] transition-colors"
            >
              <div className="flex items-center gap-2.5">
                <div className="h-8 w-8 rounded-lg bg-[#7c3aed]/15 border border-[#7c3aed]/30 flex items-center justify-center text-[#a78bfa] shrink-0">
                  <Icon className="h-4 w-4" aria-hidden="true" />
                </div>
                <p className="text-xs font-medium text-[var(--text-secondary)] truncate">
                  {card.title}
                </p>
              </div>

              <div className="pt-1">
                <p className="text-2xl font-bold text-white tabular-nums tracking-tight">
                  {card.value}
                </p>
                <p className="text-[11px] text-[var(--text-muted)] mt-0.5 truncate">
                  {card.subNote}
                </p>
              </div>

              <div className="flex items-end justify-between gap-2 pt-1">
                <span
                  className={`inline-flex items-center gap-1 text-[11px] font-medium whitespace-nowrap ${
                    card.positive ? 'text-emerald-400' : 'text-rose-400'
                  }`}
                >
                  {card.positive ? (
                    <TrendingUp className="h-3 w-3 shrink-0" aria-hidden="true" />
                  ) : (
                    <TrendingDown className="h-3 w-3 shrink-0" aria-hidden="true" />
                  )}
                  <span>{card.delta}</span>
                </span>
                <div className="w-20 shrink-0">
                  <SparklineChart
                    data={card.spark}
                    color={card.positive ? '#8b5cf6' : '#a855f7'}
                  />
                </div>
              </div>
            </article>
          );
        })}
      </section>

      {/* Row 2: Inventory / Sales Overview Area Chart + Stock by Location Map */}
      <section aria-label="Overview Charts" className="grid grid-cols-1 xl:grid-cols-12 gap-4">
        {/* Left: Inventory & Sales Overview */}
        <article className="surface-card xl:col-span-7 p-5 flex flex-col justify-between gap-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <h2 className="text-base font-semibold text-white">
              {overviewMode === 'inventory' ? 'Inventory Overview' : 'Sales & Revenue Overview'}
            </h2>
            <div className="flex items-center gap-2">
              <div className="inline-flex rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] p-0.5 text-xs">
                <button
                  type="button"
                  onClick={() => setOverviewMode('inventory')}
                  className={`px-2.5 py-1 rounded-md font-medium transition-colors ${
                    overviewMode === 'inventory'
                      ? 'bg-[#7c3aed] text-white'
                      : 'text-[var(--text-secondary)] hover:text-white'
                  }`}
                >
                  This Week (Stock)
                </button>
                <button
                  type="button"
                  onClick={() => setOverviewMode('sales')}
                  className={`px-2.5 py-1 rounded-md font-medium transition-colors ${
                    overviewMode === 'sales'
                      ? 'bg-[#7c3aed] text-white'
                      : 'text-[var(--text-secondary)] hover:text-white'
                  }`}
                >
                  Sales Revenue
                </button>
              </div>
            </div>
          </div>

          <GradientAreaChart
            points={
              overviewMode === 'inventory'
                ? WEEKLY_INVENTORY_SERIES
                : MONTHLY_SALES_SERIES
            }
            valueFormatter={
              overviewMode === 'inventory'
                ? (v) => `${v.toLocaleString('en-IN')} units`
                : (v) => formatINRCompact(v)
            }
          />

          <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 pt-2 border-t border-[var(--border-subtle)]">
            {overviewMode === 'inventory' ? (
              <>
                <div>
                  <p className="text-[11px] text-[var(--text-muted)] flex items-center gap-1.5">
                    <span className="h-2 w-2 rounded-full bg-[#8b5cf6]" aria-hidden="true" />
                    Opening Stock
                  </p>
                  <p className="text-lg font-bold text-white tabular-nums mt-0.5">80,621</p>
                </div>
                <div>
                  <p className="text-[11px] text-[var(--text-muted)] flex items-center gap-1.5">
                    <span className="h-2 w-2 rounded-full bg-emerald-400" aria-hidden="true" />
                    Stock In
                  </p>
                  <p className="text-lg font-bold text-white tabular-nums mt-0.5">31,250</p>
                </div>
                <div>
                  <p className="text-[11px] text-[var(--text-muted)] flex items-center gap-1.5">
                    <span className="h-2 w-2 rounded-full bg-rose-400" aria-hidden="true" />
                    Stock Out
                  </p>
                  <p className="text-lg font-bold text-white tabular-nums mt-0.5">26,483</p>
                </div>
                <div>
                  <p className="text-[11px] text-[var(--text-muted)] flex items-center gap-1.5">
                    <span className="h-2 w-2 rounded-full bg-[#6366f1]" aria-hidden="true" />
                    Closing Stock
                  </p>
                  <p className="text-lg font-bold text-white tabular-nums mt-0.5">85,388</p>
                </div>
              </>
            ) : (
              <>
                <div>
                  <p className="text-[11px] text-[var(--text-muted)]">Gross Sales</p>
                  <p className="text-lg font-bold text-white tabular-nums mt-0.5">₹ 2.48 Cr</p>
                </div>
                <div>
                  <p className="text-[11px] text-[var(--text-muted)]">Total Orders</p>
                  <p className="text-lg font-bold text-white tabular-nums mt-0.5">1,428</p>
                </div>
                <div>
                  <p className="text-[11px] text-[var(--text-muted)]">Captured Payments</p>
                  <p className="text-lg font-bold text-emerald-400 tabular-nums mt-0.5">₹ 2.39 Cr</p>
                </div>
                <div>
                  <p className="text-[11px] text-[var(--text-muted)]">Avg Order Value</p>
                  <p className="text-lg font-bold text-white tabular-nums mt-0.5">₹ 17,366</p>
                </div>
              </>
            )}
          </div>
        </article>

        {/* Right: Stock by Location */}
        <article className="surface-card xl:col-span-5 p-5 flex flex-col justify-between gap-4">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-semibold text-white">Stock by Location</h2>
            <span className="text-xs text-[var(--text-muted)]">Total Stock (Units)</span>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-12 gap-4 items-center">
            <div className="md:col-span-6">
              <LocationWorldMap
                pins={stores.map((s) => ({
                  name: s.name,
                  units: s.stockUnits,
                  x: s.mapCoords.x,
                  y: s.mapCoords.y,
                }))}
              />
            </div>

            <div className="md:col-span-6 space-y-3">
              {stores.slice(0, 5).map((st) => {
                const pct = ((st.stockUnits / totalLocationStock) * 100).toFixed(1);
                return (
                  <div key={st.id} className="space-y-1">
                    <div className="flex items-center justify-between text-xs">
                      <span className="font-medium text-[var(--text-primary)] truncate">
                        {st.city} Warehouse
                      </span>
                      <span className="tabular-nums text-[var(--text-secondary)] ms-2 shrink-0">
                        <strong className="text-white">{st.stockUnits.toLocaleString('en-IN')}</strong>{' '}
                        <span className="text-[var(--text-muted)]">{pct}%</span>
                      </span>
                    </div>
                    <div className="h-1.5 rounded-full bg-[#1e2336] overflow-hidden">
                      <div
                        className="h-full rounded-full bg-gradient-to-r from-[#7c3aed] to-[#a78bfa]"
                        style={{ width: `${Math.min(100, Number(pct) * 2.4)}%` }}
                      />
                    </div>
                  </div>
                );
              })}

              <button
                type="button"
                onClick={() => navigate('/stores')}
                className="w-full mt-2 rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-surface-elevated)] py-2 text-xs font-medium text-[var(--text-primary)] hover:border-[var(--accent-light)] transition-colors"
              >
                View All Locations
              </button>
            </div>
          </div>
        </article>
      </section>

      {/* Row 3: Low Stock Alert | Top Moving Products | Purchase Order Summary | Quick Actions */}
      <section aria-label="Operational Insights" className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-12 gap-4">
        {/* Low Stock Alert */}
        <article className="surface-card xl:col-span-3 p-4 flex flex-col justify-between gap-3">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-semibold text-white">Low Stock Alert</h2>
            <Link to="/inventory" className="text-xs font-medium text-[var(--accent-light)] hover:underline">
              View All
            </Link>
          </div>
          <ul className="space-y-2.5">
            {lowStockItems.slice(0, 4).map((item) => (
              <li
                key={item.id}
                className="flex items-center justify-between gap-2.5 rounded-xl bg-[var(--bg-canvas)]/70 border border-[var(--border-subtle)] px-3 py-2"
              >
                <div className="flex items-center gap-2.5 min-w-0">
                  <div className="h-9 w-9 rounded-lg bg-[#1d2236] border border-[var(--border-strong)] flex items-center justify-center text-[var(--accent-light)] shrink-0">
                    <Package className="h-4 w-4" aria-hidden="true" />
                  </div>
                  <div className="min-w-0">
                    <p className="text-xs font-semibold text-white truncate">{item.productName}</p>
                    <p className="text-[11px] text-[var(--text-muted)] truncate">{item.locationName}</p>
                  </div>
                </div>
                <div className="text-end shrink-0 tabular-nums">
                  <p className="text-xs font-semibold text-white">Current: {item.onHand}</p>
                  <p className="text-[11px] font-medium text-rose-400">Min: {item.minThreshold}</p>
                </div>
              </li>
            ))}
          </ul>
        </article>

        {/* Top Moving Products */}
        <article className="surface-card xl:col-span-3 p-4 flex flex-col justify-between gap-3">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-semibold text-white">Top Moving Products</h2>
            <Link to="/reports" className="text-xs font-medium text-[var(--accent-light)] hover:underline">
              View Report
            </Link>
          </div>
          <ol className="space-y-2.5">
            {topMovingProducts.map((prod, idx) => (
              <li
                key={prod.id}
                className="flex items-center justify-between gap-2 rounded-xl bg-[var(--bg-canvas)]/60 border border-[var(--border-subtle)] px-3 py-2"
              >
                <div className="flex items-center gap-2.5 min-w-0">
                  <span className="h-5 w-5 rounded-md bg-[#7c3aed]/25 text-[#c4b5fd] text-[11px] font-bold flex items-center justify-center shrink-0 tabular-nums">
                    {idx + 1}
                  </span>
                  <p className="text-xs font-semibold text-white truncate">{prod.name}</p>
                </div>
                <div className="flex items-center gap-2 shrink-0 text-xs tabular-nums">
                  <span className="text-[var(--text-secondary)]">
                    {prod.monthlyUnitsSold.toLocaleString('en-IN')} units
                  </span>
                  <span className="text-emerald-400 font-semibold">↑ {prod.growthPct}%</span>
                </div>
              </li>
            ))}
          </ol>
        </article>

        {/* Purchase Order Summary */}
        <article className="surface-card xl:col-span-3 p-4 flex flex-col justify-between gap-3">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-semibold text-white">Purchase Order Summary</h2>
            <select
              aria-label="Purchase order summary timeframe"
              value={poWindow}
              onChange={(e) => setPoWindow(e.target.value)}
              className="rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-2 py-1 text-[11px] text-[var(--text-secondary)]"
            >
              <option>This Month</option>
              <option>Last Month</option>
            </select>
          </div>

          <div className="flex items-center justify-between gap-3 py-1">
            <DonutChart
              segments={poSegments}
              centerValue={String(poSegments.reduce((s, x) => s + x.value, 0))}
              centerLabel="Total POs"
            />
            <ul className="flex-1 space-y-2 text-xs">
              {poSegments.map((seg) => (
                <li key={seg.label} className="flex items-center justify-between gap-2">
                  <span className="flex items-center gap-2 text-[var(--text-secondary)] truncate">
                    <span
                      className="h-2 w-2 rounded-full shrink-0"
                      style={{ backgroundColor: seg.color }}
                      aria-hidden="true"
                    />
                    <span className="truncate">{seg.label}</span>
                  </span>
                  <span className="tabular-nums text-white font-medium shrink-0">
                    {seg.value} <span className="text-[var(--text-muted)]">({seg.pct}%)</span>
                  </span>
                </li>
              ))}
            </ul>
          </div>

          <Link
            to="/purchases"
            className="text-center text-xs font-medium text-[var(--accent-light)] hover:underline pt-1 border-t border-[var(--border-subtle)]"
          >
            View All Purchase Orders →
          </Link>
        </article>

        {/* Quick Actions */}
        <article className="surface-card xl:col-span-3 p-4 flex flex-col justify-between gap-3">
          <h2 className="text-sm font-semibold text-white">Quick Actions</h2>
          <div className="space-y-2">
            {[
              { label: 'Add New Product', icon: Plus, to: '/products' },
              { label: 'Create Purchase Order', icon: ClipboardList, to: '/purchases' },
              { label: 'Stock Transfer', icon: ArrowLeftRight, to: '/inventory?tab=transfers' },
              { label: 'Add New Warehouse', icon: Warehouse, to: '/warehouses' },
              { label: 'Generate Report', icon: FileBarChart, to: '/reports' },
            ].map((action) => {
              const Icon = action.icon;
              return (
                <button
                  key={action.label}
                  type="button"
                  onClick={() => navigate(action.to)}
                  className="w-full flex items-center justify-between rounded-xl border border-[var(--border-subtle)] bg-[var(--bg-canvas)]/70 px-3.5 py-2.5 text-xs font-medium text-[var(--text-primary)] hover:border-[#7c3aed] hover:bg-[#191d31] transition-colors"
                >
                  <span className="flex items-center gap-2.5">
                    <Icon className="h-4 w-4 text-[var(--accent-light)]" aria-hidden="true" />
                    <span>{action.label}</span>
                  </span>
                  <ChevronRight className="h-3.5 w-3.5 text-[var(--text-muted)]" aria-hidden="true" />
                </button>
              );
            })}
          </div>
        </article>
      </section>

      {/* Row 4: Stock Summary | Stock by Category | Recent Activity | Automate & Save Time */}
      <section aria-label="Bottom Summary" className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-12 gap-4">
        {/* Stock Summary */}
        <article className="surface-card xl:col-span-4 p-4 flex flex-col justify-between gap-3">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-semibold text-white">Stock Summary</h2>
            <select
              aria-label="Stock summary timeframe"
              value={summaryWindow}
              onChange={(e) => setSummaryWindow(e.target.value)}
              className="rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-canvas)] px-2 py-1 text-[11px] text-[var(--text-secondary)]"
            >
              <option>This Month</option>
              <option>Last 90 Days</option>
            </select>
          </div>
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 pt-1">
            {[
              { label: 'Stock In', val: '31,250', delta: '↑ 15.2%', pts: [18, 22, 19, 25, 29, 31] },
              { label: 'Stock Out', val: '26,483', delta: '↑ 10.8%', pts: [15, 17, 16, 20, 22, 26] },
              { label: 'Net Change', val: '4,767', delta: '↑ 8.4%', pts: [10, 12, 11, 14, 15, 17] },
              { label: 'Avg. Value', val: '₹ 2.48 Cr', delta: '↑ 12.6%', pts: [20, 21, 24, 23, 27, 30] },
            ].map((col) => (
              <div key={col.label} className="space-y-1">
                <p className="text-[11px] text-[var(--text-muted)]">{col.label}</p>
                <p className="text-base font-bold text-white tabular-nums">{col.val}</p>
                <p className="text-[11px] font-medium text-emerald-400">{col.delta}</p>
                <SparklineChart data={col.pts} color="#7c3aed" height={28} />
              </div>
            ))}
          </div>
        </article>

        {/* Stock by Category */}
        <article className="surface-card xl:col-span-3 p-4 flex flex-col justify-between gap-3">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-semibold text-white">Stock by Category</h2>
            <Link to="/categories" className="text-xs font-medium text-[var(--accent-light)] hover:underline">
              View All
            </Link>
          </div>
          <div className="flex items-center justify-between gap-3">
            <DonutChart segments={categorySegments} centerValue="5" centerLabel="Categories" />
            <ul className="flex-1 space-y-2 text-xs">
              {categorySegments.map((seg) => (
                <li key={seg.label} className="flex items-center justify-between gap-2">
                  <span className="flex items-center gap-1.5 text-[var(--text-secondary)] truncate">
                    <span
                      className="h-2 w-2 rounded-full shrink-0"
                      style={{ backgroundColor: seg.color }}
                      aria-hidden="true"
                    />
                    <span className="truncate">{seg.label}</span>
                  </span>
                  <span className="tabular-nums text-white font-medium shrink-0">{seg.pct}%</span>
                </li>
              ))}
            </ul>
          </div>
        </article>

        {/* Recent Activity */}
        <article className="surface-card xl:col-span-3 p-4 flex flex-col justify-between gap-3">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-semibold text-white">Recent Activity</h2>
            <Link to="/audit-logs" className="text-xs font-medium text-[var(--accent-light)] hover:underline">
              View All
            </Link>
          </div>
          <ul className="space-y-2.5">
            {recentFeed.map((act) => {
              const Icon = act.icon;
              return (
                <li key={act.id} className="flex items-start gap-2.5 text-xs">
                  <div className="h-7 w-7 rounded-lg bg-[#7c3aed]/20 border border-[#7c3aed]/35 flex items-center justify-center text-[#c4b5fd] shrink-0">
                    <Icon className="h-3.5 w-3.5" aria-hidden="true" />
                  </div>
                  <div className="min-w-0 flex-1">
                    <p className="font-medium text-white truncate">{act.title}</p>
                    <p className="text-[11px] text-[var(--text-muted)] text-end">{act.time}</p>
                  </div>
                </li>
              );
            })}
          </ul>
        </article>

        {/* Automate & Save Time */}
        <article className="xl:col-span-2 rounded-2xl border border-[#5b3cc4]/60 bg-gradient-to-br from-[#231746] via-[#171832] to-[#111524] p-4 flex flex-col justify-between gap-3">
          <div className="flex items-start justify-between gap-2">
            <div>
              <h2 className="text-sm font-bold text-white leading-snug">
                Automate &amp; Save Time
              </h2>
              <p className="text-xs text-[var(--text-secondary)] mt-2 leading-relaxed">
                Enable automated reordering and never run out of stock.
              </p>
            </div>
            <div className="h-10 w-10 rounded-xl bg-[#7c3aed]/25 border border-[#8b5cf6]/40 flex items-center justify-center text-[#c4b5fd] shrink-0">
              <Bot className="h-5 w-5" aria-hidden="true" />
            </div>
          </div>

          <button
            type="button"
            onClick={() => navigate('/settings?tab=automation')}
            className="w-full inline-flex items-center justify-center gap-1.5 rounded-xl border border-[#7c3aed]/60 bg-[#7c3aed]/25 py-2 text-xs font-semibold text-white hover:bg-[#7c3aed]/45 transition-colors"
          >
            <span>Set Up Automation</span>
            <ArrowRight className="h-3.5 w-3.5" aria-hidden="true" />
          </button>
        </article>
      </section>
    </div>
  );
}
