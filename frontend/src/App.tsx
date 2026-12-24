import { lazy, Suspense, useEffect, useState } from 'react';
import { Navigate, Route, Routes, useLocation } from 'react-router-dom';
import { PlatformProvider } from './services/platformStore';
import { AppShell } from './components/layout/AppShell';
import { LoadingSkeleton } from './components/ui/PageStates';
import { DashboardPage } from './pages/DashboardPage';

const LoginPage = lazy(() => import('./pages/LoginPage').then((m) => ({ default: m.LoginPage })));
const StoresPage = lazy(() => import('./pages/StoresPage').then((m) => ({ default: m.StoresPage })));
const ProductsPage = lazy(() => import('./pages/ProductsPage').then((m) => ({ default: m.ProductsPage })));
const CategoriesPage = lazy(() => import('./pages/CategoriesPage').then((m) => ({ default: m.CategoriesPage })));
const InventoryPage = lazy(() => import('./pages/InventoryPage').then((m) => ({ default: m.InventoryPage })));
const WarehousesPage = lazy(() => import('./pages/WarehousesPage').then((m) => ({ default: m.WarehousesPage })));
const SuppliersPage = lazy(() => import('./pages/SuppliersPage').then((m) => ({ default: m.SuppliersPage })));
const PurchasesPage = lazy(() => import('./pages/PurchasesPage').then((m) => ({ default: m.PurchasesPage })));
const SalesPosPage = lazy(() => import('./pages/SalesPosPage').then((m) => ({ default: m.SalesPosPage })));
const OrdersPage = lazy(() => import('./pages/OrdersPage').then((m) => ({ default: m.OrdersPage })));
const PaymentsPage = lazy(() => import('./pages/PaymentsPage').then((m) => ({ default: m.PaymentsPage })));
const CustomersPage = lazy(() => import('./pages/CustomersPage').then((m) => ({ default: m.CustomersPage })));
const DiscountsPage = lazy(() => import('./pages/DiscountsPage').then((m) => ({ default: m.DiscountsPage })));
const InvoicesPage = lazy(() => import('./pages/InvoicesPage').then((m) => ({ default: m.InvoicesPage })));
const ReportsPage = lazy(() => import('./pages/ReportsPage').then((m) => ({ default: m.ReportsPage })));
const StaffPage = lazy(() => import('./pages/StaffPage').then((m) => ({ default: m.StaffPage })));
const RolesPage = lazy(() => import('./pages/RolesPage').then((m) => ({ default: m.RolesPage })));
const NotificationsPage = lazy(() => import('./pages/NotificationsPage').then((m) => ({ default: m.NotificationsPage })));
const SettingsPage = lazy(() => import('./pages/SettingsPage').then((m) => ({ default: m.SettingsPage })));
const AuditLogsPage = lazy(() => import('./pages/AuditLogsPage').then((m) => ({ default: m.AuditLogsPage })));

const ROUTE_TITLES: Record<string, string> = {
  '/': 'Dashboard | StoreSphere',
  '/login': 'Sign In | StoreSphere',
  '/stores': 'Store Management | StoreSphere',
  '/products': 'Product Catalog | StoreSphere',
  '/categories': 'Categories & Brands | StoreSphere',
  '/inventory': 'Inventory Control | StoreSphere',
  '/warehouses': 'Warehouse Management | StoreSphere',
  '/suppliers': 'Supplier Management | StoreSphere',
  '/purchases': 'Purchase Orders & GRN | StoreSphere',
  '/sales': 'POS Billing & Shifts | StoreSphere',
  '/orders': 'Orders & Returns | StoreSphere',
  '/payments': 'Payments & Reconciliation | StoreSphere',
  '/customers': 'Customer Management | StoreSphere',
  '/discounts': 'Discounts & Promotions | StoreSphere',
  '/invoices': 'GST Billing & Invoices | StoreSphere',
  '/reports': 'Reports & Analytics | StoreSphere',
  '/staff': 'Staff Management | StoreSphere',
  '/roles': 'Roles & Permissions | StoreSphere',
  '/notifications': 'Alerts & Notifications | StoreSphere',
  '/settings': 'Platform Settings | StoreSphere',
  '/audit-logs': 'Audit Logs | StoreSphere',
};

function AppRoutes() {
  const location = useLocation();
  const [dateRange, setDateRange] = useState('May 24 – May 30, 2025');

  useEffect(() => {
    document.title = ROUTE_TITLES[location.pathname] ?? 'StoreSphere Enterprise';
  }, [location.pathname]);

  if (location.pathname === '/login') {
    return (
      <Suspense fallback={<div className="p-8"><LoadingSkeleton rows={6} /></div>}>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
        </Routes>
      </Suspense>
    );
  }

  return (
    <AppShell dateRange={dateRange} onDateRangeChange={setDateRange}>
      <Suspense fallback={<LoadingSkeleton rows={7} />}>
        <Routes>
          <Route path="/" element={<DashboardPage />} />
          <Route path="/stores" element={<StoresPage />} />
          <Route path="/products" element={<ProductsPage />} />
          <Route path="/categories" element={<CategoriesPage />} />
          <Route path="/inventory" element={<InventoryPage />} />
          <Route path="/warehouses" element={<WarehousesPage />} />
          <Route path="/suppliers" element={<SuppliersPage />} />
          <Route path="/purchases" element={<PurchasesPage />} />
          <Route path="/sales" element={<SalesPosPage />} />
          <Route path="/orders" element={<OrdersPage />} />
          <Route path="/payments" element={<PaymentsPage />} />
          <Route path="/customers" element={<CustomersPage />} />
          <Route path="/discounts" element={<DiscountsPage />} />
          <Route path="/invoices" element={<InvoicesPage />} />
          <Route path="/reports" element={<ReportsPage />} />
          <Route path="/staff" element={<StaffPage />} />
          <Route path="/roles" element={<RolesPage />} />
          <Route path="/notifications" element={<NotificationsPage />} />
          <Route path="/settings" element={<SettingsPage />} />
          <Route path="/audit-logs" element={<AuditLogsPage />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </Suspense>
    </AppShell>
  );
}

export default function App() {
  return (
    <PlatformProvider>
      <AppRoutes />
    </PlatformProvider>
  );
}
