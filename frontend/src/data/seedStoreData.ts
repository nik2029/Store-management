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
  PaymentTransaction,
  PlatformSettings,
  PosShift,
  ProductItem,
  PurchaseOrder,
  RoleDefinition,
  StaffMember,
  StockMovement,
  StockTransfer,
  StoreLocation,
  SupplierProfile,
  WarehouseLocation,
} from '../types/domain';

export const SEED_STORES: StoreLocation[] = [
  {
    id: 'st-mum',
    code: 'STR-MUM-01',
    name: 'Mumbai Warehouse & Flagship Store',
    city: 'Mumbai',
    state: 'Maharashtra',
    stateCode: '27',
    gstin: '27AABCS1429B1Z5',
    phone: '+91 22 4091 8800',
    isOpen: true,
    allowNegativeStock: false,
    operatingHours: '08:00 – 22:00 IST',
    monthlyRevenue: 8420000,
    stockUnits: 28540,
    staffCount: 24,
    mapCoords: { x: 64, y: 49 },
  },
  {
    id: 'st-del',
    code: 'STR-DEL-02',
    name: 'Delhi NCR Hub & Retail',
    city: 'New Delhi',
    state: 'Delhi',
    stateCode: '07',
    gstin: '07AABCS1429B1Z1',
    phone: '+91 11 4520 7700',
    isOpen: true,
    allowNegativeStock: false,
    operatingHours: '09:00 – 21:30 IST',
    monthlyRevenue: 6180000,
    stockUnits: 18760,
    staffCount: 18,
    mapCoords: { x: 67, y: 39 },
  },
  {
    id: 'st-blr',
    code: 'STR-BLR-03',
    name: 'Bangalore Tech Hub Store',
    city: 'Bengaluru',
    state: 'Karnataka',
    stateCode: '29',
    gstin: '29AABCS1429B1Z9',
    phone: '+91 80 4123 9900',
    isOpen: true,
    allowNegativeStock: false,
    operatingHours: '09:00 – 22:00 IST',
    monthlyRevenue: 5120000,
    stockUnits: 16340,
    staffCount: 16,
    mapCoords: { x: 66, y: 54 },
  },
  {
    id: 'st-chn',
    code: 'STR-CHN-04',
    name: 'Chennai Port Fulfillment Store',
    city: 'Chennai',
    state: 'Tamil Nadu',
    stateCode: '33',
    gstin: '33AABCS1429B1Z2',
    phone: '+91 44 2815 4400',
    isOpen: true,
    allowNegativeStock: false,
    operatingHours: '08:30 – 21:00 IST',
    monthlyRevenue: 2940000,
    stockUnits: 12980,
    staffCount: 12,
    mapCoords: { x: 69, y: 56 },
  },
  {
    id: 'st-kol',
    code: 'STR-KOL-05',
    name: 'Kolkata East Distribution Store',
    city: 'Kolkata',
    state: 'West Bengal',
    stateCode: '19',
    gstin: '19AABCS1429B1Z7',
    phone: '+91 33 4018 6600',
    isOpen: true,
    allowNegativeStock: false,
    operatingHours: '09:00 – 21:00 IST',
    monthlyRevenue: 2140000,
    stockUnits: 11922,
    staffCount: 11,
    mapCoords: { x: 74, y: 45 },
  },
];

export const SEED_CATEGORIES: CategoryNode[] = [
  { id: 'cat-const', name: 'Construction Materials', slug: 'construction-materials', parentId: null, hsnDefault: '2523', gstRate: 28, productCount: 412, stockSharePct: 45.6, color: '#6366f1', active: true },
  { id: 'cat-hard', name: 'Hardware', slug: 'hardware', parentId: null, hsnDefault: '7318', gstRate: 18, productCount: 318, stockSharePct: 22.3, color: '#7c3aed', active: true },
  { id: 'cat-elec', name: 'Electrical', slug: 'electrical', parentId: null, hsnDefault: '8536', gstRate: 18, productCount: 224, stockSharePct: 15.8, color: '#f43f5e', active: true },
  { id: 'cat-plumb', name: 'Plumbing', slug: 'plumbing', parentId: null, hsnDefault: '3917', gstRate: 18, productCount: 168, stockSharePct: 10.2, color: '#f59e0b', active: true },
  { id: 'cat-other', name: 'Safety & Others', slug: 'safety-others', parentId: null, hsnDefault: '6506', gstRate: 12, productCount: 124, stockSharePct: 6.1, color: '#10b981', active: true },
  { id: 'cat-fasteners', name: 'Industrial Fasteners', slug: 'industrial-fasteners', parentId: 'cat-hard', hsnDefault: '7318', gstRate: 18, productCount: 95, stockSharePct: 0, color: '#8b5cf6', active: true },
];

export const SEED_BRANDS: BrandItem[] = [
  { id: 'br-1', name: 'UltraTech Pro', origin: 'India', productCount: 142, active: true },
  { id: 'br-2', name: 'Tata Structura', origin: 'India', productCount: 118, active: true },
  { id: 'br-3', name: 'Astral Pipes', origin: 'India', productCount: 96, active: true },
  { id: 'br-4', name: 'Bosch Industrial', origin: 'Germany', productCount: 84, active: true },
  { id: 'br-5', name: 'Karam Safety', origin: 'India', productCount: 62, active: true },
];

export const SEED_PRODUCTS: ProductItem[] = [
  {
    id: 'prd-1', sku: 'CEM-BAG-50', barcode: '8901425001122', name: 'Cement Bag 50kg',
    categoryId: 'cat-const', categoryName: 'Construction Materials', brand: 'UltraTech Pro',
    unit: 'Bag', size: '50 kg', color: 'Grey', costPrice: 335, retailPrice: 410, wholesalePrice: 375,
    gstRate: 28, hsnCode: '25232910', taxInclusive: true, batchTracked: true, serialTracked: false, expiryTracked: true,
    status: 'ACTIVE', totalStock: 18420, minThreshold: 100, monthlyUnitsSold: 12430, growthPct: 18.6,
  },
  {
    id: 'prd-2', sku: 'STL-REB-12', barcode: '8901425002244', name: 'Steel Rebar 12mm',
    categoryId: 'cat-const', categoryName: 'Construction Materials', brand: 'Tata Structura',
    unit: 'Piece', size: '12mm x 12m', color: 'Metallic', costPrice: 610, retailPrice: 745, wholesalePrice: 690,
    gstRate: 18, hsnCode: '72142090', taxInclusive: false, batchTracked: true, serialTracked: false, expiryTracked: false,
    status: 'ACTIVE', totalStock: 14950, minThreshold: 200, monthlyUnitsSold: 9875, growthPct: 14.3,
  },
  {
    id: 'prd-3', sku: 'BRK-RED-01', barcode: '8901425003366', name: 'Bricks (Red)',
    categoryId: 'cat-const', categoryName: 'Construction Materials', brand: 'UltraTech Pro',
    unit: 'Unit', size: '230x110x75mm', color: 'Terracotta', costPrice: 8.5, retailPrice: 12, wholesalePrice: 10,
    gstRate: 12, hsnCode: '69041000', taxInclusive: true, batchTracked: false, serialTracked: false, expiryTracked: false,
    status: 'ACTIVE', totalStock: 34200, minThreshold: 1500, monthlyUnitsSold: 8921, growthPct: 12.7,
  },
  {
    id: 'prd-4', sku: 'PLY-18MM-84', barcode: '8901425004488', name: 'Plywood 18mm',
    categoryId: 'cat-const', categoryName: 'Construction Materials', brand: 'UltraTech Pro',
    unit: 'Sheet', size: '8x4 ft', color: 'Natural Oak', costPrice: 1620, retailPrice: 2150, wholesalePrice: 1890,
    gstRate: 18, hsnCode: '44123310', taxInclusive: true, batchTracked: true, serialTracked: false, expiryTracked: false,
    status: 'ACTIVE', totalStock: 8650, minThreshold: 120, monthlyUnitsSold: 6540, growthPct: 9.8,
  },
  {
    id: 'prd-5', sku: 'PNT-BKT-20L', barcode: '8901425005500', name: 'Paint Bucket 20L',
    categoryId: 'cat-other', categoryName: 'Safety & Others', brand: 'UltraTech Pro',
    unit: 'Bucket', size: '20 L', color: 'Pure White', costPrice: 2850, retailPrice: 3690, wholesalePrice: 3250,
    gstRate: 18, hsnCode: '32091090', taxInclusive: true, batchTracked: true, serialTracked: false, expiryTracked: true,
    status: 'ACTIVE', totalStock: 6120, minThreshold: 80, monthlyUnitsSold: 5230, growthPct: 7.1,
  },
  {
    id: 'prd-6', sku: 'BLT-SS-M8', barcode: '8901425006611', name: 'Stainless Steel Bolt M8',
    categoryId: 'cat-hard', categoryName: 'Hardware', brand: 'Bosch Industrial',
    unit: 'Box', size: 'M8 x 40mm', color: 'Silver', costPrice: 180, retailPrice: 265, wholesalePrice: 220,
    gstRate: 18, hsnCode: '73181500', taxInclusive: false, batchTracked: true, serialTracked: false, expiryTracked: false,
    status: 'ACTIVE', totalStock: 12, minThreshold: 50, monthlyUnitsSold: 3120, growthPct: 6.4,
  },
  {
    id: 'prd-7', sku: 'PVC-PIP-2IN', barcode: '8901425007722', name: 'PVC Pipe 2 Inch',
    categoryId: 'cat-plumb', categoryName: 'Plumbing', brand: 'Astral Pipes',
    unit: 'Length', size: '2 in x 3m', color: 'White', costPrice: 290, retailPrice: 385, wholesalePrice: 340,
    gstRate: 18, hsnCode: '39172390', taxInclusive: true, batchTracked: true, serialTracked: false, expiryTracked: false,
    status: 'ACTIVE', totalStock: 18, minThreshold: 80, monthlyUnitsSold: 2840, growthPct: 5.2,
  },
  {
    id: 'prd-8', sku: 'HLM-SAF-BLU', barcode: '8901425008833', name: 'Safety Helmet - Blue',
    categoryId: 'cat-other', categoryName: 'Safety & Others', brand: 'Karam Safety',
    unit: 'Unit', size: 'Standard', color: 'Blue', costPrice: 210, retailPrice: 340, wholesalePrice: 275,
    gstRate: 18, hsnCode: '65061010', taxInclusive: true, batchTracked: false, serialTracked: true, expiryTracked: true,
    status: 'ACTIVE', totalStock: 7, minThreshold: 30, monthlyUnitsSold: 1940, growthPct: 4.5,
  },
];

export const SEED_INVENTORY: InventoryRecord[] = [
  { id: 'inv-1', productId: 'prd-6', sku: 'BLT-SS-M8', productName: 'Stainless Steel Bolt M8', locationId: 'wh-a', locationName: 'Warehouse A (Mumbai)', locationType: 'WAREHOUSE', onHand: 12, reserved: 0, minThreshold: 50, avgCost: 180, batchNumber: 'BCH-2026-08', expiryDate: null, lastUpdated: '2026-12-23T09:15:00Z' },
  { id: 'inv-2', productId: 'prd-7', sku: 'PVC-PIP-2IN', productName: 'PVC Pipe 2 Inch', locationId: 'wh-b', locationName: 'Warehouse B (Delhi)', locationType: 'WAREHOUSE', onHand: 18, reserved: 0, minThreshold: 80, avgCost: 290, batchNumber: 'BCH-2026-11', expiryDate: null, lastUpdated: '2026-12-23T09:42:00Z' },
  { id: 'inv-3', productId: 'prd-1', sku: 'CEM-BAG-50', productName: 'Cement Bag 50kg', locationId: 'wh-a', locationName: 'Warehouse A (Mumbai)', locationType: 'WAREHOUSE', onHand: 25, reserved: 0, minThreshold: 100, avgCost: 335, batchNumber: 'CEM-0526-A', expiryDate: '2027-03-15', lastUpdated: '2026-12-23T10:10:00Z' },
  { id: 'inv-4', productId: 'prd-8', sku: 'HLM-SAF-BLU', productName: 'Safety Helmet - Blue', locationId: 'wh-c', locationName: 'Warehouse C (Bangalore)', locationType: 'WAREHOUSE', onHand: 7, reserved: 0, minThreshold: 30, avgCost: 210, batchNumber: 'SAF-2026-04', expiryDate: '2029-04-01', lastUpdated: '2026-12-23T10:20:00Z' },
  { id: 'inv-5', productId: 'prd-1', sku: 'CEM-BAG-50', productName: 'Cement Bag 50kg', locationId: 'st-mum', locationName: 'Mumbai Warehouse & Flagship Store', locationType: 'STORE', onHand: 8420, reserved: 210, minThreshold: 500, avgCost: 335, batchNumber: 'CEM-0526-B', expiryDate: '2027-04-20', lastUpdated: '2026-12-23T10:25:00Z' },
  { id: 'inv-6', productId: 'prd-2', sku: 'STL-REB-12', productName: 'Steel Rebar 12mm', locationId: 'st-del', locationName: 'Delhi NCR Hub & Retail', locationType: 'STORE', onHand: 6420, reserved: 180, minThreshold: 400, avgCost: 610, batchNumber: 'STL-2026-19', expiryDate: null, lastUpdated: '2026-12-23T10:30:00Z' },
  { id: 'inv-7', productId: 'prd-4', sku: 'PLY-18MM-84', productName: 'Plywood 18mm', locationId: 'st-blr', locationName: 'Bangalore Tech Hub Store', locationType: 'STORE', onHand: 4280, reserved: 95, minThreshold: 200, avgCost: 1620, batchNumber: 'PLY-2026-07', expiryDate: null, lastUpdated: '2026-12-23T10:35:00Z' },
  { id: 'inv-8', productId: 'prd-5', sku: 'PNT-BKT-20L', productName: 'Paint Bucket 20L', locationId: 'st-chn', locationName: 'Chennai Port Fulfillment Store', locationType: 'STORE', onHand: 3180, reserved: 40, minThreshold: 150, avgCost: 2850, batchNumber: 'PNT-2026-22', expiryDate: '2028-01-30', lastUpdated: '2026-12-23T10:40:00Z' },
];

export const SEED_TRANSFERS: StockTransfer[] = [
  { id: 'tr-1', transferNumber: 'TRF-2026-089', fromLocation: 'Delhi NCR Hub', toLocation: 'Bangalore Tech Hub', sku: 'STL-REB-12', productName: 'Steel Rebar 12mm', quantity: 450, status: 'IN_TRANSIT', createdAt: '25 min ago' },
  { id: 'tr-2', transferNumber: 'TRF-2026-088', fromLocation: 'Mumbai Warehouse', toLocation: 'Chennai Port Store', sku: 'CEM-BAG-50', productName: 'Cement Bag 50kg', quantity: 1200, status: 'RECEIVED', createdAt: '3 hours ago' },
  { id: 'tr-3', transferNumber: 'TRF-2026-087', fromLocation: 'Kolkata East Store', toLocation: 'Delhi NCR Hub', sku: 'PLY-18MM-84', productName: 'Plywood 18mm', quantity: 180, status: 'PENDING', createdAt: 'Yesterday' },
];

export const SEED_MOVEMENTS: StockMovement[] = [
  { id: 'mv-1', sku: 'CEM-BAG-50', productName: 'Cement Bag 50kg', locationName: 'Mumbai Warehouse', type: 'STOCK_IN', delta: 1500, balanceAfter: 8420, reference: 'GRN-2026-412', actor: 'r.sharma@storesphere.io', timestamp: '2026-12-23 19:50' },
  { id: 'mv-2', sku: 'STL-REB-12', productName: 'Steel Rebar 12mm', locationName: 'Delhi NCR Hub', type: 'TRANSFER', delta: -450, balanceAfter: 6420, reference: 'TRF-2026-089', actor: 'a.verma@storesphere.io', timestamp: '2026-12-23 19:35' },
  { id: 'mv-3', sku: 'BLT-SS-M8', productName: 'Stainless Steel Bolt M8', locationName: 'Warehouse A', type: 'STOCK_OUT', delta: -38, balanceAfter: 12, reference: 'ORD-2026-9941', actor: 'pos-mum-01', timestamp: '2026-12-23 19:10' },
  { id: 'mv-4', sku: 'PNT-BKT-20L', productName: 'Paint Bucket 20L', locationName: 'Chennai Store', type: 'RESERVE', delta: -40, balanceAfter: 3140, reference: 'ORD-2026-9945', actor: 'checkout-saga', timestamp: '2026-12-23 18:45' },
];

export const SEED_WAREHOUSES: WarehouseLocation[] = [
  {
    id: 'wh-a', code: 'WH-MUM-A', name: 'Warehouse A (Bhiwandi Mega Hub)', city: 'Mumbai', stateCode: '27',
    capacityUnits: 50000, occupiedUnits: 38420, zones: 6, active: true,
    bins: [
      { code: 'A-01-R2', zone: 'Heavy Bulk', aisle: 'Aisle 01', sku: 'CEM-BAG-50', qty: 8420 },
      { code: 'A-04-R1', zone: 'Fasteners', aisle: 'Aisle 04', sku: 'BLT-SS-M8', qty: 12 },
    ],
  },
  {
    id: 'wh-b', code: 'WH-DEL-B', name: 'Warehouse B (Gurgaon Logistics Park)', city: 'Delhi NCR', stateCode: '07',
    capacityUnits: 40000, occupiedUnits: 27900, zones: 5, active: true,
    bins: [
      { code: 'B-02-R4', zone: 'Plumbing', aisle: 'Aisle 02', sku: 'PVC-PIP-2IN', qty: 18 },
      { code: 'B-05-R1', zone: 'Steel Yard', aisle: 'Aisle 05', sku: 'STL-REB-12', qty: 6420 },
    ],
  },
  {
    id: 'wh-c', code: 'WH-BLR-C', name: 'Warehouse C (Peenya Fulfillment)', city: 'Bengaluru', stateCode: '29',
    capacityUnits: 35000, occupiedUnits: 21450, zones: 4, active: true,
    bins: [
      { code: 'C-01-R3', zone: 'Timber', aisle: 'Aisle 01', sku: 'PLY-18MM-84', qty: 4280 },
      { code: 'C-03-R2', zone: 'PPE Safety', aisle: 'Aisle 03', sku: 'HLM-SAF-BLU', qty: 7 },
    ],
  },
];

export const SEED_SUPPLIERS: SupplierProfile[] = [
  { id: 'sup-1', code: 'SUP-ULT-01', legalName: 'UltraTech Industrial Distributors Pvt Ltd', gstin: '27AAACU4521K1Z8', contactName: 'Vikram Deshmukh', email: 'dispatch@ultratechdist.in', phone: '+91 98201 44110', city: 'Mumbai', kycStatus: 'VERIFIED', rating: 4.8, onTimePct: 96.4, outstandingBalance: 485000, suppliedSkus: ['CEM-BAG-50', 'BRK-RED-01'] },
  { id: 'sup-2', code: 'SUP-TAT-02', legalName: 'Tata Steel Infra Supply Corp', gstin: '20AAACT2727Q1ZW', contactName: 'Ananya Chatterjee', email: 'orders@tatasteelsupply.in', phone: '+91 98300 77221', city: 'Jamshedpur', kycStatus: 'VERIFIED', rating: 4.9, onTimePct: 98.1, outstandingBalance: 720000, suppliedSkus: ['STL-REB-12'] },
  { id: 'sup-3', code: 'SUP-AST-03', legalName: 'Astral Poly Technik Wholesalers', gstin: '24AAACA6618L1Z3', contactName: 'Rohan Patel', email: 'b2b@astralpipes.in', phone: '+91 98250 33112', city: 'Ahmedabad', kycStatus: 'VERIFIED', rating: 4.6, onTimePct: 92.8, outstandingBalance: 164000, suppliedSkus: ['PVC-PIP-2IN'] },
  { id: 'sup-4', code: 'SUP-KRM-04', legalName: 'Karam Safety & Fasteners India', gstin: '09AAACK9012M1Z4', contactName: 'Neha Kapoor', email: 'supply@karamsafety.in', phone: '+91 98111 65430', city: 'Noida', kycStatus: 'PENDING', rating: 4.4, onTimePct: 89.5, outstandingBalance: 92500, suppliedSkus: ['BLT-SS-M8', 'HLM-SAF-BLU'] },
];

export const SEED_PURCHASE_ORDERS: PurchaseOrder[] = [
  {
    id: 'po-1025', poNumber: 'PO-1025', supplierId: 'sup-1', supplierName: 'UltraTech Industrial Distributors Pvt Ltd',
    destinationName: 'Mumbai Warehouse', status: 'PENDING',
    items: [{ sku: 'CEM-BAG-50', name: 'Cement Bag 50kg', orderedQty: 2500, receivedQty: 0, unitCost: 335 }],
    totalAmount: 837500, createdAt: '10 min ago', expectedDate: '2026-12-27',
  },
  {
    id: 'po-1024', poNumber: 'PO-1024', supplierId: 'sup-2', supplierName: 'Tata Steel Infra Supply Corp',
    destinationName: 'Delhi NCR Hub', status: 'CONFIRMED',
    items: [{ sku: 'STL-REB-12', name: 'Steel Rebar 12mm', orderedQty: 1200, receivedQty: 0, unitCost: 610 }],
    totalAmount: 732000, createdAt: '2 hours ago', expectedDate: '2026-12-26',
  },
  {
    id: 'po-1023', poNumber: 'PO-1023', supplierId: 'sup-3', supplierName: 'Astral Poly Technik Wholesalers',
    destinationName: 'Warehouse B (Delhi)', status: 'PARTIALLY_RECEIVED',
    items: [{ sku: 'PVC-PIP-2IN', name: 'PVC Pipe 2 Inch', orderedQty: 600, receivedQty: 350, unitCost: 290 }],
    totalAmount: 174000, createdAt: 'Yesterday', expectedDate: '2026-12-24',
  },
  {
    id: 'po-1022', poNumber: 'PO-1022', supplierId: 'sup-4', supplierName: 'Karam Safety & Fasteners India',
    destinationName: 'Warehouse A (Mumbai)', status: 'RECEIVED',
    items: [{ sku: 'BLT-SS-M8', name: 'Stainless Steel Bolt M8', orderedQty: 500, receivedQty: 500, unitCost: 180 }],
    totalAmount: 90000, createdAt: '2 days ago', expectedDate: '2026-12-22',
  },
];

export const SEED_ORDERS: OrderRecord[] = [
  {
    id: 'ord-1', orderNumber: 'ORD-2026-9945', storeId: 'st-mum', storeName: 'Mumbai Warehouse & Flagship Store',
    customerId: 'cus-1', customerName: 'Apex Builders & Infra LLP', customerStateCode: '27', channel: 'ONLINE',
    status: 'PAYMENT_CONFIRMED',
    items: [{ sku: 'CEM-BAG-50', name: 'Cement Bag 50kg', qty: 120, unitPrice: 410, gstRate: 28 }],
    subtotal: 49200, discountAmount: 2460, cgst: 6543.6, sgst: 6543.6, igst: 0, grandTotal: 59827.2,
    paymentMethod: 'UPI', createdAt: '2026-12-23 19:20',
  },
  {
    id: 'ord-2', orderNumber: 'ORD-2026-9944', storeId: 'st-del', storeName: 'Delhi NCR Hub & Retail',
    customerId: 'cus-2', customerName: 'Metro Interiors Pvt Ltd', customerStateCode: '29', channel: 'ONLINE',
    status: 'SHIPPED',
    items: [{ sku: 'STL-REB-12', name: 'Steel Rebar 12mm', qty: 80, unitPrice: 745, gstRate: 18 }],
    subtotal: 59600, discountAmount: 0, cgst: 0, sgst: 0, igst: 10728, grandTotal: 70328,
    paymentMethod: 'CARD', trackingNumber: 'AWB-DLV-882410', createdAt: '2026-12-23 17:45',
  },
  {
    id: 'ord-3', orderNumber: 'ORD-2026-9943', storeId: 'st-blr', storeName: 'Bangalore Tech Hub Store',
    customerId: 'cus-3', customerName: 'Rakesh Nair', customerStateCode: '29', channel: 'POS',
    status: 'DELIVERED',
    items: [{ sku: 'PNT-BKT-20L', name: 'Paint Bucket 20L', qty: 6, unitPrice: 3690, gstRate: 18 }],
    subtotal: 22140, discountAmount: 1000, cgst: 1902.6, sgst: 1902.6, igst: 0, grandTotal: 24945.2,
    paymentMethod: 'CASH', createdAt: '2026-12-23 15:12',
  },
  {
    id: 'ord-4', orderNumber: 'ORD-2026-9942', storeId: 'st-mum', storeName: 'Mumbai Warehouse & Flagship Store',
    customerId: 'cus-4', customerName: 'Zenith Contractors', customerStateCode: '27', channel: 'ONLINE',
    status: 'PENDING_PAYMENT',
    items: [{ sku: 'PLY-18MM-84', name: 'Plywood 18mm', qty: 30, unitPrice: 2150, gstRate: 18 }],
    subtotal: 64500, discountAmount: 0, cgst: 5805, sgst: 5805, igst: 0, grandTotal: 76110,
    paymentMethod: 'NETBANKING', createdAt: '2026-12-23 14:30',
  },
];

export const SEED_POS_SHIFTS: PosShift[] = [
  { id: 'sh-1', registerCode: 'POS-MUM-01', storeId: 'st-mum', storeName: 'Mumbai Warehouse & Flagship Store', cashierName: 'Priya Menon', openingCash: 15000, cashSales: 48200, upiCardSales: 112400, countedCash: null, status: 'OPEN', openedAt: '2026-12-23 09:00' },
  { id: 'sh-2', registerCode: 'POS-BLR-01', storeId: 'st-blr', storeName: 'Bangalore Tech Hub Store', cashierName: 'Karthik Rao', openingCash: 10000, cashSales: 24945, upiCardSales: 68500, countedCash: 34945, status: 'CLOSED', openedAt: '2026-12-22 09:00', closedAt: '2026-12-22 21:30' },
];

export const SEED_PAYMENTS: PaymentTransaction[] = [
  { id: 'pay-1', transactionRef: 'rzp_pay_P89aQ12x', orderNumber: 'ORD-2026-9945', gateway: 'RAZORPAY', method: 'UPI', amount: 59827.2, status: 'CAPTURED', webhookVerified: true, idempotencyKey: 'idem-9945-a1b2', createdAt: '2026-12-23 19:21' },
  { id: 'pay-2', transactionRef: 'pi_3QxL982KlmN', orderNumber: 'ORD-2026-9944', gateway: 'STRIPE', method: 'CARD', amount: 70328, status: 'CAPTURED', webhookVerified: true, idempotencyKey: 'idem-9944-c3d4', createdAt: '2026-12-23 17:46' },
  { id: 'pay-3', transactionRef: 'CASH-POS-9943', orderNumber: 'ORD-2026-9943', gateway: 'CASH', method: 'CASH', amount: 24945.2, status: 'CAPTURED', webhookVerified: true, idempotencyKey: 'idem-9943-e5f6', createdAt: '2026-12-23 15:13' },
  { id: 'pay-4', transactionRef: 'rzp_order_P89Pending', orderNumber: 'ORD-2026-9942', gateway: 'RAZORPAY', method: 'NETBANKING', amount: 76110, status: 'PENDING', webhookVerified: false, idempotencyKey: 'idem-9942-g7h8', createdAt: '2026-12-23 14:31' },
];

export const SEED_CUSTOMERS: CustomerProfile[] = [
  { id: 'cus-1', fullName: 'Apex Builders & Infra LLP', email: 'procurement@apexbuilders.in', phone: '+91 98204 51200', segment: 'VIP', membershipTier: 'PLATINUM', loyaltyPoints: 18420, storeCredit: 25000, totalSpent: 4820000, ordersCount: 42, stateCode: '27', address: 'Plot 44, MIDC Andheri East, Mumbai 400093' },
  { id: 'cus-2', fullName: 'Metro Interiors Pvt Ltd', email: 'accounts@metrointeriors.in', phone: '+91 98451 22310', segment: 'WHOLESALE', membershipTier: 'GOLD', loyaltyPoints: 9450, storeCredit: 12000, totalSpent: 2140000, ordersCount: 19, stateCode: '29', address: '80 Feet Road, Indiranagar, Bengaluru 560038' },
  { id: 'cus-3', fullName: 'Rakesh Nair', email: 'rakesh.nair@gmail.com', phone: '+91 99001 87412', segment: 'LOYAL', membershipTier: 'SILVER', loyaltyPoints: 1280, storeCredit: 500, totalSpent: 145000, ordersCount: 7, stateCode: '29', address: '12th Main, Jayanagar, Bengaluru 560041' },
  { id: 'cus-4', fullName: 'Zenith Contractors', email: 'buying@zenithcontractors.in', phone: '+91 98192 44001', segment: 'NEW', membershipTier: 'SILVER', loyaltyPoints: 420, storeCredit: 0, totalSpent: 76110, ordersCount: 1, stateCode: '27', address: 'BKC Wing C, Bandra East, Mumbai 400051' },
];

export const SEED_COUPONS: DiscountCoupon[] = [
  { id: 'cpn-1', code: 'BULK5', title: '5% Bulk Cement & Steel Order Discount', type: 'PERCENTAGE', value: 5, scope: 'CATEGORY', minOrderAmount: 25000, usageCount: 48, usageLimit: 200, startsAt: '2026-12-01', expiresAt: '2027-01-31', active: true },
  { id: 'cpn-2', code: 'WELCOME1000', title: '₹1,000 Off First B2B Order', type: 'FIXED', value: 1000, scope: 'GLOBAL', minOrderAmount: 15000, usageCount: 112, usageLimit: 500, startsAt: '2026-11-01', expiresAt: '2027-03-31', active: true },
  { id: 'cpn-3', code: 'SAFETYBOGO', title: 'Buy 1 Get 1 on Safety Helmets', type: 'BOGO', value: 100, scope: 'PRODUCT', minOrderAmount: 500, usageCount: 19, usageLimit: 100, startsAt: '2026-12-10', expiresAt: '2027-01-15', active: true },
];

export const SEED_INVOICES: GstInvoice[] = [
  { id: 'inv-doc-1', invoiceNumber: 'INV-FY26-00945', orderNumber: 'ORD-2026-9945', storeName: 'Mumbai Warehouse & Flagship Store', storeGstin: '27AABCS1429B1Z5', customerName: 'Apex Builders & Infra LLP', customerGstin: '27AAACA8821B1Z2', supplyType: 'INTRA_STATE', taxableValue: 46740, cgst: 6543.6, sgst: 6543.6, igst: 0, grandTotal: 59827.2, issuedAt: '2026-12-23' },
  { id: 'inv-doc-2', invoiceNumber: 'INV-FY26-00944', orderNumber: 'ORD-2026-9944', storeName: 'Delhi NCR Hub & Retail', storeGstin: '07AABCS1429B1Z1', customerName: 'Metro Interiors Pvt Ltd', customerGstin: '29AAACM1122K1Z9', supplyType: 'INTER_STATE', taxableValue: 59600, cgst: 0, sgst: 0, igst: 10728, grandTotal: 70328, issuedAt: '2026-12-23' },
  { id: 'inv-doc-3', invoiceNumber: 'CN-FY26-00081', orderNumber: 'ORD-2026-9890', storeName: 'Bangalore Tech Hub Store', storeGstin: '29AABCS1429B1Z9', customerName: 'Rakesh Nair', supplyType: 'INTRA_STATE', taxableValue: 3100, cgst: 279, sgst: 279, igst: 0, grandTotal: 3658, noteType: 'CREDIT_NOTE', issuedAt: '2026-12-21' },
];

export const SEED_STAFF: StaffMember[] = [
  { id: 'stf-1', employeeCode: 'EMP-001', fullName: 'Admin User', email: 'admin@storesphere.io', role: 'SUPER_ADMIN', assignedStores: ['All Stores'], activeSessions: 2, status: 'ACTIVE' },
  { id: 'stf-2', employeeCode: 'EMP-014', fullName: 'Rohan Sharma', email: 'r.sharma@storesphere.io', role: 'STORE_MANAGER', assignedStores: ['Mumbai Warehouse & Flagship Store'], activeSessions: 1, status: 'ACTIVE' },
  { id: 'stf-3', employeeCode: 'EMP-022', fullName: 'Ananya Verma', email: 'a.verma@storesphere.io', role: 'INVENTORY_MANAGER', assignedStores: ['Delhi NCR Hub & Retail', 'Warehouse B (Gurgaon Logistics Park)'], activeSessions: 1, status: 'ACTIVE' },
  { id: 'stf-4', employeeCode: 'EMP-038', fullName: 'Priya Menon', email: 'p.menon@storesphere.io', role: 'CASHIER', assignedStores: ['Mumbai Warehouse & Flagship Store'], activeSessions: 1, status: 'ACTIVE' },
  { id: 'stf-5', employeeCode: 'EMP-041', fullName: 'Siddharth Iyer', email: 's.iyer@storesphere.io', role: 'ACCOUNTANT', assignedStores: ['All Stores'], activeSessions: 1, status: 'ACTIVE' },
];

export const SEED_ROLES: RoleDefinition[] = [
  { code: 'SUPER_ADMIN', name: 'Super Admin', description: 'Unrestricted platform, organization, RBAC, and audit access', permissions: ['ORG_MANAGE', 'USER_WRITE', 'ROLE_MANAGE', 'STORE_WRITE', 'PRODUCT_WRITE', 'INVENTORY_ADJUST', 'PURCHASE_APPROVE', 'ORDER_TRANSITION', 'PAYMENT_REFUND', 'INVOICE_ADJUST', 'REPORT_EXPORT', 'AUDIT_READ'] },
  { code: 'ORG_ADMIN', name: 'Organization Admin', description: 'Manage all stores, warehouses, staff, and financial reports within organization', permissions: ['USER_WRITE', 'STORE_WRITE', 'PRODUCT_WRITE', 'INVENTORY_ADJUST', 'PURCHASE_APPROVE', 'ORDER_TRANSITION', 'REPORT_EXPORT'] },
  { code: 'STORE_OWNER', name: 'Store Owner', description: 'Full ownership over assigned stores, P&L, and approvals', permissions: ['STORE_LIFECYCLE', 'PRODUCT_WRITE', 'INVENTORY_ADJUST', 'PURCHASE_APPROVE', 'ORDER_TRANSITION', 'PAYMENT_REFUND', 'REPORT_EXPORT'] },
  { code: 'STORE_MANAGER', name: 'Store Manager', description: 'Daily store operations, PO creation, transfers, and order fulfillment', permissions: ['STORE_READ', 'PRODUCT_WRITE', 'INVENTORY_ADJUST', 'PURCHASE_CREATE', 'ORDER_TRANSITION', 'POS_SHIFT_MANAGE'] },
  { code: 'INVENTORY_MANAGER', name: 'Inventory Manager', description: 'Stock-in/out, adjustments, batch/expiry, reconciliations, and transfers', permissions: ['INVENTORY_READ', 'INVENTORY_ADJUST', 'INVENTORY_TRANSFER', 'GRN_RECEIVE', 'PRODUCT_READ'] },
  { code: 'WAREHOUSE_MANAGER', name: 'Warehouse Manager', description: 'Bin/zone management, putaway, picking, and store stock allocations', permissions: ['WAREHOUSE_MANAGE', 'INVENTORY_TRANSFER', 'GRN_RECEIVE'] },
  { code: 'CASHIER', name: 'Cashier', description: 'POS checkout, cash register shift open/close, and cash reconciliation', permissions: ['POS_BILLING', 'POS_SHIFT_MANAGE', 'CUSTOMER_READ', 'INVOICE_READ'] },
  { code: 'SALES_EXECUTIVE', name: 'Sales Executive', description: 'Create customer orders, apply capped discounts, and manage quotes', permissions: ['ORDER_CREATE', 'ORDER_READ', 'CUSTOMER_WRITE', 'PRODUCT_READ'] },
  { code: 'ACCOUNTANT', name: 'Accountant', description: 'GST invoices, credit/debit notes, supplier settlements, and tax reports', permissions: ['INVOICE_READ', 'INVOICE_ADJUST', 'PAYMENT_REFUND', 'REPORT_EXPORT'] },
  { code: 'SUPPLIER', name: 'Supplier', description: 'Supplier portal access for confirmed POs, ASNs, and payment status', permissions: ['PURCHASE_CREATE', 'PRODUCT_READ'] },
  { code: 'CUSTOMER', name: 'Customer', description: 'Storefront ordering, address book, loyalty points, and invoices', permissions: ['ORDER_CREATE', 'ORDER_READ', 'CUSTOMER_READ', 'INVOICE_READ'] },
];

export const SEED_NOTIFICATIONS: NotificationItem[] = [
  { id: 'ntf-1', title: 'Critical Low Stock Alert', message: 'Safety Helmet - Blue (HLM-SAF-BLU) dropped to 7 units in Warehouse C (Min: 30).', category: 'LOW_STOCK', severity: 'CRITICAL', read: false, timestamp: '5 min ago' },
  { id: 'ntf-2', title: 'Purchase Order Created', message: 'PO #PO-1025 for 2,500 Cement Bags created for Mumbai Warehouse.', category: 'PURCHASE', severity: 'INFO', read: false, timestamp: '10 min ago' },
  { id: 'ntf-3', title: 'Payment Captured via Razorpay UPI', message: 'Order ORD-2026-9945 settled (₹59,827.20) with verified HMAC webhook.', category: 'PAYMENT', severity: 'SUCCESS', read: false, timestamp: '18 min ago' },
  { id: 'ntf-4', title: 'Stock Transfer Dispatched', message: 'Transfer TRF-2026-089 (450 Steel Rebar 12mm) from Delhi to Bangalore is in transit.', category: 'ORDER', severity: 'INFO', read: true, timestamp: '25 min ago' },
];

export const SEED_AUDIT_LOGS: AuditLogEntry[] = [
  { id: 'aud-1', actorEmailMasked: 'r***a@storesphere.io', role: 'STORE_MANAGER', action: 'PURCHASE_ORDER_CREATED', entityType: 'PurchaseOrder', entityId: 'PO-1025', storeName: 'Mumbai Warehouse & Flagship Store', ipAddress: '103.21.44.18', correlationId: 'c8f1a2b3-1901-44da-8a11-009128ab', timestamp: '2026-12-23 20:10:12 UTC', diffPayload: '{"status":{"before":null,"after":"PENDING"},"totalAmount":837500}' },
  { id: 'aud-2', actorEmailMasked: 'a***n@storesphere.io', role: 'SUPER_ADMIN', action: 'PAYMENT_WEBHOOK_VERIFIED', entityType: 'PaymentTransaction', entityId: 'rzp_pay_P89aQ12x', storeName: 'Mumbai Warehouse & Flagship Store', ipAddress: '52.66.101.4', correlationId: '9f8c1d7e-3a4b-4b2e-9a10-81c3f4a1', timestamp: '2026-12-23 19:21:04 UTC', diffPayload: '{"gateway":"RAZORPAY","signatureVerified":true,"status":"CAPTURED"}' },
  { id: 'aud-3', actorEmailMasked: 'a***a@storesphere.io', role: 'INVENTORY_MANAGER', action: 'STOCK_TRANSFER_DISPATCHED', entityType: 'StockTransfer', entityId: 'TRF-2026-089', storeName: 'Delhi NCR Hub & Retail', ipAddress: '49.36.88.21', correlationId: '7b2a9910-cc11-4090-a44b-118832ef', timestamp: '2026-12-23 19:00:55 UTC', diffPayload: '{"sku":"STL-REB-12","qty":450,"from":"Delhi","to":"Bangalore"}' },
];

export const SEED_SETTINGS: PlatformSettings = {
  organizationName: 'StoreSphere Retail & Infra Pvt Ltd',
  defaultCurrency: 'INR',
  defaultGstState: '27 (Maharashtra)',
  allowNegativeStockGlobal: false,
  autoReorderEnabled: true,
  reorderLeadDays: 4,
  lowStockEmailAlerts: true,
  razorpayEnabled: true,
  razorpayKeyMasked: 'rzp_live_••••••••8K2L',
  stripeEnabled: true,
  stripeKeyMasked: 'pk_live_••••••••91mP',
  sessionTimeoutMinutes: 30,
  enforceMfaForAdmins: true,
};
