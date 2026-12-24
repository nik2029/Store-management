import React, { createContext, useCallback, useContext, useMemo, useState } from 'react';
import type {
  AuditLogEntry,
  BrandItem,
  CategoryNode,
  CustomerProfile,
  DiscountCoupon,
  GstInvoice,
  InventoryRecord,
  NotificationItem,
  OrderRecord,
  OrderStatus,
  PaymentTransaction,
  PlatformSettings,
  PosShift,
  ProductItem,
  PurchaseOrder,
  RoleCode,
  RoleDefinition,
  StaffMember,
  StockMovement,
  StockTransfer,
  StoreLocation,
  SupplierProfile,
  WarehouseLocation,
} from '../types/domain';
import { ORDER_TRANSITIONS } from '../types/domain';
import {
  SEED_AUDIT_LOGS,
  SEED_BRANDS,
  SEED_CATEGORIES,
  SEED_COUPONS,
  SEED_CUSTOMERS,
  SEED_INVENTORY,
  SEED_INVOICES,
  SEED_MOVEMENTS,
  SEED_NOTIFICATIONS,
  SEED_ORDERS,
  SEED_PAYMENTS,
  SEED_POS_SHIFTS,
  SEED_PRODUCTS,
  SEED_PURCHASE_ORDERS,
  SEED_ROLES,
  SEED_SETTINGS,
  SEED_STAFF,
  SEED_STORES,
  SEED_SUPPLIERS,
  SEED_TRANSFERS,
  SEED_WAREHOUSES,
} from '../data/seedStoreData';

interface ToastMessage {
  id: string;
  tone: 'success' | 'error' | 'info';
  text: string;
}

interface PlatformContextValue {
  stores: StoreLocation[];
  categories: CategoryNode[];
  brands: BrandItem[];
  products: ProductItem[];
  inventory: InventoryRecord[];
  transfers: StockTransfer[];
  movements: StockMovement[];
  warehouses: WarehouseLocation[];
  suppliers: SupplierProfile[];
  purchaseOrders: PurchaseOrder[];
  orders: OrderRecord[];
  posShifts: PosShift[];
  payments: PaymentTransaction[];
  customers: CustomerProfile[];
  coupons: DiscountCoupon[];
  invoices: GstInvoice[];
  staff: StaffMember[];
  roles: RoleDefinition[];
  notifications: NotificationItem[];
  auditLogs: AuditLogEntry[];
  settings: PlatformSettings;
  toasts: ToastMessage[];
  dismissToast: (id: string) => void;
  notify: (tone: ToastMessage['tone'], text: string) => void;

  // Store actions
  addStore: (input: Omit<StoreLocation, 'id' | 'monthlyRevenue' | 'stockUnits' | 'staffCount' | 'mapCoords'>) => void;
  toggleStoreOpen: (storeId: string) => void;

  // Product & Category actions
  addProduct: (input: Omit<ProductItem, 'id' | 'monthlyUnitsSold' | 'growthPct'>) => void;
  toggleArchiveProduct: (productId: string) => void;
  addCategory: (input: Omit<CategoryNode, 'id' | 'productCount' | 'stockSharePct'>) => void;
  addBrand: (input: Omit<BrandItem, 'id' | 'productCount'>) => void;

  // Inventory & Warehouse actions
  adjustStock: (inventoryId: string, delta: number, type: StockMovement['type'], reference: string) => boolean;
  createTransfer: (fromLocation: string, toLocation: string, sku: string, qty: number) => void;
  addWarehouse: (input: Omit<WarehouseLocation, 'id' | 'occupiedUnits' | 'bins'>) => void;

  // Supplier & PO actions
  addSupplier: (input: Omit<SupplierProfile, 'id' | 'rating' | 'onTimePct'>) => void;
  recordSupplierPayment: (supplierId: string, amount: number) => void;
  createPurchaseOrder: (supplierId: string, destinationName: string, sku: string, qty: number, unitCost: number) => void;
  approvePurchaseOrder: (poId: string) => void;
  receivePurchaseOrder: (poId: string, receivedQty: number) => void;

  // Order, POS & Payment actions
  createOrder: (input: {
    storeId: string;
    customerId: string;
    channel: 'ONLINE' | 'POS';
    paymentMethod: OrderRecord['paymentMethod'];
    couponCode?: string;
    items: Array<{ sku: string; qty: number }>;
  }) => OrderRecord | null;
  transitionOrderStatus: (orderId: string, nextStatus: OrderStatus, trackingNumber?: string) => boolean;
  refundPayment: (paymentId: string) => void;
  openPosShift: (storeId: string, registerCode: string, cashierName: string, openingCash: number) => void;
  closePosShift: (shiftId: string, countedCash: number) => void;

  // Customer, Coupon, Invoice, Staff, RBAC, Notification, Settings actions
  addCustomer: (input: Omit<CustomerProfile, 'id' | 'totalSpent' | 'ordersCount'>) => void;
  adjustStoreCredit: (customerId: string, delta: number) => void;
  addCoupon: (input: Omit<DiscountCoupon, 'id' | 'usageCount'>) => void;
  toggleCoupon: (couponId: string) => void;
  issueCreditNote: (invoiceId: string) => void;
  addStaff: (input: Omit<StaffMember, 'id' | 'activeSessions'>) => void;
  toggleRolePermission: (roleCode: RoleCode, permission: string) => void;
  markNotificationRead: (id: string) => void;
  markAllNotificationsRead: () => void;
  broadcastAnnouncement: (title: string, message: string) => void;
  updateSettings: (patch: Partial<PlatformSettings>) => void;
}

const PlatformContext = createContext<PlatformContextValue | null>(null);

export function PlatformProvider({ children }: { children: React.ReactNode }) {
  const [stores, setStores] = useState<StoreLocation[]>(SEED_STORES);
  const [categories, setCategories] = useState<CategoryNode[]>(SEED_CATEGORIES);
  const [brands, setBrands] = useState<BrandItem[]>(SEED_BRANDS);
  const [products, setProducts] = useState<ProductItem[]>(SEED_PRODUCTS);
  const [inventory, setInventory] = useState<InventoryRecord[]>(SEED_INVENTORY);
  const [transfers, setTransfers] = useState<StockTransfer[]>(SEED_TRANSFERS);
  const [movements, setMovements] = useState<StockMovement[]>(SEED_MOVEMENTS);
  const [warehouses, setWarehouses] = useState<WarehouseLocation[]>(SEED_WAREHOUSES);
  const [suppliers, setSuppliers] = useState<SupplierProfile[]>(SEED_SUPPLIERS);
  const [purchaseOrders, setPurchaseOrders] = useState<PurchaseOrder[]>(SEED_PURCHASE_ORDERS);
  const [orders, setOrders] = useState<OrderRecord[]>(SEED_ORDERS);
  const [posShifts, setPosShifts] = useState<PosShift[]>(SEED_POS_SHIFTS);
  const [payments, setPayments] = useState<PaymentTransaction[]>(SEED_PAYMENTS);
  const [customers, setCustomers] = useState<CustomerProfile[]>(SEED_CUSTOMERS);
  const [coupons, setCoupons] = useState<DiscountCoupon[]>(SEED_COUPONS);
  const [invoices, setInvoices] = useState<GstInvoice[]>(SEED_INVOICES);
  const [staff, setStaff] = useState<StaffMember[]>(SEED_STAFF);
  const [roles, setRoles] = useState<RoleDefinition[]>(SEED_ROLES);
  const [notifications, setNotifications] = useState<NotificationItem[]>(SEED_NOTIFICATIONS);
  const [auditLogs, setAuditLogs] = useState<AuditLogEntry[]>(SEED_AUDIT_LOGS);
  const [settings, setSettings] = useState<PlatformSettings>(SEED_SETTINGS);
  const [toasts, setToasts] = useState<ToastMessage[]>([]);

  const dismissToast = useCallback((id: string) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  }, []);

  const notify = useCallback((tone: ToastMessage['tone'], text: string) => {
    const id = crypto.randomUUID();
    setToasts((prev) => [...prev.slice(-3), { id, tone, text }]);
    setTimeout(() => {
      setToasts((prev) => prev.filter((t) => t.id !== id));
    }, 4500);
  }, []);

  const appendAudit = useCallback((action: string, entityType: string, entityId: string, storeName: string, diffPayload: string) => {
    setAuditLogs((prev) => [
      {
        id: `aud-${Date.now()}`,
        actorEmailMasked: 'a***n@storesphere.io',
        role: 'SUPER_ADMIN',
        action,
        entityType,
        entityId,
        storeName,
        ipAddress: '127.0.0.1',
        correlationId: crypto.randomUUID(),
        timestamp: new Date().toISOString().replace('T', ' ').slice(0, 19) + ' UTC',
        diffPayload,
      },
      ...prev,
    ]);
  }, []);

  const addStore = useCallback(
    (input: Omit<StoreLocation, 'id' | 'monthlyRevenue' | 'stockUnits' | 'staffCount' | 'mapCoords'>) => {
      const id = `st-${Date.now()}`;
      setStores((prev) => [
        { ...input, id, monthlyRevenue: 0, stockUnits: 0, staffCount: 1, mapCoords: { x: 68, y: 48 } },
        ...prev,
      ]);
      appendAudit('STORE_CREATED', 'Store', input.code, input.name, JSON.stringify({ gstin: input.gstin }));
      notify('success', `Store "${input.name}" created.`);
    },
    [appendAudit, notify]
  );

  const toggleStoreOpen = useCallback(
    (storeId: string) => {
      setStores((prev) =>
        prev.map((s) => (s.id === storeId ? { ...s, isOpen: !s.isOpen } : s))
      );
      notify('info', 'Store operating status updated.');
    },
    [notify]
  );

  const addProduct = useCallback(
    (input: Omit<ProductItem, 'id' | 'monthlyUnitsSold' | 'growthPct'>) => {
      const id = `prd-${Date.now()}`;
      setProducts((prev) => [{ ...input, id, monthlyUnitsSold: 0, growthPct: 0 }, ...prev]);
      appendAudit('PRODUCT_CREATED', 'Product', input.sku, 'Global Catalog', JSON.stringify({ price: input.retailPrice }));
      notify('success', `Product "${input.name}" (${input.sku}) added to catalog.`);
    },
    [appendAudit, notify]
  );

  const toggleArchiveProduct = useCallback(
    (productId: string) => {
      setProducts((prev) =>
        prev.map((p) =>
          p.id === productId
            ? { ...p, status: p.status === 'ACTIVE' ? 'ARCHIVED' : 'ACTIVE' }
            : p
        )
      );
      notify('info', 'Product catalog status updated.');
    },
    [notify]
  );

  const addCategory = useCallback(
    (input: Omit<CategoryNode, 'id' | 'productCount' | 'stockSharePct'>) => {
      setCategories((prev) => [...prev, { ...input, id: `cat-${Date.now()}`, productCount: 0, stockSharePct: 0 }]);
      notify('success', `Category "${input.name}" created.`);
    },
    [notify]
  );

  const addBrand = useCallback(
    (input: Omit<BrandItem, 'id' | 'productCount'>) => {
      setBrands((prev) => [...prev, { ...input, id: `br-${Date.now()}`, productCount: 0 }]);
      notify('success', `Brand "${input.name}" added.`);
    },
    [notify]
  );

  const adjustStock = useCallback(
    (inventoryId: string, delta: number, type: StockMovement['type'], reference: string) => {
      const target = inventory.find((item) => item.id === inventoryId);
      if (!target) return false;
      const nextQty = target.onHand + delta;
      if (nextQty < 0 && !settings.allowNegativeStockGlobal) {
        notify('error', `Blocked: Negative stock not permitted for ${target.sku} (current ${target.onHand}).`);
        return false;
      }
      setInventory((prev) =>
        prev.map((item) =>
          item.id === inventoryId
            ? { ...item, onHand: nextQty, lastUpdated: new Date().toISOString() }
            : item
        )
      );
      setMovements((prev) => [
        {
          id: `mv-${Date.now()}`,
          sku: target.sku,
          productName: target.productName,
          locationName: target.locationName,
          type,
          delta,
          balanceAfter: nextQty,
          reference,
          actor: 'admin@storesphere.io',
          timestamp: new Date().toISOString().replace('T', ' ').slice(0, 16),
        },
        ...prev,
      ]);
      if (nextQty <= target.minThreshold) {
        setNotifications((prev) => [
          {
            id: `ntf-${Date.now()}`,
            title: 'Low Stock Alert',
            message: `${target.productName} (${target.sku}) is at ${nextQty} units in ${target.locationName}.`,
            category: 'LOW_STOCK',
            severity: 'CRITICAL',
            read: false,
            timestamp: 'Just now',
          },
          ...prev,
        ]);
      }
      appendAudit('INVENTORY_ADJUSTED', 'InventoryItem', target.sku, target.locationName, JSON.stringify({ delta, balanceAfter: nextQty }));
      notify('success', `Stock updated for ${target.sku}: balance ${nextQty}.`);
      return true;
    },
    [appendAudit, inventory, notify, settings.allowNegativeStockGlobal]
  );

  const createTransfer = useCallback(
    (fromLocation: string, toLocation: string, sku: string, qty: number) => {
      const prod = products.find((p) => p.sku === sku);
      const transferNumber = `TRF-2026-${Math.floor(100 + Math.random() * 899)}`;
      setTransfers((prev) => [
        {
          id: `tr-${Date.now()}`,
          transferNumber,
          fromLocation,
          toLocation,
          sku,
          productName: prod?.name ?? sku,
          quantity: qty,
          status: 'IN_TRANSIT',
          createdAt: 'Just now',
        },
        ...prev,
      ]);
      notify('success', `Transfer ${transferNumber} initiated (${qty} × ${sku}).`);
    },
    [notify, products]
  );

  const addWarehouse = useCallback(
    (input: Omit<WarehouseLocation, 'id' | 'occupiedUnits' | 'bins'>) => {
      setWarehouses((prev) => [
        { ...input, id: `wh-${Date.now()}`, occupiedUnits: 0, bins: [] },
        ...prev,
      ]);
      notify('success', `Warehouse "${input.name}" registered.`);
    },
    [notify]
  );

  const addSupplier = useCallback(
    (input: Omit<SupplierProfile, 'id' | 'rating' | 'onTimePct'>) => {
      setSuppliers((prev) => [{ ...input, id: `sup-${Date.now()}`, rating: 4.5, onTimePct: 95.0 }, ...prev]);
      notify('success', `Supplier "${input.legalName}" onboarded.`);
    },
    [notify]
  );

  const recordSupplierPayment = useCallback(
    (supplierId: string, amount: number) => {
      setSuppliers((prev) =>
        prev.map((s) =>
          s.id === supplierId
            ? { ...s, outstandingBalance: Math.max(0, s.outstandingBalance - amount) }
            : s
        )
      );
      appendAudit('SUPPLIER_PAYMENT_RECORDED', 'Supplier', supplierId, 'Accounts Payable', JSON.stringify({ amount }));
      notify('success', `Recorded supplier payment of ₹${amount.toLocaleString('en-IN')}.`);
    },
    [appendAudit, notify]
  );

  const createPurchaseOrder = useCallback(
    (supplierId: string, destinationName: string, sku: string, qty: number, unitCost: number) => {
      const sup = suppliers.find((s) => s.id === supplierId);
      const prod = products.find((p) => p.sku === sku);
      const poNumber = `PO-${Math.floor(1026 + Math.random() * 800)}`;
      setPurchaseOrders((prev) => [
        {
          id: `po-${Date.now()}`,
          poNumber,
          supplierId,
          supplierName: sup?.legalName ?? 'Supplier',
          destinationName,
          status: 'PENDING',
          items: [{ sku, name: prod?.name ?? sku, orderedQty: qty, receivedQty: 0, unitCost }],
          totalAmount: qty * unitCost,
          createdAt: 'Just now',
          expectedDate: '2026-12-30',
        },
        ...prev,
      ]);
      notify('success', `Purchase Order ${poNumber} created for ${destinationName}.`);
    },
    [notify, products, suppliers]
  );

  const approvePurchaseOrder = useCallback(
    (poId: string) => {
      setPurchaseOrders((prev) =>
        prev.map((po) => (po.id === poId && po.status === 'PENDING' ? { ...po, status: 'CONFIRMED' } : po))
      );
      notify('success', 'Purchase order approved.');
    },
    [notify]
  );

  const receivePurchaseOrder = useCallback(
    (poId: string, receivedQty: number) => {
      setPurchaseOrders((prev) =>
        prev.map((po) => {
          if (po.id !== poId) return po;
          const line = po.items[0];
          const updatedReceived = Math.min(line.orderedQty, line.receivedQty + receivedQty);
          const nextStatus = updatedReceived >= line.orderedQty ? 'RECEIVED' : 'PARTIALLY_RECEIVED';
          return {
            ...po,
            status: nextStatus,
            items: [{ ...line, receivedQty: updatedReceived }, ...po.items.slice(1)],
          };
        })
      );
      notify('success', `Goods Received Note (GRN) recorded for ${receivedQty} units.`);
    },
    [notify]
  );

  const createOrder = useCallback(
    (input: {
      storeId: string;
      customerId: string;
      channel: 'ONLINE' | 'POS';
      paymentMethod: OrderRecord['paymentMethod'];
      couponCode?: string;
      items: Array<{ sku: string; qty: number }>;
    }) => {
      const store = stores.find((s) => s.id === input.storeId) ?? stores[0];
      const customer = customers.find((c) => c.id === input.customerId) ?? customers[0];
      if (!input.items.length) {
        notify('error', 'Add at least one product to checkout.');
        return null;
      }

      const lineDetails = input.items.map((line) => {
        const prod = products.find((p) => p.sku === line.sku)!;
        return {
          sku: prod.sku,
          name: prod.name,
          qty: line.qty,
          unitPrice: prod.retailPrice,
          gstRate: prod.gstRate,
        };
      });

      const subtotal = lineDetails.reduce((sum, i) => sum + i.qty * i.unitPrice, 0);
      let discountAmount = 0;
      if (input.couponCode) {
        const coupon = coupons.find((c) => c.code.toUpperCase() === input.couponCode?.toUpperCase() && c.active);
        if (coupon && subtotal >= coupon.minOrderAmount && coupon.usageCount < coupon.usageLimit) {
          discountAmount =
            coupon.type === 'PERCENTAGE'
              ? Math.round((subtotal * coupon.value) / 100)
              : Math.min(subtotal, coupon.value);
          setCoupons((prev) =>
            prev.map((c) => (c.id === coupon.id ? { ...c, usageCount: c.usageCount + 1 } : c))
          );
        }
      }

      const taxable = Math.max(0, subtotal - discountAmount);
      const weightedTax = lineDetails.reduce((sum, i) => {
        const share = subtotal > 0 ? (i.qty * i.unitPrice) / subtotal : 0;
        return sum + taxable * share * (i.gstRate / 100);
      }, 0);

      const intraState = store.stateCode === customer.stateCode;
      const cgst = intraState ? Number((weightedTax / 2).toFixed(2)) : 0;
      const sgst = intraState ? Number((weightedTax / 2).toFixed(2)) : 0;
      const igst = intraState ? 0 : Number(weightedTax.toFixed(2));
      const grandTotal = Number((taxable + cgst + sgst + igst).toFixed(2));
      const orderNumber = `ORD-2026-${Math.floor(1000 + Math.random() * 8999)}`;

      const created: OrderRecord = {
        id: `ord-${Date.now()}`,
        orderNumber,
        storeId: store.id,
        storeName: store.name,
        customerId: customer.id,
        customerName: customer.fullName,
        customerStateCode: customer.stateCode,
        channel: input.channel,
        status: 'PAYMENT_CONFIRMED',
        items: lineDetails,
        subtotal,
        discountAmount,
        cgst,
        sgst,
        igst,
        grandTotal,
        paymentMethod: input.paymentMethod,
        createdAt: new Date().toISOString().replace('T', ' ').slice(0, 16),
      };

      setOrders((prev) => [created, ...prev]);
      setPayments((prev) => [
        {
          id: `pay-${Date.now()}`,
          transactionRef: `${input.paymentMethod}-${Date.now().toString().slice(-6)}`,
          orderNumber,
          gateway: input.paymentMethod === 'CASH' ? 'CASH' : 'RAZORPAY',
          method: input.paymentMethod,
          amount: grandTotal,
          status: 'CAPTURED',
          webhookVerified: true,
          idempotencyKey: crypto.randomUUID(),
          createdAt: created.createdAt,
        },
        ...prev,
      ]);
      setInvoices((prev) => [
        {
          id: `inv-doc-${Date.now()}`,
          invoiceNumber: `INV-FY26-${Math.floor(10000 + Math.random() * 89999)}`,
          orderNumber,
          storeName: store.name,
          storeGstin: store.gstin,
          customerName: customer.fullName,
          supplyType: intraState ? 'INTRA_STATE' : 'INTER_STATE',
          taxableValue: taxable,
          cgst,
          sgst,
          igst,
          grandTotal,
          issuedAt: new Date().toISOString().slice(0, 10),
        },
        ...prev,
      ]);
      if (input.channel === 'POS') {
        setPosShifts((prev) =>
          prev.map((sh) =>
            sh.storeId === store.id && sh.status === 'OPEN'
              ? {
                  ...sh,
                  cashSales: input.paymentMethod === 'CASH' ? sh.cashSales + grandTotal : sh.cashSales,
                  upiCardSales: input.paymentMethod !== 'CASH' ? sh.upiCardSales + grandTotal : sh.upiCardSales,
                }
              : sh
          )
        );
      }

      appendAudit('ORDER_CREATED', 'Order', orderNumber, store.name, JSON.stringify({ grandTotal, channel: input.channel }));
      notify('success', `Order ${orderNumber} confirmed (₹${grandTotal.toLocaleString('en-IN')}) with GST invoice.`);
      return created;
    },
    [appendAudit, coupons, customers, notify, products, stores]
  );

  const transitionOrderStatus = useCallback(
    (orderId: string, nextStatus: OrderStatus, trackingNumber?: string) => {
      const target = orders.find((o) => o.id === orderId);
      if (!target) return false;
      const allowed = ORDER_TRANSITIONS[target.status];
      if (!allowed.includes(nextStatus)) {
        notify('error', `Invalid state transition: ${target.status} -> ${nextStatus} is forbidden by FSM.`);
        return false;
      }
      setOrders((prev) =>
        prev.map((o) =>
          o.id === orderId
            ? { ...o, status: nextStatus, trackingNumber: trackingNumber || o.trackingNumber }
            : o
        )
      );
      appendAudit('ORDER_STATUS_TRANSITION', 'Order', target.orderNumber, target.storeName, JSON.stringify({ from: target.status, to: nextStatus }));
      notify('success', `Order ${target.orderNumber} moved to ${nextStatus}.`);
      return true;
    },
    [appendAudit, notify, orders]
  );

  const refundPayment = useCallback(
    (paymentId: string) => {
      setPayments((prev) =>
        prev.map((p) => (p.id === paymentId ? { ...p, status: 'REFUNDED' } : p))
      );
      notify('info', 'Payment refund dispatched to provider.');
    },
    [notify]
  );

  const openPosShift = useCallback(
    (storeId: string, registerCode: string, cashierName: string, openingCash: number) => {
      const store = stores.find((s) => s.id === storeId) ?? stores[0];
      setPosShifts((prev) => [
        {
          id: `sh-${Date.now()}`,
          registerCode,
          storeId: store.id,
          storeName: store.name,
          cashierName,
          openingCash,
          cashSales: 0,
          upiCardSales: 0,
          countedCash: null,
          status: 'OPEN',
          openedAt: new Date().toISOString().replace('T', ' ').slice(0, 16),
        },
        ...prev,
      ]);
      notify('success', `POS shift opened on ${registerCode}.`);
    },
    [notify, stores]
  );

  const closePosShift = useCallback(
    (shiftId: string, countedCash: number) => {
      setPosShifts((prev) =>
        prev.map((sh) =>
          sh.id === shiftId
            ? {
                ...sh,
                countedCash,
                status: 'CLOSED',
                closedAt: new Date().toISOString().replace('T', ' ').slice(0, 16),
              }
            : sh
        )
      );
      notify('success', 'POS register shift closed & reconciled.');
    },
    [notify]
  );

  const addCustomer = useCallback(
    (input: Omit<CustomerProfile, 'id' | 'totalSpent' | 'ordersCount'>) => {
      setCustomers((prev) => [{ ...input, id: `cus-${Date.now()}`, totalSpent: 0, ordersCount: 0 }, ...prev]);
      notify('success', `Customer "${input.fullName}" registered.`);
    },
    [notify]
  );

  const adjustStoreCredit = useCallback(
    (customerId: string, delta: number) => {
      setCustomers((prev) =>
        prev.map((c) =>
          c.id === customerId ? { ...c, storeCredit: Math.max(0, c.storeCredit + delta) } : c
        )
      );
      notify('success', `Store credit adjusted by ₹${delta.toLocaleString('en-IN')}.`);
    },
    [notify]
  );

  const addCoupon = useCallback(
    (input: Omit<DiscountCoupon, 'id' | 'usageCount'>) => {
      setCoupons((prev) => [{ ...input, id: `cpn-${Date.now()}`, usageCount: 0 }, ...prev]);
      notify('success', `Coupon "${input.code}" created.`);
    },
    [notify]
  );

  const toggleCoupon = useCallback((couponId: string) => {
    setCoupons((prev) => prev.map((c) => (c.id === couponId ? { ...c, active: !c.active } : c)));
  }, []);

  const issueCreditNote = useCallback(
    (invoiceId: string) => {
      const inv = invoices.find((i) => i.id === invoiceId);
      if (!inv) return;
      const cnNumber = `CN-FY26-${Math.floor(100 + Math.random() * 899)}`;
      setInvoices((prev) => [
        {
          ...inv,
          id: `inv-doc-${Date.now()}`,
          invoiceNumber: cnNumber,
          noteType: 'CREDIT_NOTE',
          issuedAt: new Date().toISOString().slice(0, 10),
        },
        ...prev,
      ]);
      notify('success', `Credit Note ${cnNumber} issued against ${inv.invoiceNumber}.`);
    },
    [invoices, notify]
  );

  const addStaff = useCallback(
    (input: Omit<StaffMember, 'id' | 'activeSessions'>) => {
      setStaff((prev) => [{ ...input, id: `stf-${Date.now()}`, activeSessions: 0 }, ...prev]);
      notify('success', `Staff member "${input.fullName}" invited.`);
    },
    [notify]
  );

  const toggleRolePermission = useCallback((roleCode: RoleCode, permission: string) => {
    setRoles((prev) =>
      prev.map((r) => {
        if (r.code !== roleCode) return r;
        const has = r.permissions.includes(permission);
        return {
          ...r,
          permissions: has
            ? r.permissions.filter((p) => p !== permission)
            : [...r.permissions, permission],
        };
      })
    );
  }, []);

  const markNotificationRead = useCallback((id: string) => {
    setNotifications((prev) => prev.map((n) => (n.id === id ? { ...n, read: true } : n)));
  }, []);

  const markAllNotificationsRead = useCallback(() => {
    setNotifications((prev) => prev.map((n) => ({ ...n, read: true })));
  }, []);

  const broadcastAnnouncement = useCallback(
    (title: string, message: string) => {
      setNotifications((prev) => [
        {
          id: `ntf-${Date.now()}`,
          title,
          message,
          category: 'ANNOUNCEMENT',
          severity: 'INFO',
          read: false,
          timestamp: 'Just now',
        },
        ...prev,
      ]);
      notify('success', 'Store-wide WebSocket announcement queued.');
    },
    [notify]
  );

  const updateSettings = useCallback(
    (patch: Partial<PlatformSettings>) => {
      setSettings((prev) => ({ ...prev, ...patch }));
      notify('success', 'Enterprise settings saved.');
    },
    [notify]
  );

  const value = useMemo<PlatformContextValue>(
    () => ({
      stores,
      categories,
      brands,
      products,
      inventory,
      transfers,
      movements,
      warehouses,
      suppliers,
      purchaseOrders,
      orders,
      posShifts,
      payments,
      customers,
      coupons,
      invoices,
      staff,
      roles,
      notifications,
      auditLogs,
      settings,
      toasts,
      dismissToast,
      notify,
      addStore,
      toggleStoreOpen,
      addProduct,
      toggleArchiveProduct,
      addCategory,
      addBrand,
      adjustStock,
      createTransfer,
      addWarehouse,
      addSupplier,
      recordSupplierPayment,
      createPurchaseOrder,
      approvePurchaseOrder,
      receivePurchaseOrder,
      createOrder,
      transitionOrderStatus,
      refundPayment,
      openPosShift,
      closePosShift,
      addCustomer,
      adjustStoreCredit,
      addCoupon,
      toggleCoupon,
      issueCreditNote,
      addStaff,
      toggleRolePermission,
      markNotificationRead,
      markAllNotificationsRead,
      broadcastAnnouncement,
      updateSettings,
    }),
    [
      stores,
      categories,
      brands,
      products,
      inventory,
      transfers,
      movements,
      warehouses,
      suppliers,
      purchaseOrders,
      orders,
      posShifts,
      payments,
      customers,
      coupons,
      invoices,
      staff,
      roles,
      notifications,
      auditLogs,
      settings,
      toasts,
      dismissToast,
      notify,
      addStore,
      toggleStoreOpen,
      addProduct,
      toggleArchiveProduct,
      addCategory,
      addBrand,
      adjustStock,
      createTransfer,
      addWarehouse,
      addSupplier,
      recordSupplierPayment,
      createPurchaseOrder,
      approvePurchaseOrder,
      receivePurchaseOrder,
      createOrder,
      transitionOrderStatus,
      refundPayment,
      openPosShift,
      closePosShift,
      addCustomer,
      adjustStoreCredit,
      addCoupon,
      toggleCoupon,
      issueCreditNote,
      addStaff,
      toggleRolePermission,
      markNotificationRead,
      markAllNotificationsRead,
      broadcastAnnouncement,
      updateSettings,
    ]
  );

  return <PlatformContext.Provider value={value}>{children}</PlatformContext.Provider>;
}

export function usePlatform() {
  const ctx = useContext(PlatformContext);
  if (!ctx) {
    throw new Error('usePlatform must be used within PlatformProvider');
  }
  return ctx;
}
