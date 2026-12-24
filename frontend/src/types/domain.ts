export type RoleCode =
  | 'SUPER_ADMIN'
  | 'ORG_ADMIN'
  | 'STORE_OWNER'
  | 'STORE_MANAGER'
  | 'INVENTORY_MANAGER'
  | 'WAREHOUSE_MANAGER'
  | 'CASHIER'
  | 'SALES_EXECUTIVE'
  | 'ACCOUNTANT'
  | 'SUPPLIER'
  | 'CUSTOMER';

export type OrderStatus =
  | 'CREATED'
  | 'PENDING_PAYMENT'
  | 'PAYMENT_CONFIRMED'
  | 'PROCESSING'
  | 'READY_FOR_PICKUP'
  | 'SHIPPED'
  | 'DELIVERED'
  | 'CANCELLED'
  | 'RETURN_REQUESTED'
  | 'RETURNED'
  | 'REFUNDED';

export const ORDER_TRANSITIONS: Record<OrderStatus, OrderStatus[]> = {
  CREATED: ['PENDING_PAYMENT', 'PAYMENT_CONFIRMED', 'CANCELLED'],
  PENDING_PAYMENT: ['PAYMENT_CONFIRMED', 'CANCELLED'],
  PAYMENT_CONFIRMED: ['PROCESSING', 'CANCELLED', 'REFUNDED'],
  PROCESSING: ['READY_FOR_PICKUP', 'SHIPPED', 'CANCELLED'],
  READY_FOR_PICKUP: ['DELIVERED', 'CANCELLED'],
  SHIPPED: ['DELIVERED'],
  DELIVERED: ['RETURN_REQUESTED'],
  CANCELLED: ['REFUNDED'],
  RETURN_REQUESTED: ['RETURNED'],
  RETURNED: ['REFUNDED'],
  REFUNDED: [],
};

export interface StoreLocation {
  id: string;
  code: string;
  name: string;
  city: string;
  state: string;
  stateCode: string;
  gstin: string;
  phone: string;
  isOpen: boolean;
  allowNegativeStock: boolean;
  operatingHours: string;
  monthlyRevenue: number;
  stockUnits: number;
  staffCount: number;
  mapCoords: { x: number; y: number };
}

export interface CategoryNode {
  id: string;
  name: string;
  slug: string;
  parentId: string | null;
  hsnDefault: string;
  gstRate: number;
  productCount: number;
  stockSharePct: number;
  color: string;
  active: boolean;
}

export interface BrandItem {
  id: string;
  name: string;
  origin: string;
  productCount: number;
  active: boolean;
}

export interface ProductItem {
  id: string;
  sku: string;
  barcode: string;
  name: string;
  categoryId: string;
  categoryName: string;
  brand: string;
  unit: string;
  size: string;
  color: string;
  costPrice: number;
  retailPrice: number;
  wholesalePrice: number;
  gstRate: number;
  hsnCode: string;
  taxInclusive: boolean;
  batchTracked: boolean;
  serialTracked: boolean;
  expiryTracked: boolean;
  status: 'ACTIVE' | 'ARCHIVED';
  totalStock: number;
  minThreshold: number;
  monthlyUnitsSold: number;
  growthPct: number;
}

export interface InventoryRecord {
  id: string;
  productId: string;
  sku: string;
  productName: string;
  locationId: string;
  locationName: string;
  locationType: 'STORE' | 'WAREHOUSE';
  onHand: number;
  reserved: number;
  minThreshold: number;
  avgCost: number;
  batchNumber: string;
  expiryDate: string | null;
  lastUpdated: string;
}

export interface StockTransfer {
  id: string;
  transferNumber: string;
  fromLocation: string;
  toLocation: string;
  sku: string;
  productName: string;
  quantity: number;
  status: 'IN_TRANSIT' | 'RECEIVED' | 'PENDING';
  createdAt: string;
}

export interface StockMovement {
  id: string;
  sku: string;
  productName: string;
  locationName: string;
  type: 'STOCK_IN' | 'STOCK_OUT' | 'ADJUSTMENT' | 'RESERVE' | 'RELEASE' | 'TRANSFER';
  delta: number;
  balanceAfter: number;
  reference: string;
  actor: string;
  timestamp: string;
}

export interface WarehouseLocation {
  id: string;
  code: string;
  name: string;
  city: string;
  stateCode: string;
  capacityUnits: number;
  occupiedUnits: number;
  zones: number;
  bins: Array<{ code: string; zone: string; aisle: string; sku: string; qty: number }>;
  active: boolean;
}

export interface SupplierProfile {
  id: string;
  code: string;
  legalName: string;
  gstin: string;
  contactName: string;
  email: string;
  phone: string;
  city: string;
  kycStatus: 'VERIFIED' | 'PENDING';
  rating: number;
  onTimePct: number;
  outstandingBalance: number;
  suppliedSkus: string[];
}

export interface PurchaseOrder {
  id: string;
  poNumber: string;
  supplierId: string;
  supplierName: string;
  destinationName: string;
  status: 'PENDING' | 'CONFIRMED' | 'PARTIALLY_RECEIVED' | 'RECEIVED' | 'CANCELLED';
  items: Array<{ sku: string; name: string; orderedQty: number; receivedQty: number; unitCost: number }>;
  totalAmount: number;
  createdAt: string;
  expectedDate: string;
}

export interface OrderRecord {
  id: string;
  orderNumber: string;
  storeId: string;
  storeName: string;
  customerId: string;
  customerName: string;
  customerStateCode: string;
  channel: 'ONLINE' | 'POS';
  status: OrderStatus;
  items: Array<{ sku: string; name: string; qty: number; unitPrice: number; gstRate: number }>;
  subtotal: number;
  discountAmount: number;
  cgst: number;
  sgst: number;
  igst: number;
  grandTotal: number;
  paymentMethod: 'UPI' | 'CARD' | 'CASH' | 'NETBANKING';
  trackingNumber?: string;
  createdAt: string;
}

export interface PosShift {
  id: string;
  registerCode: string;
  storeId: string;
  storeName: string;
  cashierName: string;
  openingCash: number;
  cashSales: number;
  upiCardSales: number;
  countedCash: number | null;
  status: 'OPEN' | 'CLOSED';
  openedAt: string;
  closedAt?: string;
}

export interface PaymentTransaction {
  id: string;
  transactionRef: string;
  orderNumber: string;
  gateway: 'RAZORPAY' | 'STRIPE' | 'CASH';
  method: 'UPI' | 'CARD' | 'CASH' | 'NETBANKING';
  amount: number;
  status: 'CAPTURED' | 'PENDING' | 'FAILED' | 'REFUNDED';
  webhookVerified: boolean;
  idempotencyKey: string;
  createdAt: string;
}

export interface CustomerProfile {
  id: string;
  fullName: string;
  email: string;
  phone: string;
  segment: 'VIP' | 'LOYAL' | 'WHOLESALE' | 'NEW';
  membershipTier: 'PLATINUM' | 'GOLD' | 'SILVER';
  loyaltyPoints: number;
  storeCredit: number;
  totalSpent: number;
  ordersCount: number;
  stateCode: string;
  address: string;
}

export interface DiscountCoupon {
  id: string;
  code: string;
  title: string;
  type: 'PERCENTAGE' | 'FIXED' | 'BOGO';
  value: number;
  scope: 'GLOBAL' | 'STORE' | 'CATEGORY' | 'PRODUCT';
  minOrderAmount: number;
  usageCount: number;
  usageLimit: number;
  startsAt: string;
  expiresAt: string;
  active: boolean;
}

export interface GstInvoice {
  id: string;
  invoiceNumber: string;
  orderNumber: string;
  storeName: string;
  storeGstin: string;
  customerName: string;
  customerGstin?: string;
  supplyType: 'INTRA_STATE' | 'INTER_STATE';
  taxableValue: number;
  cgst: number;
  sgst: number;
  igst: number;
  grandTotal: number;
  noteType?: 'CREDIT_NOTE' | 'DEBIT_NOTE' | 'REFUND_INVOICE';
  issuedAt: string;
}

export interface StaffMember {
  id: string;
  employeeCode: string;
  fullName: string;
  email: string;
  role: RoleCode;
  assignedStores: string[];
  activeSessions: number;
  status: 'ACTIVE' | 'SUSPENDED';
}

export interface RoleDefinition {
  code: RoleCode;
  name: string;
  description: string;
  permissions: string[];
}

export interface NotificationItem {
  id: string;
  title: string;
  message: string;
  category: 'LOW_STOCK' | 'ORDER' | 'PAYMENT' | 'PURCHASE' | 'ANNOUNCEMENT';
  severity: 'INFO' | 'WARNING' | 'CRITICAL' | 'SUCCESS';
  read: boolean;
  timestamp: string;
}

export interface AuditLogEntry {
  id: string;
  actorEmailMasked: string;
  role: RoleCode;
  action: string;
  entityType: string;
  entityId: string;
  storeName: string;
  ipAddress: string;
  correlationId: string;
  timestamp: string;
  diffPayload: string;
}

export interface PlatformSettings {
  organizationName: string;
  defaultCurrency: string;
  defaultGstState: string;
  allowNegativeStockGlobal: boolean;
  autoReorderEnabled: boolean;
  reorderLeadDays: number;
  lowStockEmailAlerts: boolean;
  razorpayEnabled: boolean;
  razorpayKeyMasked: string;
  stripeEnabled: boolean;
  stripeKeyMasked: string;
  sessionTimeoutMinutes: number;
  enforceMfaForAdmins: boolean;
}
