import React, { useMemo, useState } from 'react';
import { Link, NavLink, useLocation, useNavigate } from 'react-router-dom';
import {
  Activity,
  ArrowLeftRight,
  BarChart3,
  Bell,
  Boxes,
  Building2,
  Calendar,
  ChevronDown,
  ClipboardList,
  Cpu,
  CreditCard,
  FileText,
  HelpCircle,
  LayoutDashboard,
  LogOut,
  MapPin,
  Menu,
  Package,
  Percent,
  RotateCcw,
  Settings,
  Shield,
  ShieldAlert,
  ShoppingBag,
  ShoppingCart,
  Store,
  Tag,
  TrendingUp,
  Truck,
  UserCheck,
  Users,
  Warehouse,
  X,
} from 'lucide-react';
import { useAppDispatch, useAppSelector } from '../../app/hooks';
import { clearSession, setActiveStoreId } from '../../app/authSlice';
import { usePlatform } from '../../services/platformStore';
import { ModalDialog } from '../ui/ModalDialog';
import { ToastRegion } from '../ui/PageStates';

interface NavEntry {
  to: string;
  label: string;
  icon: React.ComponentType<{ className?: string }>;
  badge?: string;
}

const NAV_SECTIONS: Array<{ title: string; items: NavEntry[] }> = [
  {
    title: 'MODULES',
    items: [
      { to: '/products', label: 'Products', icon: Package },
      { to: '/categories', label: 'Categories', icon: Tag },
      { to: '/inventory', label: 'Stock & Inventory', icon: Boxes },
      { to: '/warehouses', label: 'Warehouses', icon: Warehouse },
      { to: '/stores', label: 'Stores', icon: Store },
      { to: '/purchases', label: 'Purchase Orders', icon: ClipboardList },
      { to: '/suppliers', label: 'Suppliers', icon: Truck },
      { to: '/sales', label: 'POS & Sales', icon: ShoppingBag },
      { to: '/orders', label: 'Orders & Returns', icon: ShoppingCart },
      { to: '/payments', label: 'Payments', icon: CreditCard },
      { to: '/customers', label: 'Customers', icon: Users },
      { to: '/discounts', label: 'Discounts', icon: Percent },
      { to: '/invoices', label: 'Invoices & GST', icon: FileText },
    ],
  },
  {
    title: 'ANALYTICS',
    items: [
      { to: '/reports', label: 'Reports', icon: BarChart3 },
      { to: '/inventory?tab=forecasting', label: 'Forecasting', icon: TrendingUp },
      { to: '/inventory?tab=transfers', label: 'Stock Transfers', icon: ArrowLeftRight },
      { to: '/orders?status=RETURN_REQUESTED', label: 'Returns', icon: RotateCcw },
    ],
  },
  {
    title: 'AUTOMATION',
    items: [
      { to: '/settings?tab=automation', label: 'Reorder Management', icon: Cpu },
      { to: '/notifications', label: 'Alerts & Notifications', icon: Bell },
    ],
  },
  {
    title: 'SETTINGS',
    items: [
      { to: '/staff', label: 'Staff Management', icon: UserCheck },
      { to: '/roles', label: 'Users & Roles', icon: Shield },
      { to: '/audit-logs', label: 'Audit Logs', icon: ShieldAlert },
      { to: '/settings', label: 'Settings', icon: Settings },
    ],
  },
];

export function AppShell({
  children,
  dateRange,
  onDateRangeChange,
}: {
  children: React.ReactNode;
  dateRange: string;
  onDateRangeChange: (value: string) => void;
}) {
  const { stores, notifications } = usePlatform();
  const activeStoreId = useAppSelector((s) => s.auth.activeStoreId);
  const currentUser = useAppSelector((s) => s.auth.user);
  const dispatch = useAppDispatch();
  const location = useLocation();
  const navigate = useNavigate();

  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [notifPopoverOpen, setNotifPopoverOpen] = useState(false);
  const [supportOpen, setSupportOpen] = useState(false);

  const unreadCount = useMemo(
    () => notifications.filter((n) => !n.read).length,
    [notifications]
  );

  const greeting = useMemo(() => {
    const hr = new Date().getHours();
    if (hr < 12) return 'Good morning';
    if (hr < 17) return 'Good afternoon';
    return 'Good evening';
  }, []);

  const isDashboard = location.pathname === '/';

  const sidebarBody = (
    <div className="flex flex-col h-full">
      {/* Brand Header */}
      <div className="flex items-center justify-between px-3 pb-4 border-b border-[var(--border-subtle)]">
        <Link to="/" className="flex items-center gap-3 text-white no-underline">
          <div className="h-9 w-9 rounded-xl bg-gradient-to-br from-[#8b5cf6] to-[#6366f1] flex items-center justify-center shadow-[0_0_20px_var(--accent-glow)]">
            <Building2 className="h-5 w-5 text-white" aria-hidden="true" />
          </div>
          <div>
            <p className="text-sm font-bold tracking-tight leading-none">StoreSphere</p>
            <p className="text-[11px] text-[var(--text-muted)] mt-1 leading-none">
              Management System
            </p>
          </div>
        </Link>
        <button
          type="button"
          onClick={() => setMobileMenuOpen(false)}
          aria-label="Close navigation menu"
          className="lg:hidden p-1.5 rounded-lg text-[var(--text-secondary)] hover:text-white"
        >
          <X className="h-5 w-5" aria-hidden="true" />
        </button>
      </div>

      {/* Primary Dashboard Pill */}
      <div className="mt-4 space-y-1">
        <NavLink
          to="/"
          onClick={() => setMobileMenuOpen(false)}
          className={`flex items-center gap-2.5 px-3 py-2.5 rounded-xl text-sm font-semibold transition-all ${
            isDashboard
              ? 'bg-gradient-to-r from-[#7c3aed] to-[#6366f1] text-white shadow-[0_4px_20px_rgba(124,58,237,0.38)]'
              : 'text-[var(--text-secondary)] hover:bg-[var(--bg-surface-elevated)] hover:text-white'
          }`}
        >
          <LayoutDashboard className="h-4 w-4 shrink-0" aria-hidden="true" />
          <span>Dashboard</span>
        </NavLink>
        <Link
          to="/"
          onClick={() => setMobileMenuOpen(false)}
          className={`flex items-center gap-2 ps-9 pe-3 py-1.5 text-xs rounded-lg ${
            isDashboard ? 'text-[var(--text-primary)] font-medium' : 'text-[var(--text-muted)]'
          }`}
        >
          <span className="h-1 w-2.5 rounded-full bg-[var(--accent-light)]" aria-hidden="true" />
          <span>Overview</span>
        </Link>
      </div>

      {/* Navigation Sections */}
      <nav aria-label="Primary" className="mt-4 flex-1 space-y-5 overflow-y-auto pe-1">
        {NAV_SECTIONS.map((section) => (
          <div key={section.title}>
            <p className="px-3 text-[10px] font-semibold tracking-widest text-[var(--text-muted)] uppercase mb-1.5">
              {section.title}
            </p>
            <ul className="space-y-0.5">
              {section.items.map((item) => {
                const Icon = item.icon;
                const basePath = item.to.split('?')[0];
                const isExactMatch =
                  location.pathname + location.search === item.to ||
                  (!item.to.includes('?') && location.pathname === basePath && !location.search);

                return (
                  <li key={item.to}>
                    <Link
                      to={item.to}
                      onClick={() => setMobileMenuOpen(false)}
                      aria-current={isExactMatch ? 'page' : undefined}
                      className={`flex items-center justify-between gap-2 px-3 py-2 rounded-lg text-[13px] font-medium transition-colors ${
                        isExactMatch
                          ? 'bg-[var(--bg-surface-elevated)] text-white border border-[var(--border-strong)]'
                          : 'text-[var(--text-secondary)] hover:bg-[var(--bg-surface-elevated)]/70 hover:text-white'
                      }`}
                    >
                      <span className="flex items-center gap-2.5 truncate">
                        <Icon className="h-4 w-4 shrink-0 text-[var(--text-muted)]" aria-hidden="true" />
                        <span className="truncate">{item.label}</span>
                      </span>
                      {item.to === '/notifications' && unreadCount > 0 && (
                        <span className="rounded-full bg-[var(--accent-primary)] px-1.5 py-0.5 text-[10px] font-semibold text-white tabular-nums">
                          {unreadCount}
                        </span>
                      )}
                    </Link>
                  </li>
                );
              })}
            </ul>
          </div>
        ))}
      </nav>

      {/* Bottom Upgrade / Support Cards (matching reference screenshot) */}
      <div className="mt-4 pt-3 border-t border-[var(--border-subtle)] space-y-3">
        <div className="rounded-xl border border-[#4c3489]/60 bg-gradient-to-br from-[#1f163c]/80 to-[#131727] p-3.5 space-y-2">
          <p className="text-xs font-semibold text-[#c4b5fd]">Upgrade Your Workflow</p>
          <p className="text-[11px] leading-relaxed text-[var(--text-secondary)]">
            Automate reordering, track stock in real-time and grow with confidence.
          </p>
          <button
            type="button"
            onClick={() => navigate('/settings?tab=automation')}
            className="w-full rounded-lg border border-[#7c3aed]/50 bg-[#7c3aed]/20 py-1.5 text-xs font-medium text-white hover:bg-[#7c3aed]/35 transition-colors"
          >
            Explore Automation →
          </button>
        </div>

        <button
          type="button"
          onClick={() => setSupportOpen(true)}
          className="w-full flex items-center gap-2.5 px-3 py-2 rounded-xl border border-[var(--border-subtle)] bg-[var(--bg-surface-elevated)]/60 hover:border-[var(--border-strong)] text-start"
        >
          <div className="h-7 w-7 rounded-lg bg-[#7c3aed]/20 flex items-center justify-center text-[#a78bfa]">
            <HelpCircle className="h-4 w-4" aria-hidden="true" />
          </div>
          <div>
            <p className="text-xs font-semibold text-white">Need Help?</p>
            <p className="text-[11px] text-[var(--text-muted)]">Contact Support</p>
          </div>
        </button>
      </div>
    </div>
  );

  return (
    <div className="min-h-dvh flex bg-[var(--bg-canvas)] text-[var(--text-primary)]">
      <a href="#main-content" className="skip-link">
        Skip to main content
      </a>

      {/* Desktop Fixed Sidebar */}
      <aside className="hidden lg:flex lg:w-64 lg:flex-col border-e border-[var(--border-subtle)] bg-[#0e111b] px-3 py-4 shrink-0 sticky top-0 h-dvh">
        {sidebarBody}
      </aside>

      {/* Mobile Slide-Over Drawer */}
      {mobileMenuOpen && (
        <div className="fixed inset-0 z-50 lg:hidden flex">
          <div
            className="fixed inset-0 bg-black/70 backdrop-blur-sm"
            onClick={() => setMobileMenuOpen(false)}
          />
          <aside className="relative z-10 w-72 max-w-[85vw] bg-[#0e111b] border-e border-[var(--border-subtle)] px-3 py-4 h-full overflow-y-auto">
            {sidebarBody}
          </aside>
        </div>
      )}

      {/* Main Column */}
      <div className="flex-1 flex flex-col min-w-0">
        {/* Top Header */}
        <header className="sticky top-0 z-30 border-b border-[var(--border-subtle)] bg-[#0b0d14]/90 backdrop-blur-md px-4 sm:px-6 py-3.5 flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setMobileMenuOpen(true)}
              aria-label="Open navigation menu"
              className="lg:hidden h-9 w-9 rounded-lg border border-[var(--border-subtle)] bg-[var(--bg-surface)] flex items-center justify-center text-[var(--text-secondary)] hover:text-white"
            >
              <Menu className="h-5 w-5" aria-hidden="true" />
            </button>
            <div>
              <p className="text-base sm:text-lg font-semibold text-white leading-tight">
                {greeting}, {currentUser?.fullName?.split(' ')[0] || 'Admin'}
              </p>
              <p className="text-xs text-[var(--text-secondary)]">
                Here&apos;s what&apos;s happening across your stores and inventory today.
              </p>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-2.5">
            {/* Location Selector */}
            <div className="relative flex items-center">
              <MapPin
                className="h-3.5 w-3.5 text-[var(--accent-light)] absolute left-3 pointer-events-none"
                aria-hidden="true"
              />
              <label htmlFor="global-store-filter" className="visually-hidden">
                Filter by Store Location
              </label>
              <select
                id="global-store-filter"
                value={activeStoreId ?? 'ALL'}
                onChange={(e) =>
                  dispatch(setActiveStoreId(e.target.value === 'ALL' ? null : e.target.value))
                }
                className="appearance-none rounded-xl border border-[var(--border-subtle)] bg-[var(--bg-surface)] pl-8 pr-8 py-2 text-xs font-medium text-[var(--text-primary)] hover:border-[var(--border-strong)]"
              >
                <option value="ALL">All Locations</option>
                {stores.map((st) => (
                  <option key={st.id} value={st.id}>
                    {st.city} ({st.code})
                  </option>
                ))}
              </select>
              <ChevronDown
                className="h-3.5 w-3.5 text-[var(--text-muted)] absolute right-2.5 pointer-events-none"
                aria-hidden="true"
              />
            </div>

            {/* Date Range Picker */}
            <div className="relative flex items-center">
              <Calendar
                className="h-3.5 w-3.5 text-[var(--accent-light)] absolute left-3 pointer-events-none"
                aria-hidden="true"
              />
              <label htmlFor="global-date-range" className="visually-hidden">
                Reporting Date Range
              </label>
              <select
                id="global-date-range"
                value={dateRange}
                onChange={(e) => onDateRangeChange(e.target.value)}
                className="appearance-none rounded-xl border border-[var(--border-subtle)] bg-[var(--bg-surface)] pl-8 pr-8 py-2 text-xs font-medium text-[var(--text-primary)] hover:border-[var(--border-strong)]"
              >
                <option value="May 24 – May 30, 2025">May 24 – May 30, 2025</option>
                <option value="Last 30 Days">Last 30 Days</option>
                <option value="This Quarter (Q4)">This Quarter (Q4)</option>
              </select>
              <ChevronDown
                className="h-3.5 w-3.5 text-[var(--text-muted)] absolute right-2.5 pointer-events-none"
                aria-hidden="true"
              />
            </div>

            {/* Notification Bell */}
            <div className="relative">
              <button
                type="button"
                onClick={() => setNotifPopoverOpen((o) => !o)}
                aria-label={`Notifications (${unreadCount} unread)`}
                aria-expanded={notifPopoverOpen}
                className="relative h-9 w-9 rounded-xl border border-[var(--border-subtle)] bg-[var(--bg-surface)] flex items-center justify-center text-[var(--text-secondary)] hover:text-white hover:border-[var(--border-strong)]"
              >
                <Bell className="h-4 w-4" aria-hidden="true" />
                {unreadCount > 0 && (
                  <span className="absolute -top-1 -right-1 h-4 min-w-[16px] px-1 rounded-full bg-[#7c3aed] text-[10px] font-bold text-white flex items-center justify-center tabular-nums">
                    {unreadCount}
                  </span>
                )}
              </button>

              {notifPopoverOpen && (
                <div className="absolute right-0 mt-2 w-80 rounded-xl border border-[var(--border-strong)] bg-[var(--bg-surface)] shadow-2xl p-3 z-40 space-y-2">
                  <div className="flex items-center justify-between pb-2 border-b border-[var(--border-subtle)]">
                    <span className="text-xs font-semibold">Live Store Alerts</span>
                    <Link
                      to="/notifications"
                      onClick={() => setNotifPopoverOpen(false)}
                      className="text-xs text-[var(--accent-light)] hover:underline"
                    >
                      View all
                    </Link>
                  </div>
                  <ul className="space-y-2 max-h-60 overflow-y-auto">
                    {notifications.slice(0, 4).map((n) => (
                      <li
                        key={n.id}
                        className="rounded-lg bg-[var(--bg-surface-elevated)]/70 p-2.5 text-xs space-y-0.5"
                      >
                        <p className="font-medium text-white">{n.title}</p>
                        <p className="text-[var(--text-secondary)]">{n.message}</p>
                        <p className="text-[10px] text-[var(--text-muted)]">{n.timestamp}</p>
                      </li>
                    ))}
                  </ul>
                </div>
              )}
            </div>

            {/* Admin Profile */}
            <div className="flex items-center gap-2 rounded-xl border border-[var(--border-subtle)] bg-[var(--bg-surface)] px-2.5 py-1.5">
              <div className="h-6 w-6 rounded-full bg-gradient-to-br from-[#7c3aed] to-[#6366f1] flex items-center justify-center text-xs font-bold text-white">
                {(currentUser?.fullName || 'A').charAt(0)}
              </div>
              <span className="hidden sm:inline text-xs font-medium text-white">
                {currentUser?.fullName || 'Admin User'}
              </span>
              <button
                type="button"
                onClick={() => {
                  dispatch(clearSession());
                  navigate('/login');
                }}
                title="Switch user or sign in"
                aria-label="Sign in or switch user"
                className="text-[var(--text-muted)] hover:text-white ms-1"
              >
                <LogOut className="h-3.5 w-3.5" aria-hidden="true" />
              </button>
            </div>
          </div>
        </header>

        {/* Main View */}
        <main id="main-content" tabIndex={-1} className="flex-1 p-4 sm:p-6 max-w-[1600px] w-full mx-auto">
          {children}
        </main>
      </div>

      <ToastRegion />

      <ModalDialog
        open={supportOpen}
        onClose={() => setSupportOpen(false)}
        title="StoreSphere Enterprise Support"
        subtitle="System diagnostics, Gateway readiness & SLA support desk"
      >
        <div className="space-y-3 text-sm text-[var(--text-secondary)]">
          <div className="rounded-xl border border-[var(--border-subtle)] bg-[var(--bg-surface-elevated)] p-4 flex items-center gap-3">
            <Activity className="h-5 w-5 text-emerald-400 shrink-0" aria-hidden="true" />
            <div>
              <p className="font-semibold text-white">Platform Architecture Ready</p>
              <p className="text-xs text-[var(--text-muted)]">
                API Gateway (:8080) • Config Server (:8888) • 18 Isolated PostgreSQL DBs • Redis &amp; Kafka Event Bus
              </p>
            </div>
          </div>
          <p>
            For production escalations, contact{' '}
            <span className="text-white font-mono">ops-sre@storesphere.io</span> or attach your{' '}
            <span className="text-white font-mono">X-Correlation-ID</span> from Audit Logs.
          </p>
        </div>
      </ModalDialog>
    </div>
  );
}
